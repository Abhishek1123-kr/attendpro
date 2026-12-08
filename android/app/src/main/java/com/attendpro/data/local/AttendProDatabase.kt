package com.attendpro.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PendingScanEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AttendProDatabase : RoomDatabase() {
    abstract fun pendingScanDao(): PendingScanDao
}
