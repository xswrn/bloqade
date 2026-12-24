package com.bloqade.app.data.local

import androidx.room.*
import com.bloqade.app.domain.*
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "session")
data class SessionRow(
    @PrimaryKey val slot: Int = 1,
    val id: String, val source: Source, val start: Long, val duration: Long,
    val end: Long, val wall: Long, val elapsed: Long, val boot: Int?,
    val packages: String, val status: Status
)

@Dao
interface SessionDao {
    @Query("SELECT * FROM session WHERE slot = 1")
    suspend fun read(): SessionRow?

    @Upsert
    suspend fun write(value: SessionRow)
}

@Entity(tableName="wallet")
data class Wallet(@PrimaryKey val account: String, val remaining: Int)

@Entity(tableName="redemptions", primaryKeys=["sessionId"])
data class Redemption(@Embedded val record: Receipt)

@Dao
interface TicketDao {
    @Insert(onConflict=OnConflictStrategy.IGNORE)
    suspend fun allocate(wallet: Wallet): Long

    @Query("SELECT remaining FROM wallet WHERE account=:key")
    fun balance(key: String): Flow<Int?>

    @Query("UPDATE wallet SET remaining=remaining-1 WHERE account=:key AND remaining>0")
    suspend fun debit(key: String): Int

    @Query("UPDATE wallet SET remaining=remaining+:count WHERE account=:key AND :count IN (1,3,10) AND remaining<=2147483647-:count")
    suspend fun credit(key: String, count: Int): Int

    @Query("UPDATE session SET status='REDEEMED' WHERE slot=1 AND id=:id AND status='ACTIVE'")
    suspend fun close(id: String): Int

    @Insert suspend fun insert(receipt: Redemption)

    @Query("SELECT * FROM redemptions WHERE account=:key ORDER BY rowid DESC")
    fun receipts(key: String): Flow<List<Redemption>>
}

val ticketMigration = object : Migration(1,2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE wallet (account TEXT NOT NULL PRIMARY KEY, remaining INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE redemptions (`sessionId` TEXT NOT NULL PRIMARY KEY, `redemptionId` TEXT NOT NULL, `account` TEXT NOT NULL, `name` TEXT NOT NULL, `source` TEXT NOT NULL, `start` INTEGER NOT NULL, `duration` INTEGER NOT NULL, `acquisition` TEXT NOT NULL, `amount` TEXT, `currency` TEXT, `redeemedAt` INTEGER NOT NULL, `offsetSeconds` INTEGER NOT NULL, `zone` TEXT NOT NULL, `reason` TEXT NOT NULL)")
    }
}

@Database(entities = [SessionRow::class, Wallet::class, Redemption::class], version = 2, exportSchema = false)
abstract class SessionDatabase : RoomDatabase() {
    abstract fun tickets(): TicketDao
    abstract fun sessions(): SessionDao
}

class RoomSessionStore @Inject constructor(private val db: SessionDatabase) : SessionStore, TicketLedger {
    override val ledger: TicketLedger get() = this
    private val dao get() = db.tickets()

    private suspend fun ensure(a: Allocation) {
        dao.allocate(Wallet(a.key,a.quantity))
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val balance = TicketPolicy.current.flatMapLatest { a ->
        dao.balance(a.key).onStart { ensure(a) }.filterNotNull()
    }.distinctUntilChanged()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val history = TicketPolicy.current.flatMapLatest { a ->
        dao.receipts(a.key).map { rows -> rows.map { it.record } }
    }

    private class DeadlinePassed : Exception()

    override suspend fun redeem(session: Session, clock: Clock): Receipt? {
        val a = TicketPolicy.current.value
        return try {
            db.withTransaction {
                if (session.remaining(clock.now()) <= 0) return@withTransaction null
                if (dao.debit(a.key) != 1) return@withTransaction null
                check(dao.close(session.id)==1)
                val reading = clock.now()
                val time = Instant.ofEpochMilli(reading.wall).atZone(ZoneId.systemDefault())
                val receipt = Receipt(session.id,UUID.randomUUID().toString(),a.key,
                    session.title,session.source.name,session.start,session.duration,
                    a.acquisition,null,null,reading.wall,time.offset.totalSeconds,time.zone.id)
                dao.insert(Redemption(receipt))
                // Last check inside Room, before returning to commit. Throw to roll back all writes.
                if (session.remaining(clock.now()) <= 0) throw DeadlinePassed()
                receipt
            }
        } catch (_: DeadlinePassed) { null }
    }

    override suspend fun load(): Session? {
        ensure(TicketPolicy.current.value)
        return db.sessions().read()?.let {
        Session(it.id, it.source, it.start, it.duration, it.end,
            Reading(it.wall, it.elapsed, it.boot),
            Session.snapshot(it.packages.lines().filter(String::isNotEmpty)), it.status)
    }

    }

    override suspend fun save(session: Session) = with(session) {
        db.sessions().write(SessionRow(1, id, source, start, duration, end,
            anchor.wall, anchor.elapsed, anchor.boot, allowed.joinToString("\n"), status))
    }
}
