package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class StopArrivalTuple(
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "route_id") val routeId: String,
    @ColumnInfo(name = "short_name") val shortName: String,
    @ColumnInfo(name = "long_name") val longName: String,
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "trip_headsign") val tripHeadsign: String,
    @ColumnInfo(name = "arrival_time") val arrivalTime: String,
    @ColumnInfo(name = "arrival_seconds") val arrivalSeconds: Int
)

data class StopOnTripTuple(
    @ColumnInfo(name = "stop_id") val stopId: String,
    @ColumnInfo(name = "stop_code") val stopCode: String,
    @ColumnInfo(name = "stop_name") val stopName: String,
    @ColumnInfo(name = "stop_lat") val stopLat: Double,
    @ColumnInfo(name = "stop_lon") val stopLon: Double,
    @ColumnInfo(name = "stop_sequence") val stopSequence: Int
)

@Dao
interface GtfsDao {

    // ---- Counts ----
    @Query("SELECT COUNT(*) FROM routes")
    suspend fun getRouteCount(): Int

    @Query("SELECT COUNT(*) FROM stops")
    suspend fun getStopCount(): Int

    @Query("SELECT COUNT(*) FROM trips")
    suspend fun getTripCount(): Int

    // ---- Batch Inserts ----
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutes(routes: List<RouteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStops(stops: List<StopEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStopTimes(stopTimes: List<StopTimeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShapes(shapes: List<ShapePointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendars(calendars: List<CalendarEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalendarDates(calendarDates: List<CalendarDateEntity>)

    @Query("DELETE FROM stop_times")
    suspend fun clearStopTimes()

    @Query("DELETE FROM shapes")
    suspend fun clearShapes()

    @Query("DELETE FROM trips")
    suspend fun clearTrips()

    @Query("DELETE FROM routes")
    suspend fun clearRoutes()

    @Query("DELETE FROM stops")
    suspend fun clearStops()

    @Query("DELETE FROM calendar")
    suspend fun clearCalendars()

    @Query("DELETE FROM calendar_dates")
    suspend fun clearCalendarDates()

    @Transaction
    suspend fun clearAllGtfsData() {
        clearStopTimes()
        clearShapes()
        clearTrips()
        clearRoutes()
        clearStops()
        clearCalendars()
        clearCalendarDates()
    }

    // ---- Routes ----
    @Query("SELECT * FROM routes ORDER BY short_name ASC")
    fun observeAllRoutes(): Flow<List<RouteEntity>>

    @Query("SELECT * FROM routes")
    suspend fun getAllRoutes(): List<RouteEntity>

    @Query("SELECT * FROM routes WHERE route_id = :routeId LIMIT 1")
    suspend fun getRouteById(routeId: String): RouteEntity?

    @Query(
        """
        SELECT * FROM routes
        WHERE (:category = 'ALL' OR category = :category)
          AND (short_name LIKE '%' || :query || '%' OR long_name LIKE '%' || :query || '%')
        ORDER BY short_name ASC
        LIMIT :limit
        """
    )
    suspend fun searchRoutes(query: String, category: String, limit: Int = 300): List<RouteEntity>

    // ---- Trips ----
    @Query("SELECT * FROM trips")
    suspend fun getAllTrips(): List<TripEntity>

    @Query("SELECT * FROM trips WHERE trip_id = :tripId LIMIT 1")
    suspend fun getTripById(tripId: String): TripEntity?

    @Query("SELECT * FROM trips WHERE route_id = :routeId ORDER BY direction_id ASC")
    suspend fun getTripsForRoute(routeId: String): List<TripEntity>

    // ---- Shapes ----
    @Query("SELECT * FROM shapes WHERE shape_id = :shapeId ORDER BY shape_pt_sequence ASC")
    suspend fun getShapePoints(shapeId: String): List<ShapePointEntity>

    // ---- Stops & Spatial Bounding-Box Queries ----
    @Query("SELECT * FROM stops WHERE stop_id = :stopId LIMIT 1")
    suspend fun getStopById(stopId: String): StopEntity?

    /**
     * Fast bounding-box pre-filter using the composite (stop_lat, stop_lon) B-Tree index.
     * Exact Haversine sorting is performed on the small candidate set in memory.
     */
    @Query(
        """
        SELECT * FROM stops
        WHERE stop_lat BETWEEN :minLat AND :maxLat
          AND stop_lon BETWEEN :minLon AND :maxLon
        LIMIT :limit
        """
    )
    suspend fun getStopsInBoundingBox(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        limit: Int = 250
    ): List<StopEntity>

    @Query(
        """
        SELECT * FROM stops
        WHERE stop_name LIKE '%' || :query || '%' OR stop_code LIKE '%' || :query || '%'
        ORDER BY stop_name ASC
        LIMIT :limit
        """
    )
    suspend fun searchStops(query: String, limit: Int = 120): List<StopEntity>

    // ---- Trip <-> Stop <-> Route Joins ----
    @Query(
        """
        SELECT s.stop_id, s.stop_code, s.stop_name, s.stop_lat, s.stop_lon, st.stop_sequence
        FROM stop_times st
        INNER JOIN stops s ON st.stop_id = s.stop_id
        WHERE st.trip_id = :tripId
        ORDER BY st.stop_sequence ASC
        """
    )
    suspend fun getOrderedStopsForTrip(tripId: String): List<StopOnTripTuple>

    @Query(
        """
        SELECT DISTINCT r.*
        FROM stop_times st
        INNER JOIN trips t ON st.trip_id = t.trip_id
        INNER JOIN routes r ON t.route_id = r.route_id
        WHERE st.stop_id = :stopId
        ORDER BY r.short_name ASC
        """
    )
    suspend fun getRoutesServingStop(stopId: String): List<RouteEntity>

    @Query(
        """
        SELECT st.trip_id, t.route_id, r.short_name, r.long_name, r.category,
               t.trip_headsign, st.arrival_time, st.arrival_seconds
        FROM stop_times st
        INNER JOIN trips t ON st.trip_id = t.trip_id
        INNER JOIN routes r ON t.route_id = r.route_id
        WHERE st.stop_id = :stopId
          AND st.arrival_seconds BETWEEN :fromSeconds AND :toSeconds
        ORDER BY st.arrival_seconds ASC
        LIMIT :limit
        """
    )
    suspend fun getScheduledArrivalsForStop(
        stopId: String,
        fromSeconds: Int,
        toSeconds: Int,
        limit: Int = 60
    ): List<StopArrivalTuple>

    @Query(
        """
        SELECT st.arrival_time
        FROM stop_times st
        INNER JOIN trips t ON st.trip_id = t.trip_id
        WHERE t.route_id = :routeId
          AND t.direction_id = :directionId
          AND st.stop_sequence = 1
        ORDER BY st.arrival_seconds ASC
        LIMIT 80
        """
    )
    suspend fun getRouteDepartureTimes(routeId: String, directionId: Int): List<String>

    @Query(
        """
        SELECT DISTINCT r.*
        FROM stops s
        INNER JOIN stop_times st ON s.stop_id = st.stop_id
        INNER JOIN trips t ON st.trip_id = t.trip_id
        INNER JOIN routes r ON t.route_id = r.route_id
        WHERE s.stop_lat BETWEEN :minLat AND :maxLat
          AND s.stop_lon BETWEEN :minLon AND :maxLon
        ORDER BY r.short_name ASC
        LIMIT :limit
        """
    )
    suspend fun getRoutesInBoundingBox(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
        limit: Int = 100
    ): List<RouteEntity>
}
