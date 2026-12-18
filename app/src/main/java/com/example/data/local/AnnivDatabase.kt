package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalAccountEntity::class,
        WorkspaceSettingsEntity::class,
        AgentEntity::class,
        BirthdayEventEntity::class,
        AgentContributionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AnnivDatabase : RoomDatabase() {
    abstract fun annivDao(): AnnivDao

    companion object {
        @Volatile
        private var INSTANCE: AnnivDatabase? = null

        fun getInstance(context: Context): AnnivDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnnivDatabase::class.java,
                    "annivequipe_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}
