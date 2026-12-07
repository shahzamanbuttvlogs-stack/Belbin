package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ChatMessageEntity::class, MeetingEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GrowthTeamDatabase : RoomDatabase() {
    abstract fun growthTeamDao(): GrowthTeamDao

    companion object {
        @Volatile
        private var INSTANCE: GrowthTeamDatabase? = null

        fun getInstance(context: Context): GrowthTeamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GrowthTeamDatabase::class.java,
                    "meri_growth_team.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
