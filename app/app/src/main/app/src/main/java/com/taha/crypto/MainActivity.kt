
package com.taha.crypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.util.Locale

class MainActivity : Activity() {

    private val bg = Color.rgb(10, 14, 25)
    private val gold = Color.rgb(232, 190, 92)
    private val white = Color.WHITE
    private val muted = Color.rgb(155, 165, 185)

    private lateinit var marketContainer: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var refreshButton: Button

    private val coins = listOf(
        "BTCUSDT" to "Bitcoin",
        "ETHUSDT" to "Ethereum",
        "BNBUSDT" to "BNB",
        "SOLUSDT" to "Solana",
        "XRPUSDT" to "XRP",
        "DOGEUSDT" to "Dogecoin",
        "ADAUSDT" to "Cardano",
        "TRXUSDT" to "TRON"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    try {
        createInterface()
        loadPrices()
    } catch (e: Throwable) {
        val error = TextView(this)
        error.setBackgroundColor(Color.BLACK)
        error.setTextColor(Color.RED)
        error.textSize = 16f
        error.setPadding(24, 40, 24, 24)
        error.text = "TAHA CRYPTO ERROR\n\n${e.javaClass.name}\n${e.message}"
        setContentView(error)
    }
    }

    private fun createInterface() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(bg)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(28), dp(20), dp(24))
        scroll.addView(root)

        val brand = TextView(this)
        brand.text = "TAHA CRYPTO"
        brand.textSize = 27f
        brand.setTextColor(gold)
        brand.typeface = Typeface.DEFAULT_BOLD
        root.addView(brand)

        val subtitle = TextView(this)
        subtitle.text = "SMART CRYPTO MARKET"
        subtitle.textSize = 11f
        subtitle.setTextColor(muted)
        subtitle.letterSpacing = 0.18f
        root.addView(subtitle)

        addSpace(root, 28)

        val heading = TextView(this)
        heading.text = "بازار ارزهای دیجیتال"
        heading.textSize = 21f
        heading.setTextColor(white)
        heading.typeface = Typeface.DEFAULT_BOLD
        root.addView(heading)

        val description = TextView(this)
        description.text = "قیمت‌ها و تغییرات بازار به‌صورت زنده"
        description.textSize = 13f
        description.setTextColor(muted)
        root.addView(description)

        addSpace(root, 18)

        statusText = TextView(this)
        statusText.text = "در حال آماده‌سازی..."
        statusText.textSize = 13f
        statusText.setTextColor(gold)
        root.addView(statusText)

        addSpace(root, 12)

        refreshButton = Button(this)
        refreshButton.text = "بروزرسانی قیمت‌ها"
        refreshButton.setTextColor(Color.BLACK)
        refreshButton.textSize = 14f
        refreshButton.typeface = Typeface.DEFAULT_BOLD
        refreshButton.background = rounded(gold, 14)
        refreshButton.setOnClickListener { loadPrices() }

        root.addView(
            refreshButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            )
        )

        addSpace(root, 20)

        marketContainer = LinearLayout(this)
        marketContainer.orientation = LinearLayout.VERTICAL
        root.addView(marketContainer)

        addSpace(root, 20)

        val note = TextView(this)
        note.text =
            "TAHA CRYPTO  •  نسخه 1.0\n\n" +
            "اطلاعات این برنامه برای آشنایی و بررسی آموزشی بازار است؛ " +
            "به‌تنهایی مبنای تصمیم مالی قرار نگیرد."
        note.textSize = 12f
        note.setTextColor(muted)
        note.gravity = Gravity.CENTER
        root.addView(note)

        setContentView(scroll)
    }

    private fun loadPrices() {
        refreshButton.isEnabled = false
        statusText.text = "در حال دریافت اطلاعات بازار..."
        marketContainer.removeAllViews()

        Thread {
            val results = mutableListOf<Triple<String, Double, Double>>()
            var failed = 0

            for ((symbol, name) in coins) {
                try {
                    val url = URL(
                        "https://api.binance.com/api/v3/ticker/24hr?symbol=$symbol"
                    )
                    val connection =
                        url.openConnection() as HttpURLConnection

                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000
                    connection.requestMethod = "GET"

                    try {
                        if (connection.responseCode == 200) {
                            val response =
                                connection.inputStream.bufferedReader().use {
                                    it.readText()
                                }

                            val json = JSONObject(response)
                            val price = json.getDouble("lastPrice")
                            val change =
                                json.getDouble("priceChangePercent")

                            results.add(Triple(name, price, change))
                        } else {
                            failed++
                        }
                    } finally {
                        connection.disconnect()
                    }

                } catch (e: Exception) {
                    failed++
                }
            }

            runOnUiThread {
                refreshButton.isEnabled = true

                if (results.isEmpty()) {
                    statusText.text =
                        "اتصال برقرار نشد؛ اینترنت یا دسترسی API را بررسی کن."
                    return@runOnUiThread
                }

                statusText.text =
                    "دریافت شد: ${results.size} ارز | ناموفق: $failed"

                for ((name, price, change) in results) {
                    addCoinCard(name, price, change)
                }
            }
        }.start()
    }

    private fun addCoinCard(
        name: String,
        price: Double,
        change: Double
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(14), dp(16), dp(14))
        card.background = rounded(
            Color.rgb(21, 28, 43),
            16
        )

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(12)
        marketContainer.addView(card, params)

        val title = TextView(this)
        title.text = name
        title.textSize = 16f
        title.setTextColor(white)
        title.typeface = Typeface.DEFAULT_BOLD
        card.addView(title)

        val priceText = TextView(this)
        priceText.text = "$" + formatPrice(price)
        priceText.textSize = 22f
        priceText.setTextColor(gold)
        priceText.typeface = Typeface.DEFAULT_BOLD
        card.addView(priceText)

        val changeText = TextView(this)
        val positive = change >= 0

        changeText.text =
            (if (positive) "+" else "") +
            String.format(Locale.US, "%.2f", change) +
            "%  (24h)"

        changeText.textSize = 13f
        changeText.setTextColor(
            if (positive) Color.rgb(65, 210, 140)
            else Color.rgb(245, 100, 105)
        )
        card.addView(changeText)
    }

    private fun formatPrice(value: Double): String {
        return DecimalFormat("#,##0.########").format(value)
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        val space = View(this)
        parent.addView(
            space,
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
