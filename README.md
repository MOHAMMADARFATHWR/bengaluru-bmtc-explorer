<p align="center">
  <img src="docs/bmtc_hero_animated.svg" alt="Bengaluru BMTC Bus Explorer — Animated Transit Network Banner" width="100%" />
</p>

# Bengaluru BMTC Bus Explorer

A native Android transit explorer for **Bengaluru's BMTC bus network** and **Namma Metro**, built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MapLibre Native**, **Room**, **WorkManager**, and **Hilt**. Inspired by [maps.reclaim.city/bmtc/](https://maps.reclaim.city/bmtc/).

---

## Features

### Live Interactive Map
- **60 fps Vector Map:** Full-screen MapLibre Native canvas centered on Bengaluru (`12.9716, 77.5946`) powered by free OpenFreeMap vector tiles.
- **2,000–4,000+ Live Vehicles:** Zoom-dependent `CircleLayer` dots at city scale transitioning smoothly into directional 3D-shaded bus avatars with bearing rotation and route labels on zoom-in, updated via single-shot `GeoJsonSource` diffs every 12 seconds.
- **Map Utility & Zoom Controls:** Dedicated **Zoom In (`+`) / Zoom Out (`−`)** pill alongside pinch/double-tap zoom, **Recenter on GPS** (with runtime rationale dialog and manual-browsing fallback), **Reset North / Bearing**, and **Namma Metro Overlay** toggle.
- **Selected Bus Telemetry Card:** Displays a 3D bus avatar, color-coded route badge, `Origin → Destination` marquee header, vehicle registration, live speed (`km/h`), relative update age, **Follow Bus** camera lock, and the trip's full polyline and ordered stops.

### Search, Filters & Service Categories
- **Instant Autocomplete Search:** Searches across route numbers (`short_name`), route corridors (`long_name`), and bus stops (`stop_name`) with an animated live bus counter pill (`● Live`) and one-tap reset.
- **Dynamic GPU Category Filtering:** Instant MapLibre `Expression` filtering without recreating layers:
  - **Ordinary** (`#1E88E5`)
  - **Vajra AC** (`#E53935`)
  - **Vayu Vajra / Airport** (`#00897B`)
  - **Metro Feeder** (`#8E24AA`)

### Multi-Detent Bottom Sheet (6 Explorer Tabs)
1. **Bus Routes:** Searchable, category-synced list of all BMTC routes with 3D avatars and live bus counts; tapping draws route polylines, highlights stops, and collapses the sheet.
2. **Route Numbers:** Virtualized `LazyVerticalGrid` grouped by BMTC series (`KIA`, `500-Series`, `V-Series`, `MF-Series`, `G-Series`, `300-Series`, `200-Series`, `Other`) with Up/Down direction toggle, live vehicles, and ordered stops.
3. **Bus Stops:** Toggle between GPS distance-sorted **Nearby Stops** and **All Stops** instant search, plus a live/scheduled **Arrival Board** combining GTFS-RT `TripUpdates` and static `stop_times.txt`.
4. **Namma Metro:** All 7 lines — active corridors (**Purple**, **Green**, **Yellow**, and **Pink** elevated) plus **In Progress** corridors (**Pink** underground, **Blue** Airport/ORR, **Orange** Phase 3, **Red** Phase 3A) rendered as solid vs. dashed map polylines with status filters, 500 m feeder stops, and connecting `MF` / trunk BMTC routes.
5. **Termini:** Major Bengaluru TTMCs and hubs (Kempegowda/Majestic, Shivajinagar, KR Market, Banashankari, Shantinagar, Yeshwantpur, Silk Board, Electronic City, Whitefield, Kengeri, and more) with live counts and **View Live Hub** camera focus.
6. **Dashboard:** Hero KPIs (active buses, active routes, GTFS-RT feed health from `status.json`), proportional stacked fleet breakdown bar + cards, and Top 10 live routes leaderboard.

### Adaptive UI, Accessibility & Offline Resilience
- **Edge-to-Edge & Adaptive:** Full `enableEdgeToEdge()`, system bar + `imePadding()` inset handling, tablet/wide-screen max-width constraints, `PredictiveBackHandler` gesture transitions, and 44–48 dp+ touch targets.
- **Material 3 Dynamic Color:** Supports Android 12+ dynamic theming alongside light/dark BMTC palettes.
- **Offline-First GTFS Sync:** `WorkManager` (`GtfsImportWorker`) streams and parses static GTFS archives into Room with live DataStore progress updates; static schedules remain fully usable when live feeds are offline.

---

## Data Sources

| Feed | Endpoint / Source |
| :--- | :--- |
| **Static GTFS Archive** | `https://maps.reclaim.city/gtfs/bengaluru.zip` *(fallbacks: `reclaimchennai/India_GTFS`, `Vonter/bmtc-gtfs`)* |
| **Vehicle Positions (RT)** | `https://maps.reclaim.city/bengaluru/rt/vehicle_positions.pb` *(with `.json` fallback)* |
| **Trip Updates (RT)** | `https://maps.reclaim.city/bengaluru/rt/trip_updates.pb` |
| **Feed Health Status** | `https://maps.reclaim.city/bengaluru/rt/status.json` |
| **Vector Map Tiles** | `https://tiles.openfreemap.org/styles/liberty` |

---

## Project Structure

```text
app/src/main/java/com/example/
├── data/
│   ├── gtfs/          # Zip extraction & streaming CSV parser
│   ├── local/         # Room entities, DAOs, database & DataStore preferences
│   ├── remote/        # OkHttp + GTFS-RT Protobuf / JSON client
│   ├── repository/    # O(1) route/trip lookup & arrival board enrichment
│   └── worker/        # WorkManager initial import & periodic refresh workers
├── di/                # Hilt dependency injection modules
├── domain/
│   ├── model/         # Transit models, Bengaluru landmarks & Haversine helpers
│   └── usecase/       # Filtering, route/stop detail & fleet analytics use cases
└── ui/
    ├── components/    # 3D avatars, autocomplete SearchBar, telemetry & sync overlays
    ├── map/           # MapLibre Native 60 fps canvas & layer pipeline
    ├── screen/        # MainScreen (BottomSheetScaffold, FABs, PredictiveBackHandler)
    ├── tabs/          # All 6 bottom-sheet explorer tabs
    ├── theme/         # Material 3 ColorScheme, Typography & Shapes
    └── viewmodel/     # Lifecycle-aware state & camera focus orchestration
```

---

## Tech Stack

- **UI & Architecture:** Kotlin, Jetpack Compose, Material 3, MVVM + Clean Architecture, Hilt
- **Mapping:** MapLibre Native Android SDK (`11.8.0`)
- **Transit Feeds:** `org.mobilitydata:gtfs-realtime-bindings`, OkHttp, Kotlinx Serialization
- **Persistence & Background Sync:** Room (KSP, WAL mode), WorkManager, Jetpack DataStore
- **Location:** Google Play Services Fused Location Provider

---

## Build & Test

```bash
# Build debug APK
gradle assembleDebug

# Run unit tests
gradle :app:testDebugUnitTest
```
