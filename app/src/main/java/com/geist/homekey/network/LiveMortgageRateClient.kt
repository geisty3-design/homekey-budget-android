package com.geist.homekey.network

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class LiveMortgageRates(
    val rate30Yr: Double,
    val rate15Yr: Double,
    val asOfDate: String,
    val sourceLabel: String,
)

object LiveMortgageRateClient {

    /**
     * Fetches the latest weekly Freddie Mac Primary Mortgage Market Survey (PMMS)
     * 30-Year and 15-Year fixed US mortgage averages via public FRED CSV series.
     */
    fun fetchLatestUsMortgageRates(): Result<LiveMortgageRates> = runCatching {
        val r30 = fetchFredSeriesLatest("MORTGAGE30US")
        val r15 = fetchFredSeriesLatest("MORTGAGE15US")
        LiveMortgageRates(
            rate30Yr = r30.second,
            rate15Yr = r15.second,
            asOfDate = r30.first,
            sourceLabel = "Freddie Mac PMMS / FRED (${r30.first})",
        )
    }

    private fun fetchFredSeriesLatest(seriesId: String): Pair<String, Double> {
        val url = "https://fred.stlouisfed.org/graph/fredgraph.csv?id=$seriesId"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "HomeKeyBudget-Android/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Rate feed returned HTTP ${conn.responseCode}")
            }
            val lines = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                it.readLines()
            }
            for (i in lines.indices.reversed()) {
                val line = lines[i].trim()
                if (line.isBlank() || line.startsWith("DATE", ignoreCase = true) || line.startsWith("observation_date", ignoreCase = true)) continue
                val parts = line.split(",")
                if (parts.size >= 2) {
                    val date = parts[0].trim()
                    val value = parts[1].trim().toDoubleOrNull()
                    if (value != null && value in 1.0..25.0) {
                        return date to value
                    }
                }
            }
            throw IllegalStateException("No valid rate observation found for $seriesId")
        } finally {
            conn.disconnect()
        }
    }
}
