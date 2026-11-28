package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RouteEntity::class,
        StopEntity::class,
        TripEntity::class,
        StopTimeEntity::class,
        ShapePointEntity::class,
        CalendarEntity::class,
        CalendarDateEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BmtcDatabase : RoomDatabase() {
    abstract fun gtfsDao(): GtfsDao
}
