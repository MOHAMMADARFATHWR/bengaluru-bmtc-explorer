package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for GTFS `routes.txt`.
 * Indexed on `route_id`, `short_name`, `long_name`, and `category` for fast lookups and text search.
 */
@Entity(
    tableName = "routes",
    indices = [
        Index(value = ["route_id"], unique = true),
        Index(value = ["short_name"]),
        Index(value = ["long_name"]),
        Index(value = ["category"])
    ]
)
data class RouteEntity(
    @PrimaryKey
    @ColumnInfo(name = "route_id")
    val routeId: String,
    @ColumnInfo(name = "agency_id")
    val agencyId: String = "BMTC",
    @ColumnInfo(name = "short_name")
    val shortName: String,
    @ColumnInfo(name = "long_name")
    val longName: String,
    @ColumnInfo(name = "route_type")
    val routeType: Int = 3,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "color_hex")
    val colorHex: String
)

/**
 * Room entity for GTFS `stops.txt`.
 * Indexed on `stop_id`, `stop_code`, `stop_name`, and composite `(stop_lat, stop_lon)`
 * for fast spatial bounding-box queries and stop name search.
 */
@Entity(
    tableName = "stops",
    indices = [
        Index(value = ["stop_id"], unique = true),
        Index(value = ["stop_code"]),
        Index(value = ["stop_name"]),
        Index(value = ["stop_lat", "stop_lon"])
    ]
)
data class StopEntity(
    @PrimaryKey
    @ColumnInfo(name = "stop_id")
    val stopId: String,
    @ColumnInfo(name = "stop_code")
    val stopCode: String,
    @ColumnInfo(name = "stop_name")
    val stopName: String,
    @ColumnInfo(name = "stop_lat")
    val stopLat: Double,
    @ColumnInfo(name = "stop_lon")
    val stopLon: Double
)

/**
 * Room entity for GTFS `trips.txt`.
 * Indexed on `route_id`, `(route_id, direction_id)`, `shape_id`, and `service_id`
 * for fast trip <-> route <-> shape joins.
 */
@Entity(
    tableName = "trips",
    indices = [
        Index(value = ["route_id"]),
        Index(value = ["route_id", "direction_id"]),
        Index(value = ["shape_id"]),
        Index(value = ["service_id"])
    ]
)
data class TripEntity(
    @PrimaryKey
    @ColumnInfo(name = "trip_id")
    val tripId: String,
    @ColumnInfo(name = "route_id")
    val routeId: String,
    @ColumnInfo(name = "service_id")
    val serviceId: String,
    @ColumnInfo(name = "trip_headsign")
    val tripHeadsign: String,
    @ColumnInfo(name = "direction_id")
    val directionId: Int,
    @ColumnInfo(name = "shape_id")
    val shapeId: String
)

/**
 * Room entity for GTFS `stop_times.txt`.
 * Indexed on `stop_id`, `(trip_id, stop_sequence)`, and `(stop_id, arrival_seconds)`
 * for fast arrival board queries and ordered trip stop lists.
 */
@Entity(
    tableName = "stop_times",
    primaryKeys = ["trip_id", "stop_sequence"],
    indices = [
        Index(value = ["stop_id"]),
        Index(value = ["trip_id", "stop_sequence"]),
        Index(value = ["stop_id", "arrival_seconds"])
    ]
)
data class StopTimeEntity(
    @ColumnInfo(name = "trip_id")
    val tripId: String,
    @ColumnInfo(name = "stop_id")
    val stopId: String,
    @ColumnInfo(name = "stop_sequence")
    val stopSequence: Int,
    @ColumnInfo(name = "arrival_time")
    val arrivalTime: String,
    @ColumnInfo(name = "departure_time")
    val departureTime: String,
    @ColumnInfo(name = "arrival_seconds")
    val arrivalSeconds: Int
)

/**
 * Room entity for GTFS `shapes.txt`.
 * Composite primary key + index on `(shape_id, shape_pt_sequence)` for fast ordered polyline reconstruction.
 */
@Entity(
    tableName = "shapes",
    primaryKeys = ["shape_id", "shape_pt_sequence"],
    indices = [
        Index(value = ["shape_id", "shape_pt_sequence"])
    ]
)
data class ShapePointEntity(
    @ColumnInfo(name = "shape_id")
    val shapeId: String,
    @ColumnInfo(name = "shape_pt_sequence")
    val shapePtSequence: Int,
    @ColumnInfo(name = "shape_pt_lat")
    val shapePtLat: Double,
    @ColumnInfo(name = "shape_pt_lon")
    val shapePtLon: Double
)

@Entity(tableName = "calendar")
data class CalendarEntity(
    @PrimaryKey
    @ColumnInfo(name = "service_id")
    val serviceId: String,
    val monday: Int,
    val tuesday: Int,
    val wednesday: Int,
    val thursday: Int,
    val friday: Int,
    val saturday: Int,
    val sunday: Int,
    @ColumnInfo(name = "start_date")
    val startDate: String,
    @ColumnInfo(name = "end_date")
    val endDate: String
)

@Entity(
    tableName = "calendar_dates",
    primaryKeys = ["service_id", "date"]
)
data class CalendarDateEntity(
    @ColumnInfo(name = "service_id")
    val serviceId: String,
    val date: String,
    @ColumnInfo(name = "exception_type")
    val exceptionType: Int
)
