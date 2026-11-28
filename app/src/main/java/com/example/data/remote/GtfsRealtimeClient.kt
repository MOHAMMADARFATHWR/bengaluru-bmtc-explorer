package com.example.data.remote

import com.example.domain.model.FeedStatus
import com.example.domain.model.LiveVehicle
import com.example.domain.model.ServiceCategory
import com.example.domain.model.TripUpdateEta
import com.google.transit.realtime.GtfsRealtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

data class RealtimeSnapshot(
    val vehicles: List<RawVehiclePosition>,
    val feedTimestampSec: Long
)

data class RawVehiclePosition(
    val vehicleId: String,
    val label: String,
    val lat: Double,
    val lng: Double,
    val bearing: Float,
    val speedMps: Float,
    val tripId: String,
    val routeId: String,
    val timestampEpochSec: Long,
    val stopId: String,
    val occupancyStatus: String
)

data class TripUpdatesSnapshot(
    val updates: List<TripUpdateEta>,
    val feedTimestampSec: Long
)

/**
 * Fetches and decodes BMTC GTFS-Realtime Protobuf feeds (with JSON fallback)
 * from https://maps.reclaim.city/bengaluru/rt/.
 */
@Singleton
class GtfsRealtimeClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    companion object {
        const val VEHICLE_POSITIONS_PB = "https://maps.reclaim.city/bengaluru/rt/vehicle_positions.pb"
        const val VEHICLE_POSITIONS_JSON = "https://maps.reclaim.city/bengaluru/rt/vehicle_positions.json"
        const val TRIP_UPDATES_PB = "https://maps.reclaim.city/bengaluru/rt/trip_updates.pb"
        const val STATUS_JSON = "https://maps.reclaim.city/bengaluru/rt/status.json"
    }

    suspend fun fetchVehiclePositions(): RealtimeSnapshot = withContext(Dispatchers.IO) {
        try {
            val bytes = downloadBytes(VEHICLE_POSITIONS_PB)
            val feed = GtfsRealtime.FeedMessage.parseFrom(bytes)
            val headerTs = if (feed.header.hasTimestamp()) feed.header.timestamp else (System.currentTimeMillis() / 1000L)
            val list = ArrayList<RawVehiclePosition>(feed.entityCount)

            for (entity in feed.entityList) {
                if (!entity.hasVehicle()) continue
                val vp = entity.vehicle
                if (!vp.hasPosition()) continue
                val pos = vp.position
                val lat = pos.latitude.toDouble()
                val lng = pos.longitude.toDouble()
                // Filter out (0,0) or non-Bengaluru coordinates
                if (lat !in 12.4..13.5 || lng !in 77.1..78.1) continue

                val vehicleId = when {
                    vp.hasVehicle() && vp.vehicle.id.isNotBlank() -> vp.vehicle.id
                    vp.hasVehicle() && vp.vehicle.label.isNotBlank() -> vp.vehicle.label
                    else -> entity.id
                }
                val label = when {
                    vp.hasVehicle() && vp.vehicle.label.isNotBlank() -> vp.vehicle.label
                    vp.hasVehicle() && vp.vehicle.licensePlate.isNotBlank() -> vp.vehicle.licensePlate
                    else -> vehicleId
                }

                list.add(
                    RawVehiclePosition(
                        vehicleId = vehicleId,
                        label = label,
                        lat = lat,
                        lng = lng,
                        bearing = if (pos.hasBearing()) pos.bearing else 0f,
                        speedMps = if (pos.hasSpeed()) pos.speed else 0f,
                        tripId = if (vp.hasTrip()) vp.trip.tripId else "",
                        routeId = if (vp.hasTrip()) vp.trip.routeId else "",
                        timestampEpochSec = if (vp.hasTimestamp()) vp.timestamp else headerTs,
                        stopId = if (vp.hasStopId()) vp.stopId else "",
                        occupancyStatus = if (vp.hasOccupancyStatus()) vp.occupancyStatus.name else ""
                    )
                )
            }
            RealtimeSnapshot(list, headerTs)
        } catch (pbError: Exception) {
            // Fallback to JSON vehicle feed if protobuf endpoint fails
            fetchVehiclePositionsJsonFallback(pbError)
        }
    }

    private fun fetchVehiclePositionsJsonFallback(originalError: Exception): RealtimeSnapshot {
        val text = try {
            String(downloadBytes(VEHICLE_POSITIONS_JSON), Charsets.UTF_8)
        } catch (_: Exception) {
            throw originalError
        }
        val root = JSONObject(text)
        val header = root.optJSONObject("header")
        val headerTs = header?.optLong("timestamp", System.currentTimeMillis() / 1000L)
            ?: (System.currentTimeMillis() / 1000L)
        val entities: JSONArray = root.optJSONArray("entity") ?: JSONArray()
        val list = ArrayList<RawVehiclePosition>(entities.length())

        for (i in 0 until entities.length()) {
            val ent = entities.optJSONObject(i) ?: continue
            val vp = ent.optJSONObject("vehicle") ?: continue
            val pos = vp.optJSONObject("position") ?: continue
            val lat = pos.optDouble("latitude", 0.0)
            val lng = pos.optDouble("longitude", 0.0)
            if (lat !in 12.4..13.5 || lng !in 77.1..78.1) continue

            val vDesc = vp.optJSONObject("vehicle")
            val trip = vp.optJSONObject("trip")
            val vehicleId = vDesc?.optString("id")?.takeIf { it.isNotBlank() }
                ?: ent.optString("id", "bus_$i")
            val label = vDesc?.optString("label")?.takeIf { it.isNotBlank() }
                ?: vDesc?.optString("license_plate")?.takeIf { it.isNotBlank() }
                ?: vehicleId

            list.add(
                RawVehiclePosition(
                    vehicleId = vehicleId,
                    label = label,
                    lat = lat,
                    lng = lng,
                    bearing = pos.optDouble("bearing", 0.0).toFloat(),
                    speedMps = pos.optDouble("speed", 0.0).toFloat(),
                    tripId = trip?.optString("trip_id", "") ?: "",
                    routeId = trip?.optString("route_id", "") ?: "",
                    timestampEpochSec = vp.optLong("timestamp", headerTs),
                    stopId = vp.optString("stop_id", ""),
                    occupancyStatus = vp.optString("occupancy_status", "")
                )
            )
        }
        return RealtimeSnapshot(list, headerTs)
    }

    suspend fun fetchTripUpdates(): TripUpdatesSnapshot = withContext(Dispatchers.IO) {
        val bytes = downloadBytes(TRIP_UPDATES_PB)
        val feed = GtfsRealtime.FeedMessage.parseFrom(bytes)
        val headerTs = if (feed.header.hasTimestamp()) feed.header.timestamp else (System.currentTimeMillis() / 1000L)
        val list = ArrayList<TripUpdateEta>(feed.entityCount * 2)

        for (entity in feed.entityList) {
            if (!entity.hasTripUpdate()) continue
            val tu = entity.tripUpdate
            val tripId = if (tu.hasTrip()) tu.trip.tripId else continue
            val routeId = if (tu.hasTrip()) tu.trip.routeId else ""
            val vehicleId = if (tu.hasVehicle()) tu.vehicle.id.ifBlank { tu.vehicle.label } else ""

            for (stu in tu.stopTimeUpdateList) {
                val stopId = if (stu.hasStopId()) stu.stopId else continue
                val arrTime = if (stu.hasArrival() && stu.arrival.hasTime()) stu.arrival.time else 0L
                val depTime = if (stu.hasDeparture() && stu.departure.hasTime()) stu.departure.time else arrTime
                val delay = when {
                    stu.hasArrival() && stu.arrival.hasDelay() -> stu.arrival.delay
                    stu.hasDeparture() && stu.departure.hasDelay() -> stu.departure.delay
                    else -> 0
                }
                if (arrTime <= 0L && depTime <= 0L) continue

                list.add(
                    TripUpdateEta(
                        tripId = tripId,
                        routeId = routeId,
                        stopId = stopId,
                        stopSequence = if (stu.hasStopSequence()) stu.stopSequence else 0,
                        arrivalEpochSec = if (arrTime > 0L) arrTime else depTime,
                        departureEpochSec = if (depTime > 0L) depTime else arrTime,
                        delaySeconds = delay,
                        vehicleId = vehicleId
                    )
                )
            }
        }
        TripUpdatesSnapshot(list, headerTs)
    }

    suspend fun fetchStatus(fallbackVehicleCount: Int, fallbackTripCount: Int): FeedStatus =
        withContext(Dispatchers.IO) {
            val nowSec = System.currentTimeMillis() / 1000L
            try {
                val bodyStr = String(downloadBytes(STATUS_JSON), Charsets.UTF_8)
                val json = JSONObject(bodyStr)
                val ts = listOf("timestamp", "last_updated", "updated_at", "feed_timestamp")
                    .firstNotNullOfOrNull { key ->
                        val v = json.optLong(key, 0L)
                        if (v > 1_000_000_000_000L) v / 1000L else if (v > 0L) v else null
                    } ?: nowSec

                val vehicleCount = listOf("vehicle_count", "vehicles", "active_vehicles", "num_vehicles")
                    .firstNotNullOfOrNull { key ->
                        val v = json.optInt(key, -1)
                        if (v >= 0) v else null
                    } ?: fallbackVehicleCount

                val tripCount = listOf("trip_update_count", "trip_updates", "num_trip_updates")
                    .firstNotNullOfOrNull { key ->
                        val v = json.optInt(key, -1)
                        if (v >= 0) v else null
                    } ?: fallbackTripCount

                val statusText = json.optString("status").takeIf { it.isNotBlank() }
                    ?: json.optString("message").takeIf { it.isNotBlank() }
                    ?: "Live feed operational"

                val healthy = if (json.has("ok")) {
                    json.optBoolean("ok", true)
                } else if (json.has("healthy")) {
                    json.optBoolean("healthy", true)
                } else {
                    !statusText.contains("error", ignoreCase = true)
                }

                FeedStatus(
                    isHealthy = healthy,
                    lastSyncEpochSec = nowSec,
                    feedTimestampEpochSec = ts,
                    activeVehicleCount = vehicleCount,
                    tripUpdateCount = tripCount,
                    statusMessage = statusText,
                    isOffline = false
                )
            } catch (_: Exception) {
                FeedStatus(
                    isHealthy = fallbackVehicleCount > 0,
                    lastSyncEpochSec = nowSec,
                    feedTimestampEpochSec = nowSec,
                    activeVehicleCount = fallbackVehicleCount,
                    tripUpdateCount = fallbackTripCount,
                    statusMessage = if (fallbackVehicleCount > 0) "Live protobuf feed active" else "Waiting for live feed…",
                    isOffline = false
                )
            }
        }

    private fun downloadBytes(url: String): ByteArray {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/x-protobuf, application/octet-stream, application/json")
            .build()
        okHttpClient.newCall(req).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} fetching $url")
            }
            return response.body?.bytes() ?: throw IllegalStateException("Empty body from $url")
        }
    }
}
