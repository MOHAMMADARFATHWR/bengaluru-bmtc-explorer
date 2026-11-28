package com.example.data.gtfs

import java.io.BufferedReader
import java.io.Closeable
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Lightweight, zero-regex RFC-4180 CSV parser and streaming reader optimized for large GTFS files
 * (hundreds of thousands of stop_times and shape points) with constant O(batchSize) memory.
 */
object GtfsCsvParser {

    /**
     * Parses a CSV header line into a map of lowercase trimmed column name -> index.
     */
    fun parseHeader(headerLine: String): Map<String, Int> {
        val clean = headerLine.removePrefix("\uFEFF")
        val cols = parseLine(clean)
        val map = HashMap<String, Int>(cols.size * 2)
        for (i in cols.indices) {
            map[cols[i].trim().lowercase()] = i
        }
        return map
    }

    /**
     * Splits a single CSV line handling double-quoted fields and escaped quotes ("").
     */
    fun parseLine(line: String): List<String> {
        val result = ArrayList<String>(12)
        val current = StringBuilder(32)
        var inQuotes = false
        var i = 0
        val len = line.length

        while (i < len) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    current.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        result.add(current.toString().trim())
                        current.setLength(0)
                    }
                    else -> current.append(ch)
                }
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    inline fun getCol(row: List<String>, header: Map<String, Int>, name: String): String {
        val idx = header[name] ?: return ""
        return if (idx in row.indices) row[idx] else ""
    }
}

/**
 * Streaming RFC-4180 CSV reader over an [InputStream] that reads records lazily
 * in batches without buffering the full file in memory, supporting quoted commas
 * and embedded newlines inside quoted fields.
 */
class StreamingCsvReader(
    inputStream: InputStream,
    bufferSizeBytes: Int = 32 * 1024
) : Closeable {

    private val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), bufferSizeBytes)

    val header: Map<String, Int> = run {
        val firstLine = readLogicalRecordLine()
        if (firstLine == null) emptyMap() else GtfsCsvParser.parseHeader(firstLine)
    }

    private fun readLogicalRecordLine(): String? {
        val first = reader.readLine() ?: return null
        if (first.indexOf('"') == -1) return first

        // Handle multi-line quoted CSV records cleanly
        val sb = StringBuilder(first)
        var quoteCount = countQuotes(first)
        while (quoteCount % 2 != 0) {
            val next = reader.readLine() ?: break
            sb.append('\n').append(next)
            quoteCount += countQuotes(next)
        }
        return sb.toString()
    }

    private fun countQuotes(text: String): Int {
        var count = 0
        for (i in text.indices) {
            if (text[i] == '"') count++
        }
        return count
    }

    fun readNextRow(): List<String>? {
        while (true) {
            val line = readLogicalRecordLine() ?: return null
            if (line.isBlank()) continue
            return GtfsCsvParser.parseLine(line)
        }
    }

    suspend fun forEachBatch(
        batchSize: Int,
        onBatch: suspend (header: Map<String, Int>, rows: List<List<String>>) -> Unit
    ): Int {
        if (header.isEmpty()) return 0
        var total = 0
        val batch = ArrayList<List<String>>(batchSize)

        while (true) {
            val row = readNextRow() ?: break
            batch.add(row)
            total++
            if (batch.size >= batchSize) {
                val toEmit = ArrayList(batch)
                batch.clear()
                onBatch(header, toEmit)
            }
        }
        if (batch.isNotEmpty()) {
            onBatch(header, batch)
        }
        return total
    }

    override fun close() {
        reader.close()
    }
}
