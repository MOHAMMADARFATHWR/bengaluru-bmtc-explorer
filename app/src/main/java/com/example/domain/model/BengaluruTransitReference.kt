package com.example.domain.model

import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Curated Bengaluru transit geometry & reference landmarks:
 * - Namma Metro Active (Purple, Green, Yellow, Pink elevated) & In-Progress (Pink underground, Blue, Orange, Red) lines
 * - Major BMTC TTMCs and Termini
 * - Spatial distance & GTFS time helpers
 */
object BengaluruTransitReference {

    // Bengaluru city center
    const val DEFAULT_CENTER_LAT = 12.9716
    const val DEFAULT_CENTER_LNG = 77.5946
    const val DEFAULT_ZOOM = 11.8

    data class MetroLineSegment(
        val line: MetroLineColor,
        val isOperational: Boolean,
        val points: List<LatLngPoint>
    )

    val metroStations: List<MetroStation> = listOf(
        // Purple Line — Active (Whitefield Kadugodi <-> Challaghatta)
        MetroStation("p_challaghatta", "Challaghatta", MetroLineColor.PURPLE, 12.9059, 77.4573),
        MetroStation("p_kengeri", "Kengeri", MetroLineColor.PURPLE, 12.9079, 77.4765),
        MetroStation("p_kengeri_bt", "Kengeri Bus Terminal", MetroLineColor.PURPLE, 12.9147, 77.4878),
        MetroStation("p_rajarajeshwari", "Rajarajeshwari Nagar", MetroLineColor.PURPLE, 12.9267, 77.5196),
        MetroStation("p_mysore_rd", "Mysuru Road", MetroLineColor.PURPLE, 12.9467, 77.5300, isInterchange = true),
        MetroStation("p_attiguppe", "Attiguppe", MetroLineColor.PURPLE, 12.9619, 77.5336),
        MetroStation("p_vijayanagar", "Vijayanagar", MetroLineColor.PURPLE, 12.9708, 77.5374),
        MetroStation("p_ksr_city", "Krantivira Sangolli Rayanna", MetroLineColor.PURPLE, 12.9756, 77.5655),
        MetroStation("p_majestic", "Nadaprabhu Kempegowda (Majestic)", MetroLineColor.PURPLE, 12.9757, 77.5728, isInterchange = true),
        MetroStation("p_vidhana", "Dr. B.R. Ambedkar (Vidhana Soudha)", MetroLineColor.PURPLE, 12.9796, 77.5924),
        MetroStation("p_cubbon", "Cubbon Park", MetroLineColor.PURPLE, 12.9809, 77.5975),
        MetroStation("p_mg_road", "Mahatma Gandhi Road", MetroLineColor.PURPLE, 12.9756, 77.6066, isInterchange = true),
        MetroStation("p_trinity", "Trinity", MetroLineColor.PURPLE, 12.9730, 77.6170),
        MetroStation("p_halasuru", "Halasuru", MetroLineColor.PURPLE, 12.9765, 77.6267),
        MetroStation("p_indiranagar", "Indiranagar", MetroLineColor.PURPLE, 12.9784, 77.6386),
        MetroStation("p_sv_road", "Swami Vivekananda Road", MetroLineColor.PURPLE, 12.9859, 77.6449),
        MetroStation("p_baiyappanahalli", "Baiyappanahalli", MetroLineColor.PURPLE, 12.9907, 77.6524),
        MetroStation("p_kr_pura", "Krishnarajapura (KR Pura)", MetroLineColor.PURPLE, 13.0001, 77.6776, isInterchange = true),
        MetroStation("p_hoodi", "Hoodi", MetroLineColor.PURPLE, 12.9922, 77.7158),
        MetroStation("p_itpl", "Pattanduru Agrahara (ITPL)", MetroLineColor.PURPLE, 12.9877, 77.7377),
        MetroStation("p_whitefield", "Whitefield (Kadugodi)", MetroLineColor.PURPLE, 12.9956, 77.7576),

        // Green Line — Active (Madavara <-> Silk Institute)
        MetroStation("g_madavara", "Madavara (BIEC)", MetroLineColor.GREEN, 13.0628, 77.4754),
        MetroStation("g_nagasandra", "Nagasandra", MetroLineColor.GREEN, 13.0479, 77.5001),
        MetroStation("g_dasarahalli", "Dasarahalli", MetroLineColor.GREEN, 13.0434, 77.5126),
        MetroStation("g_jalahalli", "Jalahalli", MetroLineColor.GREEN, 13.0394, 77.5197),
        MetroStation("g_peenya_ind", "Peenya Industry", MetroLineColor.GREEN, 13.0363, 77.5256),
        MetroStation("g_peenya", "Peenya", MetroLineColor.GREEN, 13.0329, 77.5334, isInterchange = true),
        MetroStation("g_yeshwantpur", "Yeshwantpur", MetroLineColor.GREEN, 13.0233, 77.5499),
        MetroStation("g_sandal_soap", "Sandal Soap Factory", MetroLineColor.GREEN, 13.0147, 77.5540),
        MetroStation("g_rajajinagar", "Rajajinagar", MetroLineColor.GREEN, 13.0004, 77.5497),
        MetroStation("g_mantri", "Mantri Square Sampige Rd", MetroLineColor.GREEN, 12.9905, 77.5707),
        MetroStation("g_majestic", "Kempegowda Majestic (Green)", MetroLineColor.GREEN, 12.9757, 77.5728, isInterchange = true),
        MetroStation("g_chickpete", "Chickpete", MetroLineColor.GREEN, 12.9665, 77.5746),
        MetroStation("g_kr_market", "Krishna Rajendra Market", MetroLineColor.GREEN, 12.9612, 77.5745),
        MetroStation("g_lalbagh", "Lalbagh", MetroLineColor.GREEN, 12.9463, 77.5800),
        MetroStation("g_south_end", "South End Circle", MetroLineColor.GREEN, 12.9383, 77.5801),
        MetroStation("g_jayanagar", "Jayanagar", MetroLineColor.GREEN, 12.9295, 77.5801),
        MetroStation("g_rv_road", "Rashtreeya Vidyalaya Road", MetroLineColor.GREEN, 12.9215, 77.5802, isInterchange = true),
        MetroStation("g_banashankari", "Banashankari", MetroLineColor.GREEN, 12.9154, 77.5736),
        MetroStation("g_jp_nagar", "Jaya Prakash Nagar", MetroLineColor.GREEN, 12.9074, 77.5731, isInterchange = true),
        MetroStation("g_yelachenahalli", "Yelachenahalli", MetroLineColor.GREEN, 12.8959, 77.5701),
        MetroStation("g_silk_inst", "Silk Institute", MetroLineColor.GREEN, 12.8617, 77.5446),

        // Yellow Line — Active (RV Road <-> Bommasandra)
        MetroStation("y_rv_road", "RV Road (Yellow)", MetroLineColor.YELLOW, 12.9215, 77.5802, isInterchange = true),
        MetroStation("y_jayadeva", "Jayadeva Hospital", MetroLineColor.YELLOW, 12.9165, 77.5999, isInterchange = true),
        MetroStation("y_btm", "BTM Layout", MetroLineColor.YELLOW, 12.9167, 77.6085),
        MetroStation("y_silk_board", "Central Silk Board", MetroLineColor.YELLOW, 12.9177, 77.6238, isInterchange = true),
        MetroStation("y_hsr", "HSR Layout", MetroLineColor.YELLOW, 12.9114, 77.6389),
        MetroStation("y_ecity1", "Infosys Foundation Konappana Agrahara", MetroLineColor.YELLOW, 12.8562, 77.6612),
        MetroStation("y_ecity", "Electronic City", MetroLineColor.YELLOW, 12.8452, 77.6602),
        MetroStation("y_bommasandra", "Bommasandra", MetroLineColor.YELLOW, 12.8153, 77.6946),

        // Pink Line — Elevated Section Active (Kalena Agrahara <-> Tavarekere), Underground In Progress (Dairy Circle <-> Nagawara)
        MetroStation("pk_kalena", "Kalena Agrahara", MetroLineColor.PINK, 12.8715, 77.5936, isOperational = true),
        MetroStation("pk_hulimavu", "Hulimavu", MetroLineColor.PINK, 12.8832, 77.5960, isOperational = true),
        MetroStation("pk_iimb", "IIM Bangalore", MetroLineColor.PINK, 12.8955, 77.6012, isOperational = true),
        MetroStation("pk_jp_nagar4", "JP Nagar 4th Phase", MetroLineColor.PINK, 12.9052, 77.5998, isInterchange = true, isOperational = true),
        MetroStation("pk_jayadeva", "Jayadeva Hospital (Pink)", MetroLineColor.PINK, 12.9165, 77.5999, isInterchange = true, isOperational = true),
        MetroStation("pk_tavarekere", "Tavarekere (SG Palya)", MetroLineColor.PINK, 12.9278, 77.6015, isOperational = true),
        MetroStation("pk_dairy_circle", "Dairy Circle", MetroLineColor.PINK, 12.9405, 77.6008, isInterchange = true, isOperational = false),
        MetroStation("pk_lakkasandra", "Lakkasandra", MetroLineColor.PINK, 12.9482, 77.5992, isOperational = false),
        MetroStation("pk_langford", "Langford Town", MetroLineColor.PINK, 12.9570, 77.6015, isOperational = false),
        MetroStation("pk_mg_road", "Mahatma Gandhi Road (Pink)", MetroLineColor.PINK, 12.9756, 77.6066, isInterchange = true, isOperational = false),
        MetroStation("pk_shivajinagar", "Shivajinagar", MetroLineColor.PINK, 12.9854, 77.6056, isOperational = false),
        MetroStation("pk_cantonment", "Cantonment Railway Station", MetroLineColor.PINK, 12.9935, 77.5985, isOperational = false),
        MetroStation("pk_tannery_rd", "Tannery Road", MetroLineColor.PINK, 13.0124, 77.6145, isOperational = false),
        MetroStation("pk_nagawara", "Nagawara", MetroLineColor.PINK, 13.0360, 77.6226, isInterchange = true, isOperational = false),

        // Blue Line — In Progress / Under Construction (Phase 2A & 2B: Silk Board <-> KR Pura <-> KIA Airport)
        MetroStation("b_silk_board", "Central Silk Board (Blue)", MetroLineColor.BLUE, 12.9177, 77.6238, isInterchange = true, isOperational = false),
        MetroStation("b_hsr_s2", "HSR Layout Sector 2", MetroLineColor.BLUE, 12.9158, 77.6465, isOperational = false),
        MetroStation("b_iblur", "Iblur", MetroLineColor.BLUE, 12.9211, 77.6650, isOperational = false),
        MetroStation("b_bellandur", "Bellandur", MetroLineColor.BLUE, 12.9260, 77.6757, isOperational = false),
        MetroStation("b_kadubeesanahalli", "Kadubeesanahalli", MetroLineColor.BLUE, 12.9410, 77.6974, isOperational = false),
        MetroStation("b_marathahalli", "Marathahalli", MetroLineColor.BLUE, 12.9561, 77.7019, isOperational = false),
        MetroStation("b_doddanekkundi", "Doddanekkundi", MetroLineColor.BLUE, 12.9750, 77.6945, isOperational = false),
        MetroStation("b_mahadevapura", "Mahadevapura", MetroLineColor.BLUE, 12.9889, 77.6884, isOperational = false),
        MetroStation("b_kr_pura", "KR Pura (Blue)", MetroLineColor.BLUE, 13.0001, 77.6776, isInterchange = true, isOperational = false),
        MetroStation("b_kalyan_nagar", "Kalyan Nagar", MetroLineColor.BLUE, 13.0218, 77.6458, isOperational = false),
        MetroStation("b_nagawara", "Nagawara (Blue)", MetroLineColor.BLUE, 13.0360, 77.6226, isInterchange = true, isOperational = false),
        MetroStation("b_kempapura", "Kempapura", MetroLineColor.BLUE, 13.0445, 77.5975, isInterchange = true, isOperational = false),
        MetroStation("b_hebbal", "Hebbal", MetroLineColor.BLUE, 13.0400, 77.5900, isInterchange = true, isOperational = false),
        MetroStation("b_jakkur", "Jakkur Plantation", MetroLineColor.BLUE, 13.0762, 77.5944, isOperational = false),
        MetroStation("b_yelahanka", "Yelahanka", MetroLineColor.BLUE, 13.1007, 77.5963, isOperational = false),
        MetroStation("b_bagalur", "Bagalur Cross", MetroLineColor.BLUE, 13.1282, 77.6164, isOperational = false),
        MetroStation("b_airport_city", "Airport City", MetroLineColor.BLUE, 13.1862, 77.6852, isOperational = false),
        MetroStation("b_kia", "Kempegowda International Airport (KIA)", MetroLineColor.BLUE, 13.1988, 77.7055, isOperational = false),

        // Orange Line — In Progress / Phase 3 (JP Nagar 4th Phase <-> Kempapura via ORR West)
        MetroStation("o_jp_nagar4", "JP Nagar 4th Phase (Orange)", MetroLineColor.ORANGE, 12.9052, 77.5998, isInterchange = true, isOperational = false),
        MetroStation("o_jp_nagar", "JP Nagar (Orange)", MetroLineColor.ORANGE, 12.9074, 77.5731, isInterchange = true, isOperational = false),
        MetroStation("o_mysore_rd", "Mysuru Road (Orange)", MetroLineColor.ORANGE, 12.9467, 77.5300, isInterchange = true, isOperational = false),
        MetroStation("o_nagarabhavi", "Nagarabhavi Circle", MetroLineColor.ORANGE, 12.9612, 77.5082, isOperational = false),
        MetroStation("o_sumanahalli", "Sumanahalli Cross", MetroLineColor.ORANGE, 12.9890, 77.5234, isOperational = false),
        MetroStation("o_peenya", "Peenya (Orange)", MetroLineColor.ORANGE, 13.0329, 77.5334, isInterchange = true, isOperational = false),
        MetroStation("o_bel_circle", "BEL Circle", MetroLineColor.ORANGE, 13.0451, 77.5528, isOperational = false),
        MetroStation("o_kempapura", "Kempapura (Orange)", MetroLineColor.ORANGE, 13.0445, 77.5975, isInterchange = true, isOperational = false),

        // Red Line — In Progress / Phase 3A (Hebbal <-> Sarjapur)
        MetroStation("r_hebbal", "Hebbal (Red)", MetroLineColor.RED, 13.0400, 77.5900, isInterchange = true, isOperational = false),
        MetroStation("r_mekhri", "Mekhri Circle", MetroLineColor.RED, 13.0124, 77.5835, isOperational = false),
        MetroStation("r_kr_circle", "KR Circle / Town Hall", MetroLineColor.RED, 12.9658, 77.5861, isOperational = false),
        MetroStation("r_dairy_circle", "Dairy Circle (Red)", MetroLineColor.RED, 12.9405, 77.6008, isInterchange = true, isOperational = false),
        MetroStation("r_koramangala", "Koramangala", MetroLineColor.RED, 12.9317, 77.6248, isOperational = false),
        MetroStation("r_agara", "Agara", MetroLineColor.RED, 12.9235, 77.6435, isOperational = false),
        MetroStation("r_carmelaram", "Carmelaram", MetroLineColor.RED, 12.9078, 77.7062, isOperational = false),
        MetroStation("r_sarjapur", "Sarjapur", MetroLineColor.RED, 12.8588, 77.7868, isOperational = false)
    )

    val metroLineSegments: List<MetroLineSegment> by lazy {
        buildList {
            // Fully active lines: Purple, Green, Yellow
            listOf(MetroLineColor.PURPLE, MetroLineColor.GREEN, MetroLineColor.YELLOW).forEach { color ->
                val pts = metroStations.filter { it.line == color }.map { LatLngPoint(it.lat, it.lng) }
                if (pts.size >= 2) {
                    add(MetroLineSegment(line = color, isOperational = true, points = pts))
                }
            }

            // Pink Line: active elevated stretch + in-progress underground stretch (connected at Tavarekere)
            val pinkStations = metroStations.filter { it.line == MetroLineColor.PINK }
            val pinkActive = pinkStations.filter { it.isOperational }.map { LatLngPoint(it.lat, it.lng) }
            val pinkInProgress = buildList {
                pinkStations.lastOrNull { it.isOperational }?.let { add(LatLngPoint(it.lat, it.lng)) }
                pinkStations.filter { !it.isOperational }.forEach { add(LatLngPoint(it.lat, it.lng)) }
            }
            if (pinkActive.size >= 2) {
                add(MetroLineSegment(line = MetroLineColor.PINK, isOperational = true, points = pinkActive))
            }
            if (pinkInProgress.size >= 2) {
                add(MetroLineSegment(line = MetroLineColor.PINK, isOperational = false, points = pinkInProgress))
            }

            // In-progress lines: Blue, Orange, Red
            listOf(MetroLineColor.BLUE, MetroLineColor.ORANGE, MetroLineColor.RED).forEach { color ->
                val pts = metroStations.filter { it.line == color }.map { LatLngPoint(it.lat, it.lng) }
                if (pts.size >= 2) {
                    add(MetroLineSegment(line = color, isOperational = false, points = pts))
                }
            }
        }
    }

    val metroLinePolylines: Map<MetroLineColor, List<LatLngPoint>> by lazy {
        MetroLineColor.entries.associateWith { color ->
            metroStations.filter { it.line == color }.map { LatLngPoint(it.lat, it.lng) }
        }
    }

    val metroLineCatalog: List<MetroLineInfo> by lazy {
        MetroLineColor.entries.map { line ->
            val lineStations = metroStations.filter { it.line == line }
            val lineSegs = metroLineSegments.filter { it.line == line }
            MetroLineInfo(
                line = line,
                stations = lineStations,
                activeSegments = lineSegs.filter { it.isOperational }.map { it.points },
                inProgressSegments = lineSegs.filter { !it.isOperational }.map { it.points }
            )
        }
    }

    val majorTermini: List<TerminusInfo> = listOf(
        TerminusInfo(
            id = "majestic",
            name = "Kempegowda Bus Station (Majestic)",
            shortCode = "KBS",
            area = "Central Bengaluru",
            lat = 12.9776,
            lng = 77.5724,
            description = "Primary central transit hub adjacent to KSR Railway Station and Namma Metro Interchange.",
            searchKeywords = listOf("Kempegowda", "Majestic", "KBS")
        ),
        TerminusInfo(
            id = "shivajinagar",
            name = "Shivajinagar Bus Station & TTMC",
            shortCode = "SVJ",
            area = "Central / East",
            lat = 12.9854,
            lng = 77.6056,
            description = "Major hub for East, North-East, Cantonment, and MG Road corridors.",
            searchKeywords = listOf("Shivajinagar", "Russell Market")
        ),
        TerminusInfo(
            id = "kr_market",
            name = "K.R. Market Bus Stand",
            shortCode = "KRM",
            area = "Old Bengaluru",
            lat = 12.9633,
            lng = 77.5758,
            description = "Historic southern & western wholesale market transit terminus.",
            searchKeywords = listOf("KR Market", "K.R.Market", "Kalasipalya", "City Market")
        ),
        TerminusInfo(
            id = "banashankari",
            name = "Banashankari TTMC",
            shortCode = "BSK",
            area = "South Bengaluru",
            lat = 12.9179,
            lng = 77.5738,
            description = "South Bengaluru TTMC integrated with Green Line Metro & Outer Ring Road services.",
            searchKeywords = listOf("Banashankari", "BSK")
        ),
        TerminusInfo(
            id = "shantinagar",
            name = "Shantinagar TTMC",
            shortCode = "SNT",
            area = "Central-South",
            lat = 12.9553,
            lng = 77.5931,
            description = "BMTC central headquarters & TTMC serving Hosur Road and Bannerghatta corridors.",
            searchKeywords = listOf("Shantinagar", "Shanthi Nagar")
        ),
        TerminusInfo(
            id = "yeshwantpur",
            name = "Yeshwantpur TTMC",
            shortCode = "YPR",
            area = "North-West",
            lat = 13.0219,
            lng = 77.5504,
            description = "Key North-West interchange serving Tumkur Road, Peenya, and YPR Railway.",
            searchKeywords = listOf("Yeshwantpur", "Yeshwanthpur")
        ),
        TerminusInfo(
            id = "silk_board",
            name = "Central Silk Board Junction",
            shortCode = "CSB",
            area = "South-East ORR",
            lat = 12.9175,
            lng = 77.6237,
            description = "Busiest ORR & Hosur Road bus junction linking Electronic City, HSR, and Marathahalli.",
            searchKeywords = listOf("Silk Board", "CSB")
        ),
        TerminusInfo(
            id = "electronic_city",
            name = "Electronic City Phase 1 / Depot",
            shortCode = "EC",
            area = "South-East Tech Corridor",
            lat = 12.8442,
            lng = 77.6634,
            description = "Primary IT corridor hub for Vajra 356/500/600 series and airport KIA-8 services.",
            searchKeywords = listOf("Electronic City", "Wipro Gate", "Infosys")
        ),
        TerminusInfo(
            id = "whitefield",
            name = "Whitefield TTMC & ITPL",
            shortCode = "WFD",
            area = "East Tech Corridor",
            lat = 12.9873,
            lng = 77.7367,
            description = "Eastern IT corridor terminus connecting 500-series ORR and KIA-6 airport coaches.",
            searchKeywords = listOf("Whitefield", "ITPL", "Vydehi", "Kadugodi")
        ),
        TerminusInfo(
            id = "jayanagar",
            name = "Jayanagar 4th Block TTMC",
            shortCode = "JYN",
            area = "South Bengaluru",
            lat = 12.9255,
            lng = 77.5835,
            description = "Major South Bengaluru residential & commercial hub.",
            searchKeywords = listOf("Jayanagar", "4th Block")
        ),
        TerminusInfo(
            id = "koramangala",
            name = "Koramangala TTMC",
            shortCode = "KRMG",
            area = "South-East",
            lat = 12.9317,
            lng = 77.6248,
            description = "Hub for Indiranagar, Domlur, Silk Board, and Sarjapur Road services.",
            searchKeywords = listOf("Koramangala", "Water Tank")
        ),
        TerminusInfo(
            id = "kengeri",
            name = "Kengeri TTMC",
            shortCode = "KGR",
            area = "West Bengaluru",
            lat = 12.9136,
            lng = 77.4847,
            description = "Western gateway hub along Mysuru Road and Purple Line Metro.",
            searchKeywords = listOf("Kengeri")
        ),
        TerminusInfo(
            id = "vijayanagar",
            name = "Vijayanagar TTMC",
            shortCode = "VJN",
            area = "West Bengaluru",
            lat = 12.9718,
            lng = 77.5372,
            description = "West Bengaluru TTMC linking Chord Road, Magadi Road, and ORR.",
            searchKeywords = listOf("Vijayanagar")
        ),
        TerminusInfo(
            id = "hebbal",
            name = "Hebbal Flyover / Kempapura Hub",
            shortCode = "HBL",
            area = "North Bengaluru",
            lat = 13.0405,
            lng = 77.5919,
            description = "Northern gateway for Airport Vayu Vajra (KIA) and Yelahanka / ORR 500-series buses.",
            searchKeywords = listOf("Hebbal", "Esteem Mall")
        )
    )

    /**
     * Fast Haversine distance in meters between two WGS84 coordinates.
     */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return (r * c).toFloat()
    }

    /**
     * Converts GTFS HH:MM:SS (can be >= 24:00:00) into seconds since midnight.
     */
    fun parseGtfsTimeToSeconds(timeStr: String): Int {
        val parts = timeStr.trim().split(":")
        if (parts.size < 2) return -1
        val h = parts[0].toIntOrNull() ?: return -1
        val m = parts[1].toIntOrNull() ?: return -1
        val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return h * 3600 + m * 60 + s
    }

    fun formatGtfsTimeShort(timeStr: String): String {
        val parts = timeStr.trim().split(":")
        if (parts.size < 2) return timeStr
        val h = (parts[0].toIntOrNull() ?: 0) % 24
        val m = parts[1].toIntOrNull() ?: 0
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatDistance(meters: Float): String {
        return if (meters < 1000f) {
            "${meters.toInt()} m"
        } else {
            String.format(Locale.US, "%.1f km", meters / 1000f)
        }
    }

    val routeGroupOrder: List<String> = listOf(
        "KIA (Airport)",
        "500-Series (ORR)",
        "V-Series (Vajra)",
        "MF-Series (Metro Feeder)",
        "G-Series",
        "300-Series",
        "200-Series",
        "Other"
    )

    /**
     * Groups route short names into clean directory prefixes matching the web explorer.
     */
    fun routeGroupKey(shortName: String): String {
        val s = shortName.trim().uppercase()
        return when {
            s.startsWith("KIA") || s.startsWith("BIAS") -> "KIA (Airport)"
            s.startsWith("MF") || s.startsWith("MBS") -> "MF-Series (Metro Feeder)"
            s.startsWith("V-") || s.startsWith("V ") -> "V-Series (Vajra)"
            s.startsWith("500") -> "500-Series (ORR)"
            s.startsWith("G-") || s.startsWith("G ") -> "G-Series"
            s.startsWith("3") -> "300-Series"
            s.startsWith("2") -> "200-Series"
            else -> "Other"
        }
    }
}
