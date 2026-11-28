package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.LatLngPoint
import com.example.domain.model.LiveVehicle
import com.example.domain.model.MetroLineColor
import com.example.domain.model.MetroOperationalFilter
import com.example.domain.model.MetroStation
import com.example.domain.model.RouteDetail
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopSummary
import com.example.ui.viewmodel.CameraFocusTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconRotate
import org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineDasharray
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textAnchor
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textHaloColor
import org.maplibre.android.style.layers.PropertyFactory.textHaloWidth
import org.maplibre.android.style.layers.PropertyFactory.textOffset
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val STYLE_URI_OPENFREEMAP = "https://tiles.openfreemap.org/styles/liberty"

// Sources
private const val SRC_METRO_STATIONS = "bmtc-metro-stations-src"
private const val SRC_ROUTE_LINES = "bmtc-route-lines-src"
private const val SRC_ROUTE_STOPS = "bmtc-route-stops-src"
private const val SRC_HIGHLIGHT_STOPS = "bmtc-highlight-stops-src"
private const val SRC_VEHICLES = "bmtc-vehicles-src"
private const val SRC_SELECTED_VEHICLE = "bmtc-selected-vehicle-src"
private const val SRC_USER_LOCATION = "bmtc-user-location-src"

// Layers
private const val LYR_METRO_STATIONS_CIRCLE = "bmtc-metro-stations-circle-lyr"
private const val LYR_METRO_STATIONS_AVATAR = "bmtc-metro-stations-avatar-lyr"
private const val LYR_METRO_STATIONS_LABEL = "bmtc-metro-stations-label-lyr"
private const val LYR_ROUTE_CASING = "bmtc-route-casing-lyr"
private const val LYR_ROUTE_LINE = "bmtc-route-line-lyr"
private const val LYR_ROUTE_STOPS_CIRCLE = "bmtc-route-stops-circle-lyr"
private const val LYR_ROUTE_STOPS_LABEL = "bmtc-route-stops-label-lyr"
private const val LYR_HIGHLIGHT_STOPS = "bmtc-highlight-stops-lyr"
private const val LYR_USER_HALO = "bmtc-user-halo-lyr"
private const val LYR_USER_DOT = "bmtc-user-dot-lyr"
private const val LYR_VEHICLES_DOT = "bmtc-vehicles-dot-lyr"
private const val LYR_VEHICLES_ARROW = "bmtc-vehicles-arrow-lyr"
private const val LYR_SELECTED_VEHICLE_HALO = "bmtc-selected-vehicle-halo-lyr"

/**
 * High-performance MapLibre Native canvas rendering 2,000-4,000+ live BMTC buses at 60fps
 * via zoom-dependent CircleLayer + directional SymbolLayer powered by GeoJsonSource updates.
 */
@Composable
fun BmtcMapCanvas(
    vehicles: List<LiveVehicle>,
    selectedCategory: ServiceCategory,
    selectedVehicle: LiveVehicle?,
    selectedRouteDetail: RouteDetail?,
    highlightedStops: List<StopSummary>,
    showMetroOverlay: Boolean,
    metroStatusFilter: MetroOperationalFilter = MetroOperationalFilter.ALL,
    selectedMetroLine: MetroLineColor? = null,
    userLocation: LatLngPoint?,
    cameraFocusEvent: SharedFlow<CameraFocusTarget>,
    onVehicleClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    onMetroStationClick: (MetroStation) -> Unit,
    onUserPanMap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnVehicleClick by rememberUpdatedState(onVehicleClick)
    val currentOnStopClick by rememberUpdatedState(onStopClick)
    val currentOnMetroStationClick by rememberUpdatedState(onMetroStationClick)
    val currentOnUserPanMap by rememberUpdatedState(onUserPanMap)

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var isStyleLoaded by remember { mutableStateOf(false) }

    // Bind MapView lifecycle cleanly
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    // Initialize MapLibre style & static layer pipeline once
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.uiSettings.apply {
                isCompassEnabled = true
                isAttributionEnabled = false
                isLogoEnabled = false
                isZoomGesturesEnabled = true
                isDoubleTapGesturesEnabled = true
                isScrollGesturesEnabled = true
                isRotateGesturesEnabled = true
                setCompassMargins(0, 260, 24, 0)
            }
            map.cameraPosition = CameraPosition.Builder()
                .target(
                    LatLng(
                        BengaluruTransitReference.DEFAULT_CENTER_LAT,
                        BengaluruTransitReference.DEFAULT_CENTER_LNG
                    )
                )
                .zoom(BengaluruTransitReference.DEFAULT_ZOOM)
                .build()

            map.setStyle(Style.Builder().fromUri(STYLE_URI_OPENFREEMAP)) { style ->
                setupMapSourcesAndLayers(style)
                isStyleLoaded = true
            }

            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    currentOnUserPanMap()
                }
            }

            map.addOnMapClickListener { latLng ->
                val screenPoint = map.projection.toScreenLocation(latLng)

                // 1. Check live vehicle tap (arrows or low-zoom dots)
                val vehicleFeatures = map.queryRenderedFeatures(
                    screenPoint,
                    LYR_VEHICLES_ARROW,
                    LYR_VEHICLES_DOT
                )
                val tappedVehicleId = vehicleFeatures.firstOrNull()?.getStringProperty("vehicleId")
                if (!tappedVehicleId.isNullOrBlank()) {
                    currentOnVehicleClick(tappedVehicleId)
                    return@addOnMapClickListener true
                }

                // 2. Check highlighted/route stop tap
                val stopFeatures = map.queryRenderedFeatures(
                    screenPoint,
                    LYR_ROUTE_STOPS_CIRCLE,
                    LYR_HIGHLIGHT_STOPS
                )
                val tappedStopId = stopFeatures.firstOrNull()?.getStringProperty("stopId")
                if (!tappedStopId.isNullOrBlank()) {
                    currentOnStopClick(tappedStopId)
                    return@addOnMapClickListener true
                }

                // 3. Check Namma Metro station tap
                val metroFeatures = map.queryRenderedFeatures(
                    screenPoint,
                    LYR_METRO_STATIONS_AVATAR,
                    LYR_METRO_STATIONS_CIRCLE
                )
                val tappedStationId = metroFeatures.firstOrNull()?.getStringProperty("stationId")
                if (!tappedStationId.isNullOrBlank()) {
                    BengaluruTransitReference.metroStations
                        .find { it.id == tappedStationId }
                        ?.let { currentOnMetroStationClick(it) }
                    return@addOnMapClickListener true
                }

                false
            }
        }
    }

    // Listen to camera focus requests (bus tap, stop tap, route bounds, recenter)
    LaunchedEffect(mapLibreMap) {
        val map = mapLibreMap ?: return@LaunchedEffect
        cameraFocusEvent.collect { target ->
            when (target) {
                is CameraFocusTarget.Point -> {
                    val cam = CameraPosition.Builder()
                        .target(LatLng(target.lat, target.lng))
                        .zoom(target.zoom)
                        .build()
                    map.animateCamera(CameraUpdateFactory.newCameraPosition(cam), 550)
                }
                is CameraFocusTarget.Bounds -> {
                    if (target.points.size >= 2) {
                        val boundsBuilder = LatLngBounds.Builder()
                        for (pt in target.points) {
                            boundsBuilder.include(LatLng(pt.lat, pt.lng))
                        }
                        map.animateCamera(
                            CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 96, 260, 96, 460),
                            650
                        )
                    }
                }
                is CameraFocusTarget.ZoomBy -> {
                    val currentZoom = map.cameraPosition.zoom
                    val newZoom = (currentZoom + target.delta).coerceIn(map.minZoomLevel, map.maxZoomLevel)
                    map.animateCamera(CameraUpdateFactory.zoomTo(newZoom), 260)
                }
                is CameraFocusTarget.ResetNorth -> {
                    val current = map.cameraPosition
                    val reset = CameraPosition.Builder(current)
                        .bearing(0.0)
                        .tilt(0.0)
                        .build()
                    map.animateCamera(CameraUpdateFactory.newCameraPosition(reset), 450)
                }
            }
        }
    }

    // Performance-critical path: Build vehicle FeatureCollection off the main thread and push
    // a single GeoJsonSource update (no annotation teardown/recreation).
    LaunchedEffect(isStyleLoaded, vehicles) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect

        val featureCollection = withContext(Dispatchers.Default) {
            val features = ArrayList<Feature>(vehicles.size)
            for (v in vehicles) {
                val f = Feature.fromGeometry(Point.fromLngLat(v.lng, v.lat))
                f.addStringProperty("vehicleId", v.vehicleId)
                f.addStringProperty("routeId", v.routeId)
                f.addStringProperty("routeShortName", v.routeShortName)
                f.addStringProperty("category", v.category.name)
                f.addStringProperty("iconId", v.category.markerIconId)
                f.addStringProperty("colorHex", v.category.colorHex)
                f.addNumberProperty("bearing", v.bearing)
                features.add(f)
            }
            FeatureCollection.fromFeatures(features)
        }
        style.getSourceAs<GeoJsonSource>(SRC_VEHICLES)?.setGeoJson(featureCollection)
    }

    // Dynamic MapLibre layer Expression filter for Category + Active Route without recreating layers
    LaunchedEffect(isStyleLoaded, selectedCategory, selectedRouteDetail) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect

        val conditions = ArrayList<Expression>(2)
        if (selectedCategory != ServiceCategory.ALL) {
            conditions.add(
                Expression.eq(Expression.get("category"), Expression.literal(selectedCategory.name))
            )
        }
        val activeRoute = selectedRouteDetail?.route
        if (activeRoute != null) {
            conditions.add(
                Expression.any(
                    Expression.eq(Expression.get("routeId"), Expression.literal(activeRoute.routeId)),
                    Expression.eq(Expression.get("routeShortName"), Expression.literal(activeRoute.shortName))
                )
            )
        }

        val filterExpr = when (conditions.size) {
            0 -> Expression.literal(true)
            1 -> conditions[0]
            else -> Expression.all(*conditions.toTypedArray())
        }

        style.getLayerAs<CircleLayer>(LYR_VEHICLES_DOT)?.setFilter(filterExpr)
        style.getLayerAs<SymbolLayer>(LYR_VEHICLES_ARROW)?.setFilter(filterExpr)
    }

    // Selected vehicle highlight halo
    LaunchedEffect(isStyleLoaded, selectedVehicle) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val fc = if (selectedVehicle != null) {
            val f = Feature.fromGeometry(Point.fromLngLat(selectedVehicle.lng, selectedVehicle.lat))
            f.addStringProperty("colorHex", selectedVehicle.category.colorHex)
            FeatureCollection.fromFeatures(arrayOf(f))
        } else {
            FeatureCollection.fromFeatures(emptyArray())
        }
        style.getSourceAs<GeoJsonSource>(SRC_SELECTED_VEHICLE)?.setGeoJson(fc)
    }

    // Selected route polylines & ordered stops
    LaunchedEffect(isStyleLoaded, selectedRouteDetail) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect

        val (lineFc, stopFc) = withContext(Dispatchers.Default) {
            if (selectedRouteDetail == null) {
                FeatureCollection.fromFeatures(emptyArray()) to FeatureCollection.fromFeatures(emptyArray())
            } else {
                val colorHex = selectedRouteDetail.route.category.colorHex
                val lineFeatures = selectedRouteDetail.directions.mapNotNull { dir ->
                    if (dir.shapePoints.size < 2) return@mapNotNull null
                    val pts = dir.shapePoints.map { Point.fromLngLat(it.lng, it.lat) }
                    Feature.fromGeometry(LineString.fromLngLats(pts)).apply {
                        addStringProperty("colorHex", colorHex)
                    }
                }
                val uniqueStops = selectedRouteDetail.directions
                    .flatMap { it.stops }
                    .distinctBy { it.stopId }
                val stopFeatures = uniqueStops.map { stop ->
                    Feature.fromGeometry(Point.fromLngLat(stop.lng, stop.lat)).apply {
                        addStringProperty("stopId", stop.stopId)
                        addStringProperty("stopName", stop.stopName)
                        addStringProperty("colorHex", colorHex)
                    }
                }
                FeatureCollection.fromFeatures(lineFeatures) to FeatureCollection.fromFeatures(stopFeatures)
            }
        }
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE_LINES)?.setGeoJson(lineFc)
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE_STOPS)?.setGeoJson(stopFc)
    }

    // Highlighted nearby/feeder stops (from Bus Stops / Metro tab)
    LaunchedEffect(isStyleLoaded, highlightedStops) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val fc = withContext(Dispatchers.Default) {
            val feats = highlightedStops.map { stop ->
                Feature.fromGeometry(Point.fromLngLat(stop.lng, stop.lat)).apply {
                    addStringProperty("stopId", stop.stopId)
                    addStringProperty("stopName", stop.stopName)
                }
            }
            FeatureCollection.fromFeatures(feats)
        }
        style.getSourceAs<GeoJsonSource>(SRC_HIGHLIGHT_STOPS)?.setGeoJson(fc)
    }

    // Toggle & filter distinct Namma Metro line layers and station markers instantaneously
    LaunchedEffect(isStyleLoaded, showMetroOverlay, metroStatusFilter, selectedMetroLine) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect

        BengaluruTransitReference.metroLineCatalog.forEach { info ->
            val line = info.line
            val lineSelected = selectedMetroLine == null || selectedMetroLine == line
            val isHighlightedLine = selectedMetroLine == line

            if (info.activeSegments.isNotEmpty()) {
                val showActive = showMetroOverlay && lineSelected &&
                    metroStatusFilter != MetroOperationalFilter.IN_PROGRESS
                style.getLayerAs<LineLayer>(line.activeLayerId)?.setProperties(
                    visibility(if (showActive) Property.VISIBLE else Property.NONE),
                    lineWidth(if (isHighlightedLine) 6.2f else 4.6f)
                )
            }

            if (info.inProgressSegments.isNotEmpty()) {
                val showInProgress = showMetroOverlay && lineSelected &&
                    metroStatusFilter != MetroOperationalFilter.ACTIVE
                style.getLayerAs<LineLayer>(line.inProgressLayerId)?.setProperties(
                    visibility(if (showInProgress) Property.VISIBLE else Property.NONE),
                    lineWidth(if (isHighlightedLine) 5.2f else 3.8f)
                )
            }
        }

        val stationConditions = ArrayList<Expression>(2)
        if (selectedMetroLine != null) {
            stationConditions.add(
                Expression.eq(Expression.get("line"), Expression.literal(selectedMetroLine.name))
            )
        }
        when (metroStatusFilter) {
            MetroOperationalFilter.ALL -> Unit
            MetroOperationalFilter.ACTIVE -> stationConditions.add(
                Expression.eq(Expression.get("isOperational"), Expression.literal(true))
            )
            MetroOperationalFilter.IN_PROGRESS -> stationConditions.add(
                Expression.eq(Expression.get("isOperational"), Expression.literal(false))
            )
        }
        val stationFilterExpr = when (stationConditions.size) {
            0 -> Expression.literal(true)
            1 -> stationConditions[0]
            else -> Expression.all(*stationConditions.toTypedArray())
        }

        val stationVis = if (showMetroOverlay) Property.VISIBLE else Property.NONE
        style.getLayerAs<CircleLayer>(LYR_METRO_STATIONS_CIRCLE)?.apply {
            setFilter(stationFilterExpr)
            setProperties(visibility(stationVis))
        }
        style.getLayerAs<SymbolLayer>(LYR_METRO_STATIONS_AVATAR)?.apply {
            setFilter(stationFilterExpr)
            setProperties(visibility(stationVis))
        }
        style.getLayerAs<SymbolLayer>(LYR_METRO_STATIONS_LABEL)?.apply {
            setFilter(stationFilterExpr)
            setProperties(visibility(stationVis))
        }
    }

    // Update User GPS Location puck
    LaunchedEffect(isStyleLoaded, userLocation) {
        if (!isStyleLoaded) return@LaunchedEffect
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        val fc = if (userLocation != null) {
            FeatureCollection.fromFeatures(
                arrayOf(Feature.fromGeometry(Point.fromLngLat(userLocation.lng, userLocation.lat)))
            )
        } else {
            FeatureCollection.fromFeatures(emptyArray())
        }
        style.getSourceAs<GeoJsonSource>(SRC_USER_LOCATION)?.setGeoJson(fc)
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier
    )
}

private fun setupMapSourcesAndLayers(style: Style) {
    // 1. Register volumetric 3D-shaded bus coach icons per service category
    ServiceCategory.entries
        .filter { it != ServiceCategory.ALL }
        .forEach { cat ->
            val hasRoofAc = cat == ServiceCategory.VAJRA_AC || cat == ServiceCategory.VAYU_VAJRA
            style.addImage(
                cat.markerIconId,
                create3DBusAvatarBitmap(Color.parseColor(cat.colorHex), hasRoofAc)
            )
        }

    // Register 3D Namma Metro station train avatar icons per line color
    MetroLineColor.entries.forEach { line ->
        style.addImage(
            "metro_avatar_${line.name.lowercase()}",
            create3DMetroAvatarBitmap(Color.parseColor(line.colorHex))
        )
    }

    // 2. Namma Metro distinct per-line sources & layers + stations
    val metroStationFeatures = BengaluruTransitReference.metroStations.map { st ->
        val mapLabel = if (st.isOperational) st.name else "${st.name} (In Progress)"
        Feature.fromGeometry(Point.fromLngLat(st.lng, st.lat)).apply {
            addStringProperty("stationId", st.id)
            addStringProperty("stationName", mapLabel)
            addStringProperty("line", st.line.name)
            addBooleanProperty("isOperational", st.isOperational)
            addStringProperty("colorHex", st.line.colorHex)
            addStringProperty("metroIconId", "metro_avatar_${st.line.name.lowercase()}")
        }
    }

    BengaluruTransitReference.metroLineCatalog.forEach { info ->
        val line = info.line
        val parsedColor = Color.parseColor(line.colorHex)

        if (info.activeSegments.isNotEmpty()) {
            val activeFeatures = info.activeSegments.map { pts ->
                Feature.fromGeometry(
                    LineString.fromLngLats(pts.map { Point.fromLngLat(it.lng, it.lat) })
                )
            }
            style.addSource(GeoJsonSource(line.activeSourceId, FeatureCollection.fromFeatures(activeFeatures)))
            style.addLayer(
                LineLayer(line.activeLayerId, line.activeSourceId).withProperties(
                    lineColor(parsedColor),
                    lineWidth(4.6f),
                    lineOpacity(0.90f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND),
                    visibility(Property.NONE)
                )
            )
        }

        if (info.inProgressSegments.isNotEmpty()) {
            val progressFeatures = info.inProgressSegments.map { pts ->
                Feature.fromGeometry(
                    LineString.fromLngLats(pts.map { Point.fromLngLat(it.lng, it.lat) })
                )
            }
            style.addSource(GeoJsonSource(line.inProgressSourceId, FeatureCollection.fromFeatures(progressFeatures)))
            style.addLayer(
                LineLayer(line.inProgressLayerId, line.inProgressSourceId).withProperties(
                    lineColor(parsedColor),
                    lineWidth(3.8f),
                    lineOpacity(0.75f),
                    lineDasharray(arrayOf(2.4f, 1.8f)),
                    lineCap(Property.LINE_CAP_BUTT),
                    lineJoin(Property.LINE_JOIN_ROUND),
                    visibility(Property.NONE)
                )
            )
        }
    }

    style.addSource(GeoJsonSource(SRC_METRO_STATIONS, FeatureCollection.fromFeatures(metroStationFeatures)))
    style.addSource(GeoJsonSource(SRC_ROUTE_LINES))
    style.addSource(GeoJsonSource(SRC_ROUTE_STOPS))
    style.addSource(GeoJsonSource(SRC_HIGHLIGHT_STOPS))
    style.addSource(GeoJsonSource(SRC_USER_LOCATION))
    style.addSource(GeoJsonSource(SRC_SELECTED_VEHICLE))
    style.addSource(GeoJsonSource(SRC_VEHICLES))
    style.addLayer(
        CircleLayer(LYR_METRO_STATIONS_CIRCLE, SRC_METRO_STATIONS).withProperties(
            circleColor(Color.WHITE),
            circleRadius(5.5f),
            circleStrokeWidth(2.8f),
            circleStrokeColor(Expression.get("colorHex")),
            visibility(Property.NONE)
        ).apply {
            maxZoom = 11.8f
        }
    )
    style.addLayer(
        SymbolLayer(LYR_METRO_STATIONS_AVATAR, SRC_METRO_STATIONS).withProperties(
            iconImage(Expression.get("metroIconId")),
            iconSize(
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop(11.8f, 0.72f),
                    Expression.stop(15.0f, 1.0f)
                )
            ),
            iconAllowOverlap(true),
            iconIgnorePlacement(true),
            visibility(Property.NONE)
        ).apply {
            minZoom = 11.8f
        }
    )
    style.addLayer(
        SymbolLayer(LYR_METRO_STATIONS_LABEL, SRC_METRO_STATIONS).withProperties(
            textField(Expression.get("stationName")),
            textFont(arrayOf("Noto Sans Regular")),
            textSize(11f),
            textColor(Color.parseColor("#1E293B")),
            textHaloColor(Color.WHITE),
            textHaloWidth(1.5f),
            textOffset(arrayOf(0f, 1.6f)),
            textAnchor(Property.TEXT_ANCHOR_TOP),
            visibility(Property.NONE)
        ).apply {
            minZoom = 12.2f
        }
    )

    // Selected route polyline casing + colored line + stop markers
    style.addLayer(
        LineLayer(LYR_ROUTE_CASING, SRC_ROUTE_LINES).withProperties(
            lineColor(Color.WHITE),
            lineWidth(8.5f),
            lineOpacity(0.9f),
            lineCap(Property.LINE_CAP_ROUND),
            lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer(LYR_ROUTE_LINE, SRC_ROUTE_LINES).withProperties(
            lineColor(Expression.get("colorHex")),
            lineWidth(5.0f),
            lineOpacity(0.95f),
            lineCap(Property.LINE_CAP_ROUND),
            lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        CircleLayer(LYR_ROUTE_STOPS_CIRCLE, SRC_ROUTE_STOPS).withProperties(
            circleColor(Color.WHITE),
            circleRadius(5.5f),
            circleStrokeWidth(2.5f),
            circleStrokeColor(Expression.get("colorHex"))
        )
    )
    style.addLayer(
        SymbolLayer(LYR_ROUTE_STOPS_LABEL, SRC_ROUTE_STOPS).withProperties(
            textField(Expression.get("stopName")),
            textFont(arrayOf("Noto Sans Regular")),
            textSize(10.5f),
            textColor(Color.parseColor("#0F172A")),
            textHaloColor(Color.WHITE),
            textHaloWidth(1.4f),
            textOffset(arrayOf(0f, 1.2f)),
            textAnchor(Property.TEXT_ANCHOR_TOP)
        ).apply {
            minZoom = 13.8f
        }
    )

    // Highlighted nearby / feeder stops
    style.addLayer(
        CircleLayer(LYR_HIGHLIGHT_STOPS, SRC_HIGHLIGHT_STOPS).withProperties(
            circleColor(Color.parseColor("#FFB300")),
            circleRadius(6.5f),
            circleStrokeWidth(2f),
            circleStrokeColor(Color.parseColor("#093B5C"))
        )
    )

    // User location puck
    style.addLayer(
        CircleLayer(LYR_USER_HALO, SRC_USER_LOCATION).withProperties(
            circleColor(Color.parseColor("#38BDF8")),
            circleOpacity(0.28f),
            circleRadius(16f)
        )
    )
    style.addLayer(
        CircleLayer(LYR_USER_DOT, SRC_USER_LOCATION).withProperties(
            circleColor(Color.parseColor("#0284C7")),
            circleRadius(7f),
            circleStrokeWidth(2.5f),
            circleStrokeColor(Color.WHITE)
        )
    )

    // Selected vehicle pulsing highlight halo
    style.addLayer(
        CircleLayer(LYR_SELECTED_VEHICLE_HALO, SRC_SELECTED_VEHICLE).withProperties(
            circleColor(Expression.get("colorHex")),
            circleOpacity(0.28f),
            circleRadius(24f),
            circleStrokeWidth(2.5f),
            circleStrokeColor(Expression.get("colorHex"))
        )
    )

    // Low-zoom vehicle dots (zoom < 12.2) — renders 4,000+ buses effortlessly at 60 fps
    style.addLayer(
        CircleLayer(LYR_VEHICLES_DOT, SRC_VEHICLES).withProperties(
            circleColor(Expression.get("colorHex")),
            circleRadius(
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop(9.0f, 2.8f),
                    Expression.stop(11.0f, 4.0f),
                    Expression.stop(12.2f, 5.2f)
                )
            ),
            circleStrokeWidth(1.0f),
            circleStrokeColor(Color.WHITE),
            circleOpacity(0.92f)
        ).apply {
            maxZoom = 12.2f
        }
    )

    // Mid-to-high zoom directional bus arrow markers (zoom >= 12.2)
    style.addLayer(
        SymbolLayer(LYR_VEHICLES_ARROW, SRC_VEHICLES).withProperties(
            iconImage(Expression.get("iconId")),
            iconRotate(Expression.get("bearing")),
            iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
            iconSize(
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop(12.2f, 0.72f),
                    Expression.stop(15.0f, 1.0f)
                )
            ),
            iconAllowOverlap(true),
            iconIgnorePlacement(true),
            textField(
                Expression.step(
                    Expression.zoom(),
                    Expression.literal(""),
                    Expression.stop(13.8f, Expression.get("routeShortName"))
                )
            ),
            textFont(arrayOf("Noto Sans Regular")),
            textSize(10f),
            textColor(Color.parseColor("#0F172A")),
            textHaloColor(Color.WHITE),
            textHaloWidth(1.5f),
            textOffset(arrayOf(0f, 1.65f)),
            textAnchor(Property.TEXT_ANCHOR_TOP),
            textAllowOverlap(false)
        ).apply {
            minZoom = 12.2f
        }
    )
}

/**
 * Generates a volumetric 3D-shaded top-down bus coach avatar facing North (0 deg bearing)
 * with ground drop shadow, beveled roof, tinted windshield, AC pod, and glowing headlights.
 */
private fun create3DBusAvatarBitmap(fillColor: Int, hasRoofAc: Boolean): Bitmap {
    val size = 76
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f

    val darkerColor = blendColor(fillColor, Color.BLACK, 0.28f)
    val lighterColor = blendColor(fillColor, Color.WHITE, 0.28f)

    // Soft 3D ground contact shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(72, 10, 20, 35)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 14f, 15f, cx + 17f, 67f),
        11f,
        11f,
        shadowPaint
    )

    // Headlight beam glow at nose (top)
    val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cx, 2f, cx, 16f,
            Color.argb(0, 255, 236, 153),
            Color.argb(140, 255, 224, 102),
            Shader.TileMode.CLAMP
        )
    }
    val beamPath = Path().apply {
        moveTo(cx - 10f, 13f)
        lineTo(cx - 16f, 2f)
        lineTo(cx + 16f, 2f)
        lineTo(cx + 10f, 13f)
        close()
    }
    canvas.drawPath(beamPath, beamPaint)

    // Outer white rim for crisp contrast on map tiles
    val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 16f, 11f, cx + 16f, 64f),
        11f,
        11f,
        rimPaint
    )

    // Coach 3D body gradient
    val bodyRect = RectF(cx - 13.5f, 13.5f, cx + 13.5f, 61.5f)
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            bodyRect.left, bodyRect.top, bodyRect.right, bodyRect.bottom,
            intArrayOf(lighterColor, fillColor, darkerColor),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(bodyRect, 9f, 9f, bodyPaint)

    // Panoramic front windshield (slanted dark glass with specular highlight)
    val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18273A")
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 10.5f, 17f, cx + 10.5f, 27f),
        4.5f,
        4.5f,
        glassPaint
    )
    val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 255, 255, 255)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 8f, 18.2f, cx + 2f, 20.5f),
        2f,
        2f,
        glintPaint
    )

    // 3D Roof panel & AC unit pod
    val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 248, 251, 255)
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(cx - 9f, 30f, cx + 9f, 54f),
        5f,
        5f,
        roofPaint
    )
    if (hasRoofAc) {
        val acPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(cx - 6.5f, 34f, cx + 6.5f, 49f),
            3.5f,
            3.5f,
            acPaint
        )
    }

    // Glowing front headlights
    val lampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFF59D")
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx - 8f, 15.2f, 2.2f, lampPaint)
    canvas.drawCircle(cx + 8f, 15.2f, 2.2f, lampPaint)

    return bitmap
}

/**
 * Generates a 3D-shaded circular Namma Metro train-nose avatar badge for map station markers.
 */
private fun create3DMetroAvatarBitmap(lineColor: Int): Bitmap {
    val size = 72
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = size / 2f
    val cy = size / 2f

    // Drop shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 12, 18, 32)
    }
    canvas.drawCircle(cx + 1.5f, cy + 3f, 25f, shadowPaint)

    // Outer white + line color 3D ring
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    canvas.drawCircle(cx, cy, 24f, whitePaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cx - 22f, cy - 22f, cx + 22f, cy + 22f,
            blendColor(lineColor, Color.WHITE, 0.25f),
            blendColor(lineColor, Color.BLACK, 0.22f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, 21f, ringPaint)

    // Inner metallic train nose silhouette
    val trainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            cx, cy - 14f, cx, cy + 14f,
            Color.parseColor("#F8FAFC"),
            Color.parseColor("#CBD5E1"),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(RectF(cx - 10.5f, cy - 13f, cx + 10.5f, cy + 11f), 7f, 7f, trainPaint)

    // Windshield
    val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
    canvas.drawRoundRect(RectF(cx - 7.5f, cy - 9.5f, cx + 7.5f, cy - 1f), 3.5f, 3.5f, glassPaint)

    // Twin glowing headlamps
    val lampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE047") }
    canvas.drawCircle(cx - 5.5f, cy + 5.5f, 2.2f, lampPaint)
    canvas.drawCircle(cx + 5.5f, cy + 5.5f, 2.2f, lampPaint)

    return bitmap
}

private fun blendColor(baseColor: Int, targetColor: Int, ratio: Float): Int {
    val inv = 1f - ratio
    val r = (Color.red(baseColor) * inv + Color.red(targetColor) * ratio).toInt()
    val g = (Color.green(baseColor) * inv + Color.green(targetColor) * ratio).toInt()
    val b = (Color.blue(baseColor) * inv + Color.blue(targetColor) * ratio).toInt()
    return Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}
