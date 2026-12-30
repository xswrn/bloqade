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
    val packages: String, val status: Status,
    @ColumnInfo(defaultValue = "''") val corrections: String = ""
)

@Entity(tableName = "routine_runs")
data class RoutineRun(@PrimaryKey val occurrence: String)

@Entity(tableName = "focus_intervals")
data class FocusInterval(@PrimaryKey val id: String, val started: Long, val finished: Long,
    @ColumnInfo(defaultValue = "''") val corrections: String = "")

@Dao
interface SessionDao {
    // Existing intervals are authoritative. Only recover older records when
    // their identity is absent from the interval table.
    @Query("""
        SELECT f.id, f.started, f.finished, r.sessionId IS NOT NULL AS early, f.corrections
        FROM focus_intervals f LEFT JOIN redemptions r ON r.sessionId=f.id
        UNION ALL
        SELECT sessionId AS id, start AS started, MAX(start,MIN(start+duration,redeemedAt)) AS finished, 1 AS early, '' AS corrections
        FROM redemptions WHERE source IN ('QUICK_BLOCK','ROUTINE')
            AND sessionId NOT IN (SELECT id FROM focus_intervals)
        UNION ALL
        SELECT id, `end`-duration AS started, `end` AS finished, 0 AS early, corrections
        FROM session WHERE status='EXPIRED' AND source IN ('QUICK_BLOCK','ROUTINE')
            AND id NOT IN (SELECT id FROM focus_intervals)
            AND id NOT IN (SELECT sessionId FROM redemptions)
    """)
    fun analytics(): Flow<List<AnalyticsRecord>>

    @Upsert suspend fun log(interval: FocusInterval)

    @Query("SELECT * FROM focus_intervals WHERE finished > :since ORDER BY finished DESC")
    suspend fun intervals(since: Long): List<FocusInterval>

    @Query("SELECT EXISTS(SELECT 1 FROM routine_runs WHERE occurrence = :key)")
    suspend fun ran(key: String): Boolean

    @Insert
    suspend fun record(run: RoutineRun)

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

val routineMigration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE routine_runs (occurrence TEXT NOT NULL PRIMARY KEY)")
    }
}

val focusMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE focus_intervals (id TEXT NOT NULL PRIMARY KEY, started INTEGER NOT NULL, finished INTEGER NOT NULL)")
    }
}

val recoveryMigration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE session ADD COLUMN corrections TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE focus_intervals ADD COLUMN corrections TEXT NOT NULL DEFAULT ''")
        // Rescue legacy history before the single live slot is overwritten.
        db.execSQL("INSERT OR IGNORE INTO focus_intervals(id, started, finished) " +
            "SELECT id, `end`-duration, `end` FROM session WHERE status='EXPIRED' " +
            "AND source IN ('QUICK_BLOCK','ROUTINE') AND id NOT IN (SELECT sessionId FROM redemptions)")
        db.execSQL("INSERT OR IGNORE INTO focus_intervals(id, started, finished) " +
            "SELECT sessionId, start, MAX(start,MIN(start+duration,redeemedAt)) FROM redemptions " +
            "WHERE source IN ('QUICK_BLOCK','ROUTINE')")
    }
}

@Database(entities = [SessionRow::class, Wallet::class, Redemption::class, RoutineRun::class, FocusInterval::class], version = 5, exportSchema = true)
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
                    a.acquisition,a.amount,a.currency,reading.wall,time.offset.totalSeconds,time.zone.id)
                dao.insert(Redemption(receipt))
                if (session.source != Source.TEST) {
                    val elapsed = session.duration - session.remaining(reading)
                    db.sessions().log(FocusInterval(session.id, session.start, session.start + elapsed, session.corrections))
                }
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
            Session.snapshot(it.packages.lines().filter(String::isNotEmpty)), it.status, it.corrections)
    }

    }

    override suspend fun save(session: Session) = with(session) {
        val row = SessionRow(1, id, source, start, duration, end,
            anchor.wall, anchor.elapsed, anchor.boot, allowed.joinToString("\n"), status, corrections)
        if (status == Status.EXPIRED && source != Source.TEST) db.withTransaction {
            db.sessions().log(FocusInterval(id, start, start + duration, corrections))
            db.sessions().write(row)
        } else if (source == Source.ROUTINE) db.withTransaction {
            // Keep the occurrence even after redemption or replacement of the session row.
            if (db.sessions().read()?.id != id) db.sessions().record(RoutineRun(id))
            db.sessions().write(row)
        } else db.sessions().write(row)
    }
}
