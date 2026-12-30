package com.bloqade.app.di

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.room.Room
import com.bloqade.app.data.local.*
import com.bloqade.app.domain.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.*

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun appScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides @Singleton
    fun clock(@ApplicationContext context: Context): Clock {
        val boot = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT)
        }.getOrNull()
        return Clock { Reading(System.currentTimeMillis(), SystemClock.elapsedRealtime(), boot) }
    }

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): SessionDatabase =
        Room.databaseBuilder(context, SessionDatabase::class.java, "focus.db").addMigrations(ticketMigration, routineMigration, focusMigration, recoveryMigration).build()

    @Provides fun store(room: RoomSessionStore): SessionStore = room
}
