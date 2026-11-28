package com.example

import com.example.data.gtfs.GtfsCsvParser
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.LiveVehicle
import com.example.domain.model.ServiceCategory
import com.example.domain.usecase.FilterVehiclesUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransitLogicUnitTest {

    @Test
    fun `service category classification maps BMTC prefixes accurately`() {
        assertEquals(ServiceCategory.VAYU_VAJRA, ServiceCategory.classify("KIA-7A", "HSR Layout to Kempegowda Airport"))
        assertEquals(ServiceCategory.VAJRA_AC, ServiceCategory.classify("V-500D", "Silk Board to Hebbal"))
        assertEquals(ServiceCategory.METRO_FEEDER, ServiceCategory.classify("MF-12", "Indiranagar Metro Feeder"))
        assertEquals(ServiceCategory.ORDINARY, ServiceCategory.classify("335E", "Majestic to Kadugodi"))
    }

    @Test
    fun `csv parser handles quoted commas and BOM`() {
        val header = GtfsCsvParser.parseHeader("\uFEFFstop_id,stop_name,stop_lat,stop_lon")
        val row = GtfsCsvParser.parseLine("2041,\"Kempegowda Bus Station, Majestic\",12.9776,77.5724")

        assertEquals("2041", GtfsCsvParser.getCol(row, header, "stop_id"))
        assertEquals("Kempegowda Bus Station, Majestic", GtfsCsvParser.getCol(row, header, "stop_name"))
        assertEquals("12.9776", GtfsCsvParser.getCol(row, header, "stop_lat"))
    }

    @Test
    fun `haversine distance between Majestic and MG Road is roughly 3_7 km`() {
        val dist = BengaluruTransitReference.distanceMeters(
            lat1 = 12.9757,
            lon1 = 77.5728,
            lat2 = 12.9756,
            lon2 = 77.6066
        )
        assertTrue("Expected ~3.6-3.8 km, got $dist", dist in 3400f..3900f)
    }

    @Test
    fun `gtfs time parsing supports post-midnight trips`() {
        assertEquals(25 * 3600 + 30 * 60, BengaluruTransitReference.parseGtfsTimeToSeconds("25:30:00"))
        assertEquals("01:30", BengaluruTransitReference.formatGtfsTimeShort("25:30:00"))
    }

    @Test
    fun `filter vehicles use-case filters by category, route, and query`() {
        val useCase = FilterVehiclesUseCase()
        val sample = listOf(
            LiveVehicle("1", "KA01F1001", 12.97, 77.57, 90f, 24f, "t1", "r1", "500D", "Hebbal - Silk Board", "Hebbal", ServiceCategory.ORDINARY, 1000L, ""),
            LiveVehicle("2", "KA57F2002", 12.91, 77.62, 180f, 35f, "t2", "r2", "V-500CA", "ITPL - Silk Board", "ITPL", ServiceCategory.VAJRA_AC, 1000L, ""),
            LiveVehicle("3", "KA57F3003", 13.02, 77.65, 0f, 55f, "t3", "r3", "KIA-7A", "HSR - Airport", "Airport", ServiceCategory.VAYU_VAJRA, 1000L, "")
        )

        assertEquals(1, useCase(sample, ServiceCategory.VAJRA_AC, null, "").size)
        assertEquals(2, useCase(sample, ServiceCategory.ALL, null, "500").size)
        assertEquals(1, useCase(sample, ServiceCategory.ALL, "r3", "").size)
    }

    @Test
    fun `gtfs zip extraction unpacks txt entries safely and parses csv rows`() {
        val tempDir = kotlin.io.path.createTempDirectory("gtfs_test").toFile()
        try {
            val zipFile = java.io.File(tempDir, "test_bmtc.zip")
            java.util.zip.ZipOutputStream(java.io.FileOutputStream(zipFile)).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("gtfs/routes.txt"))
                zos.write("route_id,route_short_name,route_long_name,route_type\nR1,KIA-7A,HSR to Airport,3\n".toByteArray())
                zos.closeEntry()

                zos.putNextEntry(java.util.zip.ZipEntry("gtfs/stops.txt"))
                zos.write("stop_id,stop_name,stop_lat,stop_lon\nS1,Majestic,12.9776,77.5724\n".toByteArray())
                zos.closeEntry()
            }

            val extractDir = java.io.File(tempDir, "extracted")
            extractDir.mkdirs()
            val extracted = HashMap<String, java.io.File>()
            java.util.zip.ZipInputStream(java.io.FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.substringAfterLast('/').lowercase()
                    if (name.endsWith(".txt")) {
                        val out = java.io.File(extractDir, name)
                        java.io.FileOutputStream(out).use { zis.copyTo(it) }
                        extracted[name] = out
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            assertTrue(extracted.containsKey("routes.txt"))
            assertTrue(extracted.containsKey("stops.txt"))

            val lines = extracted.getValue("routes.txt").readLines()
            val header = GtfsCsvParser.parseHeader(lines[0])
            val row = GtfsCsvParser.parseLine(lines[1])
            assertEquals("KIA-7A", GtfsCsvParser.getCol(row, header, "route_short_name"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `streaming csv reader batches rows and handles multiline quoted fields`() =
        kotlinx.coroutines.test.runTest {
            val csv = "\uFEFFstop_id,stop_name,stop_lat,stop_lon\n" +
                "1,\"Majestic\nPlatform 4\",12.9776,77.5724\n" +
                "2,Shivajinagar,12.9854,77.6056\n" +
                "3,KR Market,12.9633,77.5758\n"

            val batches = mutableListOf<Int>()
            val names = mutableListOf<String>()
            val total = com.example.data.gtfs.StreamingCsvReader(csv.byteInputStream()).use { reader ->
                reader.forEachBatch(batchSize = 2) { header, rows ->
                    batches.add(rows.size)
                    for (r in rows) {
                        names.add(GtfsCsvParser.getCol(r, header, "stop_name"))
                    }
                }
            }

            assertEquals(3, total)
            assertEquals(listOf(2, 1), batches)
            assertEquals(listOf("Majestic\nPlatform 4", "Shivajinagar", "KR Market"), names)
        }

    @Test
    fun `namma metro reference includes all 7 lines with accurate active and in-progress segments`() {
        val lines = com.example.domain.model.MetroLineColor.entries
        assertEquals(7, lines.size)

        val stations = BengaluruTransitReference.metroStations
        assertTrue(lines.all { line -> stations.any { it.line == line } })

        val segments = BengaluruTransitReference.metroLineSegments
        val pinkSegments = segments.filter { it.line == com.example.domain.model.MetroLineColor.PINK }
        assertTrue("Pink Line should have an active segment", pinkSegments.any { it.isOperational })
        assertTrue("Pink Line should have an in-progress segment", pinkSegments.any { !it.isOperational })

        val inProgressLines = listOf(
            com.example.domain.model.MetroLineColor.BLUE,
            com.example.domain.model.MetroLineColor.ORANGE,
            com.example.domain.model.MetroLineColor.RED
        )
        inProgressLines.forEach { line ->
            val segs = segments.filter { it.line == line }
            assertTrue("$line should have in-progress segments", segs.isNotEmpty() && segs.none { it.isOperational })
        }

        // Distinct MapLibre layer/source IDs per Metro line
        assertEquals(7, lines.map { it.activeLayerId }.toSet().size)
        assertEquals(7, lines.map { it.inProgressLayerId }.toSet().size)
        assertEquals(7, BengaluruTransitReference.metroLineCatalog.size)

        // Operational status filter behavior across Purple, Green, Yellow, Pink, Blue
        assertTrue(com.example.domain.model.MetroLineColor.PURPLE.matchesFilter(com.example.domain.model.MetroOperationalFilter.ACTIVE))
        assertTrue(com.example.domain.model.MetroLineColor.PINK.matchesFilter(com.example.domain.model.MetroOperationalFilter.ACTIVE))
        assertTrue(com.example.domain.model.MetroLineColor.PINK.matchesFilter(com.example.domain.model.MetroOperationalFilter.IN_PROGRESS))
        assertTrue(!com.example.domain.model.MetroLineColor.BLUE.matchesFilter(com.example.domain.model.MetroOperationalFilter.ACTIVE))
        assertTrue(com.example.domain.model.MetroLineColor.BLUE.matchesFilter(com.example.domain.model.MetroOperationalFilter.IN_PROGRESS))
    }
}
