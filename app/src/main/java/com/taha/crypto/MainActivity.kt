package com.taha.crypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val bg = Color.rgb(7, 9, 15)
    private val panel = Color.rgb(19, 23, 34)
    private val gold = Color.rgb(232, 190, 100)
    private val green = Color.rgb(62, 210, 145)
    private val purple = Color.rgb(163, 120, 255)
    private val white = Color.rgb(245, 246, 250)
    private val muted = Color.rgb(143, 151, 169)
    private val red = Color.rgb(240, 95, 105)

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
    private var selectedCoin: Coin? = null
    private var analysisText =
        "برای دریافت گزارش آموزشی، دکمه تحلیل را انتخاب کن."
    private var history = mutableListOf<String>()

    private lateinit var page: LinearLayout
    private lateinit var connectionText: TextView
    private lateinit var countText: TextView

    private val numberFormat =
        NumberFormat.getNumberInstance(Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        buildApp()
        loadMarket()
    }

    private fun rounded(
        color: Int,
        radius: Float = 20f,
        stroke: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT) {
                setStroke(1, stroke)
            }
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, height)
        }
    }

    private fun card(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(17, 16, 17, 16)
            background = rounded(
                panel,
                20f,
                Color.rgb(39, 43, 55)
            )
        }
    }

    private fun addCard(view: View) {
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 13
        page.addView(view, params)
    }

    private fun buildApp() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(21, 20, 21, 15)
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        brand.addView(text("TAHA CRYPTO", 23f, gold, true))
        brand.addView(
            text("ULTIMATE AI TERMINAL", 9f, muted, true)
        )

        header.addView(
            brand,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val live = TextView(this).apply {
            text = "● LIVE"
            textSize = 10f
            setTextColor(green)
            setPadding(12, 8, 12, 8)
            background = rounded(
                Color.rgb(20, 48, 41),
                30f
            )
        }

        header.addView(live)
        root.addView(header)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 8, 18, 18)
        }

        scroll.addView(page)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(5, 10, 5, 10)
            background = rounded(panel, 22f)
        }

        nav.addView(navItem("⌂", "خانه", "home"))
        nav.addView(navItem("◈", "بازار", "market"))
        nav.addView(navItem("✦", "هوش مصنوعی", "analysis"))
        nav.addView(navItem("⚙", "تنظیمات", "settings"))

        val navParams = LinearLayout.LayoutParams(-1, -2)
        navParams.setMargins(12, 4, 12, 9)
        root.addView(nav, navParams)

        setContentView(root)
        showHome()
    }

    private fun navItem(
        symbol: String,
        label: String,
        destination: String
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(9, 5, 9, 5)

            addView(text(symbol, 21f, gold, true))
            addView(text(label, 9f, muted))

            setOnClickListener {
                currentPage = destination
                when (destination) {
                    "home" -> showHome()
                    "market" -> showMarket()
                    "analysis" -> showAnalysis()
                    "settings" -> showSettings()
                }
            }
        }
    }

    private fun title(value: String, subtitle: String) {
        page.addView(text(value, 23f, white, true))
        page.addView(text(subtitle, 11f, muted))
        page.addView(space(17))
    }

    private fun button(
        label: String,
        color: Int = gold,
        action: () -> Unit
    ) {
        val b = TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(bg)
            setPadding(16, 15, 16, 15)
            background = rounded(color, 15f)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 12
        page.addView(b, params)
    }

    private fun showHome() {
        page.removeAllViews()
        title("داشبورد", "خوش اومدی به مرکز بازار دیجیتال")

        val hero = card().apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(42, 34, 54),
                    Color.rgb(20, 25, 38),
                    Color.rgb(15, 34, 33)
                )
            ).apply {
                cornerRadius = 24f
                setStroke(1, Color.rgb(83, 75, 77))
            }
        }

        hero.addView(text("TAHA AI MARKET", 11f, gold, true))
        hero.addView(space(12))
        hero.addView(
            text("بازار رو هوشمندانه بررسی کن", 19f, white, true)
        )
        hero.addView(space(7))
        hero.addView(
            text(
                "قیمت‌ها و گزارش‌های تحلیلی در یک داشبورد",
                11f,
                muted
            )
        )
        hero.addView(space(15))

        val chart = MiniChart(this, green)
        hero.addView(chart, LinearLayout.LayoutParams(-1, 95))

        addCard(hero)

        val connection = card()
        connection.addView(text("وضعیت سرور", 12f, muted))
        connection.addView(space(7))

        connectionText = text(
            "در حال بررسی اتصال...",
            17f,
            gold,
            true
        )
        connection.addView(connectionText)
        addCard(connection)

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val stat1 = card()
        stat1.addView(text("ارزهای دریافت‌شده", 10f, muted))
        countText = text(
            "${market.size} / ${coins.size}",
            25f,
            gold,
            true
        )
        stat1.addView(countText)

        val stat2 = card()
        stat2.addView(text("گزارش‌های این نشست", 10f, muted))
        stat2.addView(
            text("${history.size}", 25f, purple, true)
        )

        stats.addView(
            stat1,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = 6
            }
        )
        stats.addView(
            stat2,
            LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = 6
            }
        )

        addCard(stats)

        page.addView(text("ارزهای منتخب", 18f, white, true))
        page.addView(space(10))

        if (market.isEmpty()) {
            page.addView(
                text(
                    "در انتظار دریافت اطلاعات بازار...",
                    12f,
                    muted
                )
            )
        } else {
            market.take(5).forEach { addCoinRow(it) }
        }

        button("↻  به‌روزرسانی بازار") {
            loadMarket()
        }

        button("✦  رفتن به تحلیل هوش مصنوعی", purple) {
            currentPage = "analysis"
            showAnalysis()
        }
    }

    private fun showMarket() {
        page.removeAllViews()
        title("بازار ارزها", "بررسی قیمت و تغییرات ارزهای منتخب")

        val summary = card()
        summary.addView(
            text("تعداد ارزهای دریافت‌شده", 11f, muted)
        )
        summary.addView(
            text(
                "${market.size} / ${coins.size}",
                27f,
                gold,
                true
            )
        )
        addCard(summary)

        button("↻  دریافت آخرین قیمت‌ها") {
            loadMarket()
        }

        if (market.isEmpty()) {
            page.addView(
                text(
                    "هنوز اطلاعاتی دریافت نشده است.",
                    13f,
                    muted
                )
            )
        } else {
            market.forEach { addCoinRow(it) }
        }
    }

    private fun addCoinRow(coin: Coin) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(15, 14, 15, 14)
            background = rounded(panel, 17f)
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        left.addView(text(coin.symbol, 16f, white, true))
        left.addView(text("${coin.symbol} / USDT", 10f, muted))

        row.addView(
            left,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        right.addView(
            text(
                "\$" + numberFormat.format(coin.price),
                15f,
                white,
                true
            )
        )

        right.addView(
            text(
                String.format(Locale.US, "%+.2f%%", coin.change),
                11f,
                if (coin.change >= 0) green else red,
                true
            )
        )

        row.addView(right)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 9
        page.addView(row, params)

        row.setOnClickListener {
            selectedCoin = coin
            currentPage = "details"
            showDetails()
        }
    }

    private fun showDetails() {
        val coin = selectedCoin ?: return
        page.removeAllViews()

        title(coin.symbol, "جزئیات اطلاعات بازار")

        val box = card()
        box.addView(text("قیمت فعلی", 12f, muted))
        box.addView(
            text(
                "\$" + numberFormat.format(coin.price),
                29f,
                gold,
                true
            )
        )
        box.addView(space(8))
        box.addView(
            text(
                "تغییر ثبت‌شده: " +
                    String.format(
                        Locale.US,
                        "%+.2f%%",
                        coin.change
                    ),
                14f,
                if (coin.change >= 0) green else red,
                true
            )
        )
        addCard(box)

        val info = card()
        info.addView(text("اطلاعات دارایی", 15f, white, true))
        info.addView(space(10))
        info.addView(text("نماد: ${coin.symbol}", 13f, muted))
        info.addView(
            text(
                "جفت اطلاعاتی: ${coin.symbol}/USDT",
                13f,
                muted
            )
        )
        info.addView(space(8))
        info.addView(
            text(
                "این صفحه فقط اطلاعات دریافتی بازار را نمایش می‌دهد.",
                11f,
                muted
            )
        )
        addCard(info)

        button("بازگشت به بازار") {
            currentPage = "market"
            showMarket()
        }
    }

    private fun showAnalysis() {
        page.removeAllViews()
        title(
            "مرکز هوش مصنوعی",
            "TAHA CRYPTO ANALYSIS ENGINE"
        )

        val hero = card().apply {
            background = rounded(
                Color.rgb(34, 25, 54),
                22f,
                Color.rgb(87, 65, 125)
            )
        }

        hero.addView(
            text("✦  AI MARKET REPORT", 11f, purple, true)
        )
        hero.addView(space(9))
        hero.addView(
            text("گزارش تحلیلی بازار", 19f, white, true)
        )
        hero.addView(space(6))
        hero.addView(
            text(
                "گزارش آموزشی بر اساس داده‌های دریافتی بازار",
                11f,
                muted
            )
        )
        addCard(hero)

        val report = card()
        report.addView(text("آخرین گزارش", 15f, gold, true))
        report.addView(space(12))
        report.addView(text(analysisText, 13f, white))
        addCard(report)

        button("✦  دریافت گزارش جدید", purple) {
            loadAnalysis()
        }

        button("مشاهده تاریخچه گزارش‌ها") {
            showHistory()
        }

        page.addView(
            text(
                "این گزارش برای آموزش و شناخت بازار است و توصیه خرید یا فروش نیست.",
                11f,
                muted
            )
        )
    }

    private fun showHistory() {
        page.removeAllViews()
        title(
            "تاریخچه",
            "گزارش‌های دریافت‌شده در این نشست"
        )

        if (history.isEmpty()) {
            page.addView(
                text(
                    "هنوز گزارشی دریافت نشده است.",
                    13f,
                    muted
                )
            )
        } else {
            history.asReversed().forEachIndexed { index, item ->
                val box = card()
                box.addView(
                    text(
                        "گزارش ${history.size - index}",
                        13f,
                        gold,
                        true
                    )
                )
                box.addView(space(8))
                box.addView(text(item, 12f, white))
                addCard(box)
            }
        }

        button("بازگشت به تحلیل") {
            currentPage = "analysis"
            showAnalysis()
        }
    }

    private fun showSettings() {
        page.removeAllViews()
        title("تنظیمات", "شخصی‌سازی TAHA CRYPTO")

        val about = card()
        about.addView(text("درباره برنامه", 16f, gold, true))
        about.addView(space(10))
        about.addView(
            text("TAHA CRYPTO", 15f, white, true)
        )
        about.addView(text("Ultimate Edition", 11f, purple))
        about.addView(space(8))
        about.addView(
            text(
                "داشبورد شخصی نمایش اطلاعات بازار و گزارش‌های تحلیلی.",
                12f,
                muted
            )
        )
        addCard(about)

        val server = card()
        server.addView(
            text("آدرس سرور محلی", 13f, white, true)
        )
        server.addView(space(8))
        server.addView(text(api, 12f, green))
        addCard(server)

        button("بررسی اتصال سرور") {
            checkServer()
        }

        button("بازگشت به خانه") {
            currentPage = "home"
            showHome()
        }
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
            } ?: throw Exception("پاسخی از سرور دریافت نشد")

            val response = stream.bufferedReader().use {
                it.readText()
            }

            if (code !in 200..299) {
                throw Exception("HTTP $code")
            }

            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun checkServer() {
        thread {
            try {
                requestJson("/api/health")

                runOnUiThread {
                    if (currentPage == "home") {
                        connectionText.text =
                            "● اتصال برقرار است"
                        connectionText.setTextColor(green)
                    } else {
                        Toast.makeText(
                            this,
                            "اتصال برقرار است",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "سرور در دسترس نیست",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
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

                        val data =
                            response.optJSONObject("price")
                                ?: continue

                        val price =
                            data.optDouble("price", 0.0)
                        val change =
                            data.optDouble("change", 0.0)

                        if (price > 0) {
                            result.add(
                                Coin(symbol, price, change)
                            )
                        }
                    } catch (_: Exception) {
                        // خطای یک ارز مانع دریافت بقیه ارزها نمی‌شود.
                    }
                }

                runOnUiThread {
                    market = result

                    when (currentPage) {
                        "home" -> {
                            showHome()
                            connectionText.text =
                                if (market.isNotEmpty()) {
                                    "● اتصال برقرار است"
                                } else {
                                    "● داده‌ای دریافت نشد"
                                }

                            connectionText.setTextColor(
                                if (market.isNotEmpty()) green else red
                            )
                        }

                        "market" -> showMarket()
                    }

                    if (market.isEmpty()) {
                        Toast.makeText(
                            this,
                            "اطلاعات بازار دریافت نشد",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (currentPage == "home") {
                        showHome()
                        connectionText.text =
                            "اتصال برقرار نشد"
                        connectionText.setTextColor(red)
                    } else if (currentPage == "market") {
                        showMarket()
                    }

                    Toast.makeText(
                        this,
                        "خطا در دریافت اطلاعات سرور",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun loadAnalysis() {
        if (market.isEmpty()) {
            analysisText =
                "ابتدا اطلاعات بازار را دریافت کن و دوباره گزارش بگیر."

            showAnalysis()
            return
        }

        analysisText = "در حال بررسی اطلاعات بازار..."
        showAnalysis()

        thread {
            try {
                val sorted = market.sortedByDescending {
                    it.change
                }

                val strongest = sorted.first()
                val weakest = sorted.last()

                val average = market.map {
                    it.change
                }.average()

                val positiveCount = market.count {
                    it.change > 0
                }

                val negativeCount = market.count {
                    it.change < 0
                }

                val report = buildString {
                    append("گزارش آموزشی بازار\n\n")

                    append(
                        "تعداد دارایی‌های بررسی‌شده: ${market.size}\n"
                    )

                    append(
                        "تعداد تغییرات مثبت: $positiveCount\n"
                    )

                    append(
                        "تعداد تغییرات منفی: $negativeCount\n\n"
                    )

                    append("بیشترین تغییر مثبت در فهرست:\n")
                    append(
                        "${strongest.symbol}: " +
                            String.format(
                                Locale.US,
                                "%+.2f%%",
                                strongest.change
                            )
                    )

                    append("\n\nکمترین تغییر در فهرست:\n")
                    append(
                        "${weakest.symbol}: " +
                            String.format(
                                Locale.US,
                                "%+.2f%%",
                                weakest.change
                            )
                    )

                    append("\n\nمیانگین تغییر ارزهای بررسی‌شده:\n")
                    append(
                        String.format(
                            Locale.US,
                            "%+.2f%%",
                            average
                        )
                    )

                    append(
                        "\n\nاین اعداد فقط وضعیت داده‌های فعلی را توصیف می‌کنند. " +
                            "برای نتیجه‌گیری باید بازه زمانی، حجم معاملات " +
                            "و روند تاریخی نیز بررسی شوند."
                    )

                    append(
                        "\n\nاین گزارش سیگنال معاملاتی یا توصیه خریدوفروش نیست."
                    )
                }

                runOnUiThread {
                    analysisText = report
                    history.add(report)

                    if (currentPage == "analysis") {
                        showAnalysis()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    analysisText =
                        "دریافت گزارش ناموفق بود.\n" +
                            (e.message ?: "خطای اتصال")

                    if (currentPage == "analysis") {
                        showAnalysis()
                    }
                }
            }
        }
    }

    private inner class MiniChart(
        context: android.content.Context,
        private val lineColor: Int
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private val values = floatArrayOf(
            0.42f, 0.48f, 0.39f, 0.55f,
            0.51f, 0.63f, 0.57f, 0.72f,
            0.66f, 0.78f, 0.70f, 0.86f
        )

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            if (width <= 0 || height <= 0) return

            val padding = 8f
            val chartWidth = width - padding * 2
            val chartHeight = height - padding * 2

            val path = Path()

            values.forEachIndexed { index, value ->
                val x = padding +
                    chartWidth * index / (values.size - 1)

                val y = padding +
                    chartHeight * (1f - value)

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            paint.color = lineColor
            paint.strokeWidth = 3.5f
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND

            canvas.drawPath(path, paint)

            val lastValue = values.last()
            val lastX = padding + chartWidth
            val lastY = padding +
                chartHeight * (1f - lastValue)

            paint.style = Paint.Style.FILL
            canvas.drawCircle(lastX, lastY, 5f, paint)
        }
    }
}
