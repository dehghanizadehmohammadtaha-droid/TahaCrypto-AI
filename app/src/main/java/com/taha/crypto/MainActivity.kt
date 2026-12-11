
package com.taha.crypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val bg = Color.rgb(7, 10, 17)
    private val panel = Color.rgb(19, 24, 35)
    private val gold = Color.rgb(225, 185, 95)
    private val white = Color.rgb(245, 245, 245)
    private val muted = Color.rgb(145, 155, 173)
    private val green = Color.rgb(65, 195, 135)
    private val red = Color.rgb(235, 95, 95)

    private val api = "http://127.0.0.1:8787"
    private val coins = listOf(
        "BTC", "ETH", "BNB", "SOL", "XRP",
        "ADA", "DOGE", "TRX", "TON", "LINK"
    )

    private data class Coin(
        val symbol: String,
        val price: Double,
        val change: Double
    )

    private var market = mutableListOf<Coin>()
    private var currentPage = "home"
    private var analysisText = "برای دریافت گزارش، دکمه زیر را بزن."

    private lateinit var page: LinearLayout
    private lateinit var status: TextView
    private lateinit var numberFormat: NumberFormat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        numberFormat = NumberFormat.getNumberInstance(Locale.US)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        buildApp()
        loadMarket()
    }

    private fun buildApp() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 14)
        }

        val title = TextView(this).apply {
            text = "TAHA CRYPTO"
            textSize = 25f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(this).apply {
            text = "YOUR PERSONAL MARKET DASHBOARD"
            textSize = 9f
            setTextColor(muted)
            setPadding(0, 4, 0, 0)
        }

        header.addView(title)
        header.addView(subtitle)
        root.addView(header)

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 8, 18, 12)
        }

        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.addView(page)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 12)
            background = rounded(panel, 18)
        }

        nav.addView(navButton("⌂\nخانه", "home"))
        nav.addView(navButton("◈\nبازار", "market"))
        nav.addView(navButton("✦\nتحلیل", "analysis"))

        val navParams = LinearLayout.LayoutParams(-1, -2)
        navParams.setMargins(12, 4, 12, 8)
        root.addView(nav, navParams)

        setContentView(root)
        showHome()
    }

    private fun navButton(label: String, destination: String): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 13f
            setTextColor(gold)
            setPadding(20, 8, 20, 8)
            setOnClickListener {
                currentPage = destination
                when (destination) {
                    "home" -> showHome()
                    "market" -> showMarket()
                    "analysis" -> showAnalysis()
                }
            }
        }
    }

    private fun rounded(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(1, Color.rgb(49, 47, 42))
        }
    }

    private fun addText(
        container: LinearLayout,
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {
        val view = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
        container.addView(view)
        return view
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 16, 17, 16)
            background = rounded(panel, 18)
        }
    }

    private fun addCard(card: LinearLayout) {
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 12
        page.addView(card, params)
    }

    private fun addSpace(height: Int = 12) {
        val space = TextView(this)
        page.addView(
            space,
            LinearLayout.LayoutParams(1, height)
        )
    }

    private fun showHome() {
        page.removeAllViews()

        addText(page, "خوش اومدی 👋", 21f, white, true)
        addText(page, "نمای کلی بازار ارزهای دیجیتال", 12f, muted)
        addSpace()

        val connection = makeCard()
        addText(connection, "وضعیت اتصال", 12f, muted)
        status = addText(
            connection,
            "در حال بررسی سرور...",
            17f,
            gold,
            true
        )
        addCard(connection)

        val stats = makeCard()
        addText(stats, "ارزهای دریافت‌شده", 12f, muted)
        addText(
            stats,
            "${market.size} / ${coins.size}",
            27f,
            gold,
            true
        )
        addCard(stats)

        addText(page, "ارزهای منتخب", 18f, white, true)
        addSpace(8)

        if (market.isEmpty()) {
            addText(page, "در حال دریافت اطلاعات بازار...", 13f, muted)
        } else {
            market.take(5).forEach { addCoinRow(it) }
        }

        val refresh = Button(this).apply {
            text = "به‌روزرسانی بازار"
            setTextColor(bg)
            setBackgroundColor(gold)
            setOnClickListener { loadMarket() }
        }
        page.addView(refresh)
    }

    private fun showMarket() {
        page.removeAllViews()

        addText(page, "بازار ارزها", 22f, white, true)
        addText(page, "قیمت‌ها و تغییرات بازار", 12f, muted)
        addSpace()

        val refresh = Button(this).apply {
            text = "دریافت آخرین اطلاعات"
            setTextColor(bg)
            setBackgroundColor(gold)
            setOnClickListener { loadMarket() }
        }
        page.addView(refresh)
        addSpace()

        if (market.isEmpty()) {
            addText(page, "هنوز اطلاعاتی دریافت نشده است.", 13f, muted)
        } else {
            market.forEach { addCoinRow(it) }
        }
    }

    private fun showAnalysis() {
        page.removeAllViews()

        addText(page, "تحلیل بازار", 22f, white, true)
        addText(page, "گزارش فنی موتور TAHA CRYPTO", 12f, muted)
        addSpace()

        val card = makeCard()
        addText(card, "گزارش آموزشی", 16f, gold, true)
        addSpaceIn(card, 10)

        addText(
            card,
            analysisText,
            13f,
            white
        )
        addCard(card)

        val button = Button(this).apply {
            text = "دریافت گزارش جدید"
            setTextColor(bg)
            setBackgroundColor(gold)
            setOnClickListener { loadAnalysis() }
        }
        page.addView(button)

        addSpace()
        addText(
            page,
            "این گزارش برای آموزش و شناخت بازار است و توصیه خرید یا فروش محسوب نمی‌شود.",
            11f,
            muted
        )
    }

    private fun addSpaceIn(container: LinearLayout, height: Int) {
        container.addView(
            TextView(this),
            LinearLayout.LayoutParams(1, height)
        )
    }

    private fun addCoinRow(coin: Coin) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(15, 15, 15, 15)
            background = rounded(panel, 15)
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        addText(left, coin.symbol, 16f, white, true)
        addText(left, "${coin.symbol} / USDT", 10f, muted)

        row.addView(
            left,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        addText(
            right,
            "$" + numberFormat.format(coin.price),
            15f,
            white,
            true
        )

        addText(
            right,
            String.format(Locale.US, "%+.2f%%", coin.change),
            12f,
            if (coin.change >= 0) green else red
        )

        row.addView(right)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 9
        page.addView(row, params)
    }

    private fun requestJson(path: String): JSONObject {
        val connection =
            URL("$api$path").openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 20000
            connection.requestMethod = "GET"

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream.bufferedReader().use { it.readText() }

            if (code !in 200..299) {
                throw Exception("HTTP $code")
            }

            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun loadMarket() {
        thread {
            try {
                requestJson("/api/health")

                val result = mutableListOf<Coin>()

                for (symbol in coins) {
                    try {
                        val response =
                            requestJson("/api/price?symbol=$symbol")

                        val data = response.optJSONObject("price")
                            ?: continue

                        val price = data.optDouble("price", 0.0)
                        val change = data.optDouble("change", 0.0)

                        if (price > 0) {
                            result.add(Coin(symbol, price, change))
                        }
                    } catch (_: Exception) {
                    }
                }

                runOnUiThread {
                    market = result

                    when (currentPage) {
                        "home" -> {
                            showHome()
                            status.text =
                                if (market.isNotEmpty())
                                    "● اتصال برقرار است"
                                else
                                    "● داده‌ای دریافت نشد"
                            status.setTextColor(
                                if (market.isNotEmpty()) green else red
                            )
                        }
                        "market" -> showMarket()
                    }
                }

            } catch (e: Exception) {
                runOnUiThread {
                    if (currentPage == "home") {
                        showHome()
                        status.text = "اتصال برقرار نشد"
                        status.setTextColor(red)
                    } else if (currentPage == "market") {
                        showMarket()
                    }
                }
            }
        }
    }

    private fun loadAnalysis() {
        analysisText = "در حال دریافت گزارش..."
        showAnalysis()

        thread {
            try {
                val response = requestJson("/api/best")
                val report = response.opt("analysis")

                val result = when (report) {
                    null -> "گزارشی از سرور دریافت نشد."
                    is String -> report
                    else -> report.toString()
                }

                runOnUiThread {
                    analysisText = result
                    if (currentPage == "analysis") showAnalysis()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    analysisText =
                        "دریافت گزارش ناموفق بود.\n\n${e.message ?: "خطای اتصال"}"
                    if (currentPage == "analysis") showAnalysis()
                }
            }
        }
    }
}
