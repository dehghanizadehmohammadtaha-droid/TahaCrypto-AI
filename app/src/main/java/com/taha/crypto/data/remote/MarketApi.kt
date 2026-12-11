package com.taha.crypto.data.remote

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class CoinPrice(
    val symbol: String,
    val price: Double,
    val change24h: Double
)

object MarketApi {

    fun getPrices(): List<CoinPrice> {
        val url = URL(
            "https://api.binance.com/api/v3/ticker/24hr"
        )

        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 10000

        try {
            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val json = org.json.JSONArray(response)
            val symbols = setOf("BTCUSDT", "ETHUSDT", "BNBUSDT",
                "SOLUSDT", "XRPUSDT", "DOGEUSDT", "ADAUSDT")

            val coins = mutableListOf<CoinPrice>()

            for (i in 0 until json.length()) {
                val item = json.getJSONObject(i)
                val symbol = item.getString("symbol")

                if (symbol in symbols) {
                    coins.add(
                        CoinPrice(
                            symbol = symbol,
                            price = item.getDouble("lastPrice"),
                            change24h = item.getDouble("priceChangePercent")
                        )
                    )
                }
            }

            return coins
        } finally {
            connection.disconnect()
        }
    }
}
