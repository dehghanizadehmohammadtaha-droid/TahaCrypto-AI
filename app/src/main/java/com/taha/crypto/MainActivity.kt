
package com.taha.crypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.LinearGradient
import android.graphics.Shader
import android.view.Gravity
import android.view.View
import android.view.MotionEvent
import android.view.animation.AlphaAnimation
import android.widget.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.*

class MainActivity : Activity() {

    // ==============================
    // TAHA CRYPTO DESIGN SYSTEM
    // ==============================

    private val bg = Color.rgb(5, 7, 12)
    private val surface = Color.rgb(12, 16, 25)
    private val panel = Color.rgb(18, 23, 34)
    private val panelLight = Color.rgb(25, 31, 44)

    private val gold = Color.rgb(238, 193, 105)
    private val goldLight = Color.rgb(255, 221, 155)
    private val green = Color.rgb(35, 220, 145)
    private val red = Color.rgb(255, 83, 103)
    private val purple = Color.rgb(155, 115, 255)
    private val blue = Color.rgb(75, 160, 255)

    private val white = Color.rgb(245, 247, 252)
    private val muted = Color.rgb(132, 144, 164)
    private val border = Color.rgb(39, 47, 63)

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
    private var history = mutableListOf<String>()

    private var currentPage = "home"
    private var selectedCoin: Coin? = null

    private var analysisText =
        "برای دریافت گزارش بازار، تحلیل جدید را انتخاب کن."

    private var isLoading = false
    private var serverOnline = false

    private lateinit var root: LinearLayout
    private lateinit var page: LinearLayout
    private lateinit var connectionText: TextView
    private lateinit var countText: TextView

    private val numberFormat =
        NumberFormat.getNumberInstance(Locale.US)

    // ==============================
    // INITIALIZATION
    // ==============================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        buildApp()
        loadMarket()
    }

    // ==============================
    // COLOR AND SHAPE HELPERS
    // ==============================

    private fun rounded(
        color: Int,
        radius: Float = 18f,
        stroke: Int = Color.TRANSPARENT,
        strokeWidth: Int = 1
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius

            if (stroke != Color.TRANSPARENT) {
                setStroke(strokeWidth, stroke)
            }
        }
    }

    private fun gradient(
        colors: IntArray,
        radius: Float = 22f,
        orientation: GradientDrawable.Orientation =
            GradientDrawable.Orientation.TL_BR
    ): GradientDrawable {

        return GradientDrawable(
            orientation,
            colors
        ).apply {
            cornerRadius = radius
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // ==============================
    // TEXT SYSTEM
    // ==============================

    private fun makeText(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {

        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)

            if (bold) {
                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
                )
            } else {
                typeface = Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
                )
            }

            gravity = Gravity.CENTER_VERTICAL
            includeFontPadding = true
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        }
    }

    // ==============================
    // CARD SYSTEM
    // ==============================

    private fun makeCard(
        color: Int = panel,
        radius: Float = 21f
    ): LinearLayout {

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(17),
                dp(16),
                dp(17),
                dp(16)
            )

            background = rounded(
                color,
                dp(radius.toInt()).toFloat(),
                border
            )
        }
    }

    private fun addCard(view: View) {
        val params = LinearLayout.LayoutParams(
            -1,
            -2
        )

        params.bottomMargin = dp(13)
        page.addView(view, params)
    }

    // ==============================
    // ANIMATION SYSTEM
    // ==============================

    private fun animateView(view: View) {
        val animation = AlphaAnimation(0f, 1f)

        animation.duration = 280
        view.startAnimation(animation)
    }

    // ==============================
    // NUMBER FORMATTING
    // ==============================

    private fun formatPrice(value: Double): String {
        return when {
            value >= 1000 ->
                numberFormat.format(value)

            value >= 1 ->
                String.format(Locale.US, "%.3f", value)

            value > 0 ->
                String.format(Locale.US, "%.6f", value)

            else -> "—"
        }
    }

    private fun formatChange(value: Double): String {
        return String.format(
            Locale.US,
            "%+.2f%%",
            value
        )
    }

    private fun changeColor(value: Double): Int {
        return if (value >= 0) green else red
    }
    
    // ==============================
    // MAIN APPLICATION LAYOUT
    // ==============================

    private fun buildApp() {

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }

        buildHeader(root)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setPadding(0, 0, 0, dp(10))
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(17),
                dp(12),
                dp(17),
                dp(24)
            )
        }

        scroll.addView(
    page,
    android.widget.FrameLayout.LayoutParams(
        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
    )
)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                -1,
                0,
                1f
            )
        )

        buildBottomNavigation(root)

        setContentView(root)

        showHome()
    }

    // ==============================
    // PREMIUM HEADER
    // ==============================

    private fun buildHeader(container: LinearLayout) {

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            setPadding(
                dp(20),
                dp(17),
                dp(20),
                dp(16)
            )

            background = gradient(
                intArrayOf(
                    Color.rgb(13, 17, 27),
                    Color.rgb(7, 10, 17)
                ),
                0f
            )
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        brandRow.addView(
            makeText(
                "TAHA",
                22f,
                gold,
                true
            )
        )

        brandRow.addView(
            makeText(
                " CRYPTO",
                22f,
                white,
                true
            )
        )

        brand.addView(brandRow)

        brand.addView(
            makeText(
                "ULTIMATE MARKET TERMINAL",
                9f,
                muted,
                true
            )
        )

        header.addView(
            brand,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL

            setPadding(
                dp(11),
                dp(8),
                dp(11),
                dp(8)
            )

            background = rounded(
                Color.rgb(18, 43, 38),
                30f,
                Color.rgb(32, 86, 68)
            )
        }

        status.addView(
            makeText(
                "●",
                9f,
                green,
                true
            )
        )

        val liveText = makeText(
            " LIVE",
            10f,
            green,
            true
        )

        status.addView(liveText)

        header.addView(status)

        container.addView(header)

        val line = View(this).apply {
            setBackgroundColor(
                Color.rgb(31, 37, 49)
            )
        }

        container.addView(
            line,
            LinearLayout.LayoutParams(
                -1,
                dp(1)
            )
        )
    }

    // ==============================
    // BOTTOM NAVIGATION
    // ==============================

    private fun buildBottomNavigation(
        container: LinearLayout
    ) {

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(
                dp(5),
                dp(8),
                dp(5),
                dp(8)
            )

            background = rounded(
                Color.rgb(12, 16, 25),
                22f,
                border
            )
        }

        val items = listOf(
            Triple("⌂", "خانه", "home"),
            Triple("◈", "بازار", "market"),
            Triple("✦", "تحلیل", "analysis"),
            Triple("◷", "تاریخچه", "history"),
            Triple("⚙", "تنظیمات", "settings")
        )

        items.forEach { item ->

            val selected = currentPage == item.third

            val itemView = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER

                setPadding(
                    dp(5),
                    dp(7),
                    dp(5),
                    dp(7)
                )

                background = if (selected) {
                    rounded(
                        Color.rgb(42, 35, 26),
                        15f
                    )
                } else {
                    rounded(
                        Color.TRANSPARENT,
                        15f
                    )
                }

                addView(
                    makeText(
                        item.first,
                        21f,
                        if (selected) gold else muted,
                        true
                    ).apply {
                        gravity = Gravity.CENTER
                    }
                )

                addView(
                    makeText(
                        item.second,
                        9f,
                        if (selected) gold else muted,
                        selected
                    ).apply {
                        gravity = Gravity.CENTER
                    }
                )

                setOnClickListener {
                    navigate(item.third)
                }
            }

            navigation.addView(
                itemView,
                LinearLayout.LayoutParams(
                    0,
                    -2,
                    1f
                )
            )
        }

        val params = LinearLayout.LayoutParams(
            -1,
            -2
        )

        params.setMargins(
            dp(12),
            dp(5),
            dp(12),
            dp(9)
        )

        container.addView(
            navigation,
            params
        )
    }

    // ==============================
    // PAGE NAVIGATION
    // ==============================

    private fun navigate(destination: String) {

        currentPage = destination

        when (destination) {

            "home" -> showHome()

            "market" -> showMarket()

            "analysis" -> showAnalysis()

            "history" -> showHistory()

            "settings" -> showSettings()

            "details" -> showDetails()
        }

        refreshNavigation()
    }

    private fun refreshNavigation() {

        // نوار پایین با بازسازی ساختار اصلی
        // در زمان تغییر صفحه به‌روزرسانی می‌شود.
    }

    // ==============================
    // PAGE TITLE COMPONENT
    // ==============================

    private fun pageTitle(
        heading: String,
        subtitle: String
    ) {

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        container.addView(
            makeText(
                heading,
                25f,
                white,
                true
            )
        )

        container.addView(
            makeText(
                subtitle,
                11f,
                muted
            )
        )

        container.addView(space(17))

        page.addView(container)

        animateView(container)
    }

    // ==============================
    // SECTION DIVIDER
    // ==============================

    private fun sectionTitle(value: String) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val accent = View(this).apply {
            background = rounded(
                gold,
                5f
            )
        }

        row.addView(
            accent,
            LinearLayout.LayoutParams(
                dp(3),
                dp(19)
            )
        )

        val label = makeText(
            value,
            16f,
            white,
            true
        )

        val labelParams = LinearLayout.LayoutParams(
            -2,
            -2
        )

        labelParams.marginStart = dp(9)

        row.addView(label, labelParams)

        page.addView(row)
        page.addView(space(12))
    }

    // ==============================
    // PREMIUM BUTTON
    // ==============================

    private fun addButton(
        label: String,
        action: () -> Unit,
        color: Int = gold
    ) {

        val button = TextView(this).apply {

            text = label
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD

            gravity = Gravity.CENTER

            setTextColor(
                if (color == gold) bg else white
            )

            setPadding(
                dp(15),
                dp(15),
                dp(15),
                dp(15)
            )

            background = rounded(
                color,
                15f
            )

            elevation = dp(2).toFloat()

            setOnClickListener {
                action()
            }
        }

        val params = LinearLayout.LayoutParams(
            -1,
            -2
        )

        params.bottomMargin = dp(11)

        page.addView(button, params)

        animateView(button)
    }

    // ==============================
    // SECTION 2 END
    // ==============================
    // ==============================
    // HOME DASHBOARD
    // ==============================

    private fun showHome() {

        page.removeAllViews()

        pageTitle(
            "داشبورد",
            "به مرکز تحلیل بازار TAHA CRYPTO خوش آمدی"
        )

        addMarketHero()

        addConnectionCard()

        addDashboardStats()

        sectionTitle("نمای کلی بازار")

        addMarketOverview()

        sectionTitle("ارزهای منتخب")

        if (market.isEmpty()) {

            addEmptyMarket()

        } else {

            market.take(5).forEach { coin ->
                addPremiumCoinRow(coin)
            }
        }

        sectionTitle("دسترسی سریع")

        addQuickActions()

        page.addView(space(8))
    }

    // ==============================
    // HERO CARD
    // ==============================

    private fun addMarketHero() {

        val hero = makeCard(
            Color.rgb(17, 22, 34),
            25f
        )

        hero.background = gradient(
            intArrayOf(
                Color.rgb(48, 37, 29),
                Color.rgb(26, 28, 42),
                Color.rgb(13, 37, 34)
            ),
            25f
        )

        hero.addView(
            makeText(
                "TAHA CRYPTO  /  TERMINAL",
                10f,
                goldLight,
                true
            )
        )

        hero.addView(space(15))

        hero.addView(
            makeText(
                "بازار را دقیق‌تر ببین.",
                23f,
                white,
                true
            )
        )

        hero.addView(space(6))

        hero.addView(
            makeText(
                "اطلاعات بازار و گزارش‌های تحلیلی در یک محیط حرفه‌ای.",
                11f,
                Color.rgb(190, 195, 207)
            )
        )

        hero.addView(space(18))

        val chartHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        chartHeader.addView(
            makeText(
                "MARKET MOVEMENT",
                9f,
                muted,
                true
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        chartHeader.addView(
            makeText(
                "LIVE DATA",
                9f,
                green,
                true
            )
        )

        hero.addView(chartHeader)

        hero.addView(space(8))

        val chart = MiniChart(
            this,
            gold
        )

        hero.addView(
            chart,
            LinearLayout.LayoutParams(
                -1,
                dp(100)
            )
        )

        hero.addView(space(8))

        hero.addView(
            makeText(
                "نمودار نمایشی بر اساس داده‌های موجود در برنامه",
                9f,
                muted
            )
        )

        addCard(hero)

        animateView(hero)
    }

    // ==============================
    // SERVER CONNECTION CARD
    // ==============================

    private fun addConnectionCard() {

        val box = makeCard()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val indicator = TextView(this).apply {
            text = if (serverOnline) "●" else "●"
            textSize = 13f

            setTextColor(
                if (serverOnline) green else gold
            )
        }

        row.addView(indicator)

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val infoParams = LinearLayout.LayoutParams(
            0,
            -2,
            1f
        )

        infoParams.marginStart = dp(10)

        info.addView(
            makeText(
                "وضعیت اتصال سرور",
                11f,
                muted
            )
        )

        connectionText = makeText(
            if (serverOnline)
                "اتصال برقرار است"
            else
                "در انتظار بررسی اتصال",
            14f,
            if (serverOnline) green else gold,
            true
        )

        info.addView(connectionText)

        row.addView(info, infoParams)

        val refresh = TextView(this).apply {
            text = "↻"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(gold)
            setPadding(
                dp(10),
                dp(5),
                dp(10),
                dp(5)
            )

            background = rounded(
                panelLight,
                12f
            )

            setOnClickListener {
                checkServer()
            }
        }

        row.addView(refresh)

        box.addView(row)

        addCard(box)
    }

    // ==============================
    // DASHBOARD STATISTICS
    // ==============================

    private fun addDashboardStats() {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val received = makeStatCard(
            "ارزهای دریافت‌شده",
            "${market.size}/${coins.size}",
            gold,
            "◈"
        )

        val reports = makeStatCard(
            "گزارش‌های نشست",
            "${history.size}",
            purple,
            "✦"
        )

        row.addView(
            received,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginEnd = dp(6)
            }
        )

        row.addView(
            reports,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(6)
            }
        )

        addCard(row)
    }

    private fun makeStatCard(
        label: String,
        value: String,
        accent: Int,
        symbol: String
    ): LinearLayout {

        val box = makeCard()

        box.addView(
            makeText(
                symbol,
                19f,
                accent,
                true
            )
        )

        box.addView(space(9))

        box.addView(
            makeText(
                value,
                24f,
                white,
                true
            )
        )

        box.addView(space(4))

        box.addView(
            makeText(
                label,
                10f,
                muted
            )
        )

        return box
    }

    // ==============================
    // MARKET OVERVIEW
    // ==============================

    private fun addMarketOverview() {

        val box = makeCard()

        val positive = market.count {
            it.change > 0
        }

        val negative = market.count {
            it.change < 0
        }

        val unchanged = market.size -
            positive -
            negative

        box.addView(
            makeText(
                "وضعیت ارزهای دریافت‌شده",
                12f,
                white,
                true
            )
        )

        box.addView(space(14))

        addOverviewLine(
            box,
            "افزایش قیمت",
            positive,
            market.size,
            green
        )

        addOverviewLine(
            box,
            "کاهش قیمت",
            negative,
            market.size,
            red
        )

        addOverviewLine(
            box,
            "بدون تغییر",
            unchanged,
            market.size,
            gold
        )

        box.addView(space(8))

        box.addView(
            makeText(
                "این آمار فقط از ارزهایی محاسبه می‌شود که دریافت شده‌اند.",
                9f,
                muted
            )
        )

        addCard(box)
    }

    private fun addOverviewLine(
        parent: LinearLayout,
        label: String,
        value: Int,
        total: Int,
        color: Int
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        row.addView(
            makeText(
                label,
                10f,
                muted
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        row.addView(
            makeText(
                "$value",
                11f,
                color,
                true
            )
        )

        parent.addView(row)

        parent.addView(space(5))

        val track = FrameLayout(this).apply {
            background = rounded(
                Color.rgb(34, 41, 54),
                8f
            )
        }

        val ratio = if (total > 0) {
            value.toFloat() / total.toFloat()
        } else {
            0f
        }

        val bar = View(this).apply {
            background = rounded(
                color,
                8f
            )
        }

        track.addView(
            bar,
            FrameLayout.LayoutParams(
                0,
                dp(6),
                Gravity.START
            ).apply {
                width = 0
            }
        )

        track.post {
            val width = (
                track.width * ratio
            ).toInt()

            val params = bar.layoutParams as FrameLayout.LayoutParams
            params.width = width
            bar.layoutParams = params
        }

        parent.addView(
            track,
            LinearLayout.LayoutParams(
                -1,
                dp(6)
            )
        )

        parent.addView(space(12))
    }

    // ==============================
    // MARKET EMPTY STATE
    // ==============================

    private fun addEmptyMarket() {

        val box = makeCard(
            Color.rgb(16, 21, 32)
        )

        box.gravity = Gravity.CENTER

        box.addView(
            makeText(
                "◈",
                32f,
                gold,
                true
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        box.addView(space(8))

        box.addView(
            makeText(
                "اطلاعات بازار هنوز دریافت نشده",
                13f,
                white,
                true
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        box.addView(space(5))

        box.addView(
            makeText(
                "اتصال سرور را بررسی کن.",
                10f,
                muted
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        addCard(box)
    }

    // ==============================
    // QUICK ACTIONS
    // ==============================

    private fun addQuickActions() {

        addActionCard(
            "◈",
            "مشاهده بازار",
            "قیمت ارزهای منتخب",
            gold
        ) {
            navigate("market")
        }

        addActionCard(
            "✦",
            "مرکز تحلیل",
            "دریافت گزارش آموزشی بازار",
            purple
        ) {
            navigate("analysis")
        }

        addActionCard(
            "◷",
            "تاریخچه گزارش‌ها",
            "مشاهده گزارش‌های قبلی",
            blue
        ) {
            navigate("history")
        }
    }

    private fun addActionCard(
        icon: String,
        heading: String,
        subtitle: String,
        accent: Int,
        action: () -> Unit
    ) {

        val box = makeCard()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconBox = TextView(this).apply {
            text = icon
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = rounded(
                Color.rgb(34, 36, 48),
                14f
            )
        }

        row.addView(
            iconBox,
            LinearLayout.LayoutParams(
                dp(47),
                dp(47)
            )
        )

        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        labels.addView(
            makeText(
                heading,
                13f,
                white,
                true
            )
        )

        labels.addView(
            makeText(
                subtitle,
                10f,
                muted
            )
        )

        val labelParams = LinearLayout.LayoutParams(
            0,
            -2,
            1f
        )

        labelParams.marginStart = dp(12)

        row.addView(labels, labelParams)

        row.addView(
            makeText(
                "‹",
                24f,
                muted,
                true
            )
        )

        box.addView(row)

        box.setOnClickListener {
            action()
        }

        addCard(box)
    }

    // ==============================
    // SECTION 3 END
    // ==============================
    // ==============================
    // PREMIUM MARKET SCREEN
    // ==============================

    private fun showMarket() {

        page.removeAllViews()

        pageTitle(
            "بازار ارزها",
            "LIVE CRYPTOCURRENCY MARKET"
        )

        addMarketSummary()

        addMarketSearchInfo()

        sectionTitle("لیست دارایی‌ها")

        if (market.isEmpty()) {

            addEmptyMarket()

        } else {

            market.forEachIndexed { index, coin ->

                addPremiumCoinRow(
                    coin,
                    index
                )
            }
        }

        addButton(
            if (isLoading) "در حال دریافت اطلاعات..." else "↻  به‌روزرسانی بازار",
            {
                loadMarket()
            }
        )

        page.addView(space(10))
    }

    // ==============================
    // MARKET SUMMARY
    // ==============================

    private fun addMarketSummary() {

        val box = makeCard()

        box.addView(
            makeText(
                "MARKET WATCH",
                10f,
                gold,
                true
            )
        )

        box.addView(space(10))

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        left.addView(
            makeText(
                "دارایی‌های دریافت‌شده",
                10f,
                muted
            )
        )

        left.addView(
            makeText(
                "${market.size} / ${coins.size}",
                26f,
                white,
                true
            )
        )

        row.addView(
            left,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        val status = TextView(this).apply {
            text = if (serverOnline) "ONLINE" else "WAITING"
            textSize = 9f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(
                if (serverOnline) green else gold
            )
            setPadding(
                dp(11),
                dp(8),
                dp(11),
                dp(8)
            )
            background = rounded(
                if (serverOnline)
                    Color.rgb(18, 49, 40)
                else
                    Color.rgb(54, 43, 25),
                12f
            )
        }

        row.addView(status)

        box.addView(row)

        box.addView(space(12))

        val progress = FrameLayout(this).apply {
            background = rounded(
                Color.rgb(36, 43, 56),
                10f
            )
        }

        val bar = View(this).apply {
            background = gradient(
                intArrayOf(
                    gold,
                    green
                ),
                10f
            )
        }

        val ratio = if (coins.isNotEmpty()) {
            market.size.toFloat() / coins.size
        } else {
            0f
        }

        progress.addView(
            bar,
            FrameLayout.LayoutParams(
                0,
                dp(7),
                Gravity.START
            )
        )

        progress.post {
            val params =
                bar.layoutParams as FrameLayout.LayoutParams

            params.width = (
                progress.width * ratio
            ).toInt()

            bar.layoutParams = params
        }

        box.addView(
            progress,
            LinearLayout.LayoutParams(
                -1,
                dp(7)
            )
        )

        addCard(box)
    }

    // ==============================
    // MARKET DESCRIPTION
    // ==============================

    private fun addMarketSearchInfo() {

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                dp(13),
                dp(12),
                dp(13),
                dp(12)
            )
            background = rounded(
                Color.rgb(20, 25, 37),
                14f
            )
        }

        box.addView(
            makeText(
                "◈",
                18f,
                gold,
                true
            )
        )

        val label = makeText(
            "قیمت‌ها بر اساس داده دریافتی سرور",
            10f,
            muted
        )

        val params = LinearLayout.LayoutParams(
            0,
            -2,
            1f
        )

        params.marginStart = dp(9)

        box.addView(label, params)

        page.addView(
            box,
            LinearLayout.LayoutParams(
                -1,
                -2
            ).apply {
                bottomMargin = dp(16)
            }
        )
    }

    // ==============================
    // PREMIUM COIN ROW
    // ==============================

    private fun addPremiumCoinRow(
        coin: Coin,
        index: Int = 0
    ) {

        val box = makeCard(
            Color.rgb(15, 20, 31),
            18f
        )

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val icon = TextView(this).apply {

            text = coinIcon(coin.symbol)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD

            gravity = Gravity.CENTER

            setTextColor(
                coinColor(coin.symbol)
            )

            background = rounded(
                Color.rgb(31, 37, 51),
                15f
            )
        }

        row.addView(
            icon,
            LinearLayout.LayoutParams(
                dp(43),
                dp(43)
            )
        )

        val nameColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        nameColumn.addView(
            makeText(
                coin.symbol,
                14f,
                white,
                true
            )
        )

        nameColumn.addView(
            makeText(
                "${coin.symbol}/USDT",
                9f,
                muted
            )
        )

        val nameParams = LinearLayout.LayoutParams(
            0,
            -2,
            1f
        )

        nameParams.marginStart = dp(11)

        row.addView(
            nameColumn,
            nameParams
        )

        val priceColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        priceColumn.addView(
            makeText(
                "$" + formatPrice(coin.price),
                13f,
                white,
                true
            ).apply {
                gravity = Gravity.END
            }
        )

        val change = TextView(this).apply {

            text = formatChange(coin.change)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD

            setTextColor(
                changeColor(coin.change)
            )

            gravity = Gravity.CENTER

            setPadding(
                dp(8),
                dp(5),
                dp(8),
                dp(5)
            )

            background = rounded(
                if (coin.change >= 0)
                    Color.rgb(18, 53, 42)
                else
                    Color.rgb(57, 28, 38),
                9f
            )
        }

        priceColumn.addView(space(5))
        priceColumn.addView(change)

        row.addView(priceColumn)

        box.addView(row)

        box.setOnClickListener {

            selectedCoin = coin

            navigate("details")
        }

        val params = LinearLayout.LayoutParams(
            -1,
            -2
        )

        params.bottomMargin = dp(9)

        page.addView(box, params)

        animateView(box)
    }

    // ==============================
    // COIN ICONS
    // ==============================

    private fun coinIcon(symbol: String): String {

        return when (symbol) {
            "BTC" -> "₿"
            "ETH" -> "Ξ"
            "BNB" -> "◆"
            "SOL" -> "◎"
            "XRP" -> "✕"
            "ADA" -> "A"
            "DOGE" -> "Ð"
            "TRX" -> "T"
            "TON" -> "◉"
            "LINK" -> "⬡"
            else -> "◈"
        }
    }

    // ==============================
    // COIN COLORS
    // ==============================

    private fun coinColor(symbol: String): Int {

        return when (symbol) {
            "BTC" -> Color.rgb(247, 165, 55)
            "ETH" -> Color.rgb(145, 160, 235)
            "BNB" -> Color.rgb(245, 190, 55)
            "SOL" -> Color.rgb(125, 220, 185)
            "XRP" -> Color.rgb(180, 190, 205)
            "ADA" -> Color.rgb(65, 130, 245)
            "DOGE" -> Color.rgb(205, 175, 80)
            "TRX" -> Color.rgb(245, 75, 85)
            "TON" -> Color.rgb(65, 165, 245)
            "LINK" -> Color.rgb(65, 115, 230)
            else -> gold
        }
    }

    // ==============================
    // SECTION 4 END
    // ==============================
    // ==============================
    // COIN DETAILS SCREEN
    // ==============================

    private fun showDetails() {

        val coin = selectedCoin ?: return

        page.removeAllViews()

        pageTitle(
            coin.symbol,
            "ASSET OVERVIEW / MARKET DETAILS"
        )

        addDetailsHero(coin)

        addDetailsStatistics(coin)

        addDetailsChart(coin)

        addDetailsInformation(coin)

        addButton(
            "↻  به‌روزرسانی اطلاعات",
            {
                refreshSelectedCoin(coin.symbol)
            }
        )

        addButton(
            "‹  بازگشت به بازار",
            {
                navigate("market")
            },
            panelLight
        )
    }

    // ==============================
    // DETAILS HERO
    // ==============================

    private fun addDetailsHero(coin: Coin) {

        val box = makeCard(
            Color.rgb(20, 25, 38),
            24f
        )

        box.background = gradient(
            intArrayOf(
                Color.rgb(49, 39, 28),
                Color.rgb(24, 29, 42),
                Color.rgb(17, 22, 34)
            ),
            24f
        )

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val icon = TextView(this).apply {
            text = coinIcon(coin.symbol)
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(coinColor(coin.symbol))
            background = rounded(
                Color.rgb(36, 41, 54),
                17f
            )
        }

        top.addView(
            icon,
            LinearLayout.LayoutParams(
                dp(57),
                dp(57)
            )
        )

        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        labels.addView(
            makeText(
                coin.symbol,
                19f,
                white,
                true
            )
        )

        labels.addView(
            makeText(
                "${coin.symbol} / USDT",
                10f,
                muted
            )
        )

        val labelParams = LinearLayout.LayoutParams(
            0,
            -2,
            1f
        )

        labelParams.marginStart = dp(12)

        top.addView(labels, labelParams)

        top.addView(
            makeText(
                "● LIVE",
                10f,
                green,
                true
            )
        )

        box.addView(top)

        box.addView(space(22))

        box.addView(
            makeText(
                "CURRENT PRICE",
                9f,
                muted,
                true
            )
        )

        box.addView(space(5))

        box.addView(
            makeText(
                "$" + formatPrice(coin.price),
                29f,
                goldLight,
                true
            )
        )

        box.addView(space(9))

        val changeLabel = TextView(this).apply {
            text = formatChange(coin.change)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(changeColor(coin.change))
            setPadding(
                dp(10),
                dp(7),
                dp(10),
                dp(7)
            )

            background = rounded(
                if (coin.change >= 0)
                    Color.rgb(18, 57, 44)
                else
                    Color.rgb(59, 29, 39),
                10f
            )
        }

        box.addView(changeLabel)

        addCard(box)

        animateView(box)
    }

    // ==============================
    // DETAILS STATISTICS
    // ==============================

    private fun addDetailsStatistics(coin: Coin) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val priceCard = makeStatCard(
            "قیمت فعلی",
            "$" + formatPrice(coin.price),
            gold,
            "◈"
        )

        val changeCard = makeStatCard(
            "تغییر ثبت‌شده",
            formatChange(coin.change),
            changeColor(coin.change),
            "↕"
        )

        row.addView(
            priceCard,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginEnd = dp(6)
            }
        )

        row.addView(
            changeCard,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(6)
            }
        )

        addCard(row)
    }

    // ==============================
    // DETAILS CHART
    // ==============================

    private fun addDetailsChart(coin: Coin) {

        val box = makeCard()

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        header.addView(
            makeText(
                "نمودار تغییرات",
                15f,
                white,
                true
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        header.addView(
            makeText(
                "MARKET VIEW",
                9f,
                gold,
                true
            )
        )

        box.addView(header)

        box.addView(space(15))

        val chart = MiniChart(
            this,
            if (coin.change >= 0) green else red
        )

        box.addView(
            chart,
            LinearLayout.LayoutParams(
                -1,
                dp(145)
            )
        )

        box.addView(space(10))

        box.addView(
            makeText(
                "نمودار نمایشی است و تاریخچه واقعی قیمت را نشان نمی‌دهد.",
                9f,
                muted
            )
        )

        addCard(box)
    }

    // ==============================
    // DETAILS INFORMATION
    // ==============================

    private fun addDetailsInformation(coin: Coin) {

        val box = makeCard()

        box.addView(
            makeText(
                "مشخصات دارایی",
                15f,
                white,
                true
            )
        )

        box.addView(space(15))

        addInfoRow(
            box,
            "نماد دارایی",
            coin.symbol
        )

        addInfoRow(
            box,
            "جفت معاملاتی",
            "${coin.symbol}/USDT"
        )

        addInfoRow(
            box,
            "قیمت دریافتی",
            "$" + formatPrice(coin.price)
        )

        addInfoRow(
            box,
            "درصد تغییر",
            formatChange(coin.change)
        )

        addInfoRow(
            box,
            "منبع اطلاعات",
            "Local Market API"
        )

        box.addView(space(8))

        box.addView(
            makeText(
                "اطلاعات این صفحه صرفاً برای نمایش و آموزش بازار است.",
                10f,
                muted
            )
        )

        addCard(box)
    }

    // ==============================
    // INFORMATION ROW
    // ==============================

    private fun addInfoRow(
        parent: LinearLayout,
        label: String,
        value: String
    ) {

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                0,
                dp(10),
                0,
                dp(10)
            )
        }

        row.addView(
            makeText(
                label,
                11f,
                muted
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        row.addView(
            makeText(
                value,
                11f,
                white,
                true
            )
        )

        parent.addView(row)

        val divider = View(this).apply {
            setBackgroundColor(
                Color.rgb(38, 44, 57)
            )
        }

        parent.addView(
            divider,
            LinearLayout.LayoutParams(
                -1,
                dp(1)
            )
        )
    }

    // ==============================
    // REFRESH SELECTED COIN
    // ==============================

    private fun refreshSelectedCoin(symbol: String) {

        if (isLoading) return

        isLoading = true

        Toast.makeText(
            this,
            "در حال دریافت اطلاعات...",
            Toast.LENGTH_SHORT
        ).show()

        thread {

            try {

                
                val response = requestJson(
                    "/api/price?symbol=$symbol"
                ) ?: throw Exception("سرور پاسخ نداد")

                val data = response.optJSONObject("price")
                    ?: throw Exception("ساختار پاسخ قیمت نامعتبر است")

                val newPrice = data.optDouble(
                    "price",
                    0.0
                )

                val newChange = data.optDouble(
                    "change",
                    0.0
                )

                if (newPrice <= 0) {
                    throw Exception("قیمت معتبر دریافت نشد")
                }


                runOnUiThread {

                    val updated = Coin(
                        symbol,
                        newPrice,
                        newChange
                    )

                    val index = market.indexOfFirst {
                        it.symbol == symbol
                    }

                    if (index >= 0) {
                        market[index] = updated
                    }

                    selectedCoin = updated

                    isLoading = false

                    showDetails()

                    Toast.makeText(
                        this,
                        "اطلاعات به‌روزرسانی شد",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                runOnUiThread {

                    isLoading = false

                    Toast.makeText(
                        this,
                        "خطا در دریافت اطلاعات: " +
                            (e.message ?: "اتصال ناموفق"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // ==============================
    // SECTION 5 END
    // ==============================
    // ==============================
    // AI ANALYSIS CENTER
    // ==============================

    private fun showAnalysis() {

        page.removeAllViews()

        pageTitle(
            "مرکز تحلیل",
            "TAHA CRYPTO INTELLIGENCE CENTER"
        )

        addAnalysisHero()

        addAnalysisOverview()

        sectionTitle("گزارش آخر")

        val report = makeCard(
            Color.rgb(20, 25, 38)
        )

        report.addView(
            makeText(
                "✦  MARKET REPORT",
                10f,
                purple,
                true
            )
        )

        report.addView(space(12))

        report.addView(
            makeText(
                analysisText,
                12f,
                white
            )
        )

        addCard(report)

        addButton(
            if (isLoading) "در حال آماده‌سازی گزارش..." else "✦  تولید گزارش جدید",
            {
                loadAnalysis()
            },
            purple
        )

        addButton(
            "مشاهده تاریخچه گزارش‌ها",
            {
                navigate("history")
            },
            panelLight
        )

        page.addView(space(8))

        page.addView(
            makeText(
                "گزارش‌ها برای آموزش و بررسی آماری هستند و توصیه خرید یا فروش محسوب نمی‌شوند.",
                10f,
                muted
            )
        )
    }

    // ==============================
    // ANALYSIS HERO
    // ==============================

    private fun addAnalysisHero() {

        val box = makeCard(
            Color.rgb(31, 24, 49),
            24f
        )

        box.background = gradient(
            intArrayOf(
                Color.rgb(58, 39, 82),
                Color.rgb(29, 27, 49),
                Color.rgb(17, 23, 36)
            ),
            24f
        )

        box.addView(
            makeText(
                "✦  TAHA AI ENGINE",
                11f,
                goldLight,
                true
            )
        )

        box.addView(space(14))

        box.addView(
            makeText(
                "تحلیل داده‌محور بازار",
                21f,
                white,
                true
            )
        )

        box.addView(space(7))

        box.addView(
            makeText(
                "بررسی تغییرات قیمت و وضعیت ارزهای دریافت‌شده",
                10f,
                Color.rgb(194, 187, 210)
            )
        )

        box.addView(space(16))

        val status = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        status.addView(
            makeText(
                "●",
                10f,
                green,
                true
            )
        )

        status.addView(
            makeText(
                " DATA ANALYSIS READY",
                9f,
                green,
                true
            )
        )

        box.addView(status)

        addCard(box)
    }

    // ==============================
    // ANALYSIS OVERVIEW
    // ==============================

    private fun addAnalysisOverview() {

        val positive = market.count {
            it.change > 0
        }

        val negative = market.count {
            it.change < 0
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        row.addView(
            makeStatCard(
                "مثبت",
                "$positive",
                green,
                "↗"
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginEnd = dp(5)
            }
        )

        row.addView(
            makeStatCard(
                "منفی",
                "$negative",
                red,
                "↘"
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(5)
                marginEnd = dp(5)
            }
        )

        row.addView(
            makeStatCard(
                "کل",
                "${market.size}",
                gold,
                "◈"
            ),
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(5)
            }
        )

        addCard(row)
    }

    // ==============================
    // GENERATE MARKET REPORT
    // ==============================

    private fun loadAnalysis() {

        if (isLoading) return

        if (market.isEmpty()) {

            Toast.makeText(
                this,
                "ابتدا اطلاعات بازار را دریافت کن.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        isLoading = true

        val snapshot = market.toList()

        thread {

            try {

                val positive = snapshot.filter {
                    it.change > 0
                }

                val negative = snapshot.filter {
                    it.change < 0
                }

                val neutral = snapshot.filter {
                    it.change == 0.0
                }

                val average = snapshot.map {
                    it.change
                }.average()

                val strongest = snapshot.maxByOrNull {
                    it.change
                }

                val weakest = snapshot.minByOrNull {
                    it.change
                }

                val total = snapshot.size

                val positivePercent =
                    positive.size * 100.0 / total

                val negativePercent =
                    negative.size * 100.0 / total

                val report = buildString {

                    appendLine("TAHA CRYPTO MARKET REPORT")
                    appendLine("========================")
                    appendLine()

                    appendLine("تعداد دارایی‌های بررسی‌شده: $total")
                    appendLine()

                    appendLine("وضعیت بازار:")
                    appendLine(
                        "ارزهای مثبت: ${positive.size}"
                    )
                    appendLine(
                        "ارزهای منفی: ${negative.size}"
                    )
                    appendLine(
                        "بدون تغییر: ${neutral.size}"
                    )

                    appendLine()

                    appendLine(
                        "سهم ارزهای مثبت: ${
                            String.format(
                                Locale.US,
                                "%.1f",
                                positivePercent
                            )
                        }٪"
                    )

                    appendLine(
                        "سهم ارزهای منفی: ${
                            String.format(
                                Locale.US,
                                "%.1f",
                                negativePercent
                            )
                        }٪"
                    )

                    appendLine()

                    appendLine(
                        "میانگین تغییر ثبت‌شده: ${
                            formatChange(average)
                        }"
                    )

                    appendLine()

                    strongest?.let {

                        appendLine(
                            "بیشترین تغییر مثبت: ${it.symbol}"
                        )

                        appendLine(
                            formatChange(it.change)
                        )
                    }

                    appendLine()

                    weakest?.let {

                        appendLine(
                            "بیشترین تغییر منفی: ${it.symbol}"
                        )

                        appendLine(
                            formatChange(it.change)
                        )
                    }

                    appendLine()

                    appendLine("تفسیر آماری:")

                    when {
                        positive.size > negative.size -> {
                            appendLine(
                                "در داده‌های دریافت‌شده، تعداد ارزهای مثبت بیشتر است."
                            )
                        }

                        negative.size > positive.size -> {
                            appendLine(
                                "در داده‌های دریافت‌شده، تعداد ارزهای منفی بیشتر است."
                            )
                        }

                        else -> {
                            appendLine(
                                "تعداد ارزهای مثبت و منفی برابر است."
                            )
                        }
                    }

                    appendLine()

                    appendLine(
                        "این بررسی فقط وضعیت تغییرات ثبت‌شده را توصیف می‌کند."
                    )

                    appendLine(
                        "برای نتیجه‌گیری درباره روند آینده، داده‌های بیشتری لازم است."
                    )

                    appendLine()

                    appendLine(
                        "نوع گزارش: تحلیل آماری آموزشی"
                    )
                }

                runOnUiThread {

                    analysisText = report

                    history.add(
                        0,
                        report
                    )

                    isLoading = false

                    if (currentPage == "analysis") {
                        showAnalysis()
                    }

                    Toast.makeText(
                        this,
                        "گزارش جدید آماده شد",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                runOnUiThread {

                    isLoading = false

                    Toast.makeText(
                        this,
                        "ساخت گزارش ناموفق بود",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // ==============================
    // HISTORY SCREEN
    // ==============================

    private fun showHistory() {

        page.removeAllViews()

        pageTitle(
            "تاریخچه گزارش‌ها",
            "YOUR ANALYSIS ARCHIVE"
        )

        val summary = makeCard()

        summary.addView(
            makeText(
                "گزارش‌های ذخیره‌شده در این نشست",
                11f,
                muted
            )
        )

        summary.addView(space(6))

        summary.addView(
            makeText(
                "${history.size}",
                28f,
                gold,
                true
            )
        )

        addCard(summary)

        if (history.isEmpty()) {

            val empty = makeCard()

            empty.gravity = Gravity.CENTER

            empty.addView(
                makeText(
                    "◷",
                    34f,
                    gold,
                    true
                ).apply {
                    gravity = Gravity.CENTER
                }
            )

            empty.addView(space(10))

            empty.addView(
                makeText(
                    "هنوز گزارشی وجود ندارد",
                    14f,
                    white,
                    true
                ).apply {
                    gravity = Gravity.CENTER
                }
            )

            empty.addView(space(5))

            empty.addView(
                makeText(
                    "از بخش تحلیل یک گزارش جدید بساز.",
                    10f,
                    muted
                ).apply {
                    gravity = Gravity.CENTER
                }
            )

            addCard(empty)

        } else {

            sectionTitle("گزارش‌های قبلی")

            history.forEachIndexed { index, item ->

                val box = makeCard()

                box.addView(
                    makeText(
                        "REPORT #${history.size - index}",
                        10f,
                        gold,
                        true
                    )
                )

                box.addView(space(10))

                box.addView(
                    makeText(
                        item,
                        11f,
                        white
                    )
                )

                box.addView(space(10))

                val button = TextView(this).apply {

                    text = "کپی گزارش"
                    textSize = 10f
                    gravity = Gravity.CENTER
                    setTextColor(gold)
                    setPadding(
                        dp(12),
                        dp(9),
                        dp(12),
                        dp(9)
                    )

                    background = rounded(
                        Color.rgb(40, 35, 27),
                        10f
                    )

                    setOnClickListener {

                        val clipboard =
                            getSystemService(
                                CLIPBOARD_SERVICE
                            ) as android.content.ClipboardManager

                        val clip =
                            android.content.ClipData.newPlainText(
                                "TAHA CRYPTO REPORT",
                                item
                            )

                        clipboard.setPrimaryClip(clip)

                        Toast.makeText(
                            this@MainActivity,
                            "گزارش کپی شد",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                box.addView(
                    button,
                    LinearLayout.LayoutParams(
                        -1,
                        -2
                    )
                )

                addCard(box)
            }
        }

        addButton(
            "بازگشت به مرکز تحلیل",
            {
                navigate("analysis")
            },
            panelLight
        )
    }

    // ==============================
    // SECTION 6 END
    // ==============================
    // ==============================
    // SETTINGS SCREEN
    // ==============================

    private fun showSettings() {

        page.removeAllViews()

        pageTitle(
            "تنظیمات",
            "TAHA CRYPTO CONTROL CENTER"
        )

        addSettingsProfile()

        sectionTitle("اتصال و داده‌ها")

        addServerStatusCard()

        addButton(
            "بررسی اتصال سرور",
            {
                checkServer()
            },
            green
        )

        addButton(
            "به‌روزرسانی اطلاعات بازار",
            {
                loadMarket()
            },
            gold
        )

        sectionTitle("اطلاعات برنامه")

        addSettingItem(
            "نام برنامه",
            "TAHA CRYPTO",
            "◈"
        )

        addSettingItem(
            "نسخه",
            "1.0.0 ULTIMATE",
            "✦"
        )

        addSettingItem(
            "حالت نمایش",
            "Dark Premium",
            "◐"
        )

        addSettingItem(
            "زبان",
            "فارسی",
            "文"
        )

        sectionTitle("درباره")

        val about = makeCard()

        about.addView(
            makeText(
                "TAHA CRYPTO",
                17f,
                gold,
                true
            )
        )

        about.addView(space(8))

        about.addView(
            makeText(
                "یک داشبورد شخصی برای مشاهده قیمت‌ها، بررسی تغییرات بازار و ساخت گزارش‌های آماری آموزشی.",
                11f,
                muted
            )
        )

        about.addView(space(12))

        about.addView(
            makeText(
                "POWERED BY TAHA",
                9f,
                goldLight,
                true
            )
        )

        addCard(about)

        page.addView(space(12))
    }

    // ==============================
    // SETTINGS PROFILE
    // ==============================

    private fun addSettingsProfile() {

        val card = makeCard()

        card.background = gradient(
            intArrayOf(
                Color.rgb(48, 39, 27),
                Color.rgb(27, 29, 36)
            ),
            20f
        )

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logo = TextView(this).apply {

            text = "T"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.DEFAULT_BOLD

            background = rounded(
                gold,
                18f
            )
        }

        row.addView(
            logo,
            LinearLayout.LayoutParams(
                dp(58),
                dp(58)
            )
        )

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        info.addView(
            makeText(
                "TAHA CRYPTO",
                17f,
                white,
                true
            )
        )

        info.addView(space(5))

        info.addView(
            makeText(
                "Personal Crypto Dashboard",
                9f,
                muted
            )
        )

        row.addView(
            info,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(14)
            }
        )

        card.addView(row)

        addCard(card)
    }

    // ==============================
    // SERVER STATUS
    // ==============================

    private fun addServerStatusCard() {

        val card = makeCard()

        card.addView(
            makeText(
                "LOCAL API SERVER",
                10f,
                gold,
                true
            )
        )

        card.addView(space(12))

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dot = TextView(this).apply {

            text = "●"
            textSize = 15f

            setTextColor(
                if (serverOnline) green else red
            )
        }

        statusRow.addView(dot)

        statusRow.addView(
            makeText(
                if (serverOnline) " متصل" else " قطع ارتباط",
                13f,
                if (serverOnline) green else red,
                true
            )
        )

        card.addView(statusRow)

        card.addView(space(9))

        card.addView(
            makeText(
                api,
                10f,
                muted
            )
        )

        addCard(card)
    }

    // ==============================
    // SETTING ITEM
    // ==============================

    private fun addSettingItem(
        title: String,
        value: String,
        symbol: String
    ) {

        val card = makeCard(
            panel
        )

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        row.addView(
            makeText(
                symbol,
                19f,
                gold,
                true
            )
        )

        val info = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        info.addView(
            makeText(
                title,
                12f,
                white,
                true
            )
        )

        info.addView(space(3))

        info.addView(
            makeText(
                value,
                9f,
                muted
            )
        )

        row.addView(
            info,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            ).apply {
                marginStart = dp(13)
            }
        )

        row.addView(
            makeText(
                "›",
                22f,
                muted
            )
        )

        card.addView(row)

        addCard(card)
    }

    // ==============================
    // SECTION 7 END
    // ==============================
    // ==============================
    // API NETWORK ENGINE
    // ==============================

    private fun requestJson(
        path: String
    ): JSONObject? {

        var connection: HttpURLConnection? = null

        return try {

            val url = URL("$api$path")

            connection =
                (url.openConnection() as HttpURLConnection).apply {

                    requestMethod = "GET"
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty(
                        "Accept",
                        "application/json"
                    )
                }

            val responseCode =
                connection.responseCode

            if (responseCode !in 200..299) {
                null
            } else {

                val response =
                    connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }

                JSONObject(response)
            }

        } catch (e: Exception) {

            null

        } finally {

            connection?.disconnect()
        }
    }

    // ==============================
    // CHECK SERVER CONNECTION
    // ==============================

    private fun checkServer() {

        thread {

            val result =
                requestJson("/api/health")

            val online =
                result != null

            runOnUiThread {

                serverOnline = online

                if (currentPage == "settings") {
                    showSettings()
                }

                Toast.makeText(
                    this,
                    if (online)
                        "اتصال سرور برقرار است"
                    else
                        "سرور در دسترس نیست؛ Termux را بررسی کن",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ==============================
    // LOAD MARKET DATA
    // ==============================

    private fun loadMarket() {

        if (isLoading) return

        isLoading = true

        thread {

            val updatedCoins =
                mutableListOf<Coin>()

            var successfulRequests = 0

            for (symbol in coins) {

                try {

                    val response =
                        requestJson(
                            "/api/price?symbol=$symbol"
                        )

                    val data =
                        response?.optJSONObject("price")

                    if (data != null) {

                        val price =
                            data.optDouble("price", 0.0)

                        val change =
                            data.optDouble("change", 0.0)

                        if (
                            price.isFinite() &&
                            change.isFinite() &&
                            price > 0.0
                        ) {

                            updatedCoins.add(
                                Coin(
                                    symbol = symbol,
                                    price = price,
                                    change = change
                                )
                            )

                            successfulRequests++
                        }
                    }

                } catch (e: Exception) {
                    // Skip unavailable coin data.
                }
            }

            runOnUiThread {

                if (updatedCoins.isNotEmpty()) {

                    market.clear()
                    market.addAll(updatedCoins)

                    serverOnline = true

                } else {

                    serverOnline = false
                }

                isLoading = false

                when (currentPage) {

                    "home" -> showHome()

                    "market" -> showMarket()

                    "details" -> {

                        val selectedSymbol =
                            selectedCoin?.symbol

                        selectedCoin =
                            market.firstOrNull {
                                it.symbol == selectedSymbol
                            }

                        if (selectedCoin != null) {
                            showDetails()
                        } else {
                            navigate("market")
                        }
                    }

                    "analysis" -> showAnalysis()

                    "settings" -> showSettings()
                }

                val message =
                    if (successfulRequests > 0) {
                        "$successfulRequests ارز به‌روزرسانی شد"
                    } else {
                        "دریافت اطلاعات ناموفق بود"
                    }

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ==============================
    // SECTION 8 END
    // ==============================
    // ==============================
    // PREMIUM MINI CHART
    // ==============================

    private inner class MiniChart(
        context: android.content.Context,
        private val chartColor: Int = gold
    ) : View(context) {

        private val linePaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color = chartColor
            strokeWidth = dp(2).toFloat()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val fillPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        )

        private val gridPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color = Color.argb(35, 255, 255, 255)
            strokeWidth = dp(1).toFloat()
        }

        private val pointPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {
            color = chartColor
            style = Paint.Style.FILL
        }

        private val chartPath = Path()
        private val fillPath = Path()

        private val values = listOf(
            42f, 45f, 43f, 48f, 46f,
            51f, 49f, 54f, 52f, 57f,
            55f, 60f, 58f, 64f, 62f,
            67f, 65f, 71f, 68f, 74f
        )

        override fun onDraw(canvas: Canvas) {

            super.onDraw(canvas)

            val left = dp(8).toFloat()
            val right = width - dp(8).toFloat()
            val top = dp(12).toFloat()
            val bottom = height - dp(12).toFloat()

            val chartWidth = right - left
            val chartHeight = bottom - top

            if (chartWidth <= 0 || chartHeight <= 0) {
                return
            }

            // Horizontal grid lines
            for (i in 0..3) {

                val y =
                    top + chartHeight * i / 3f

                canvas.drawLine(
                    left,
                    y,
                    right,
                    y,
                    gridPaint
                )
            }

            val minValue =
                values.minOrNull() ?: 0f

            val maxValue =
                values.maxOrNull() ?: 1f

            val range =
                (maxValue - minValue).coerceAtLeast(1f)

            chartPath.reset()
            fillPath.reset()

            values.forEachIndexed { index, value ->

                val x =
                    left +
                    chartWidth * index /
                    (values.size - 1).toFloat()

                val normalized =
                    (value - minValue) / range

                val y =
                    bottom - normalized * chartHeight

                if (index == 0) {

                    chartPath.moveTo(x, y)

                    fillPath.moveTo(x, bottom)
                    fillPath.lineTo(x, y)

                } else {

                    chartPath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }

            fillPath.lineTo(right, bottom)
            fillPath.close()

            fillPaint.shader =
                LinearGradient(
                    0f,
                    top,
                    0f,
                    bottom,
                    Color.argb(
                        90,
                        Color.red(chartColor),
                        Color.green(chartColor),
                        Color.blue(chartColor)
                    ),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )

            canvas.drawPath(
                fillPath,
                fillPaint
            )

            canvas.drawPath(
                chartPath,
                linePaint
            )

            val lastValue =
                values.last()

            val lastY =
                bottom -
                ((lastValue - minValue) / range) *
                chartHeight

            canvas.drawCircle(
                right,
                lastY,
                dp(4).toFloat(),
                pointPaint
            )

            canvas.drawCircle(
                right,
                lastY,
                dp(8).toFloat(),
                Paint(
                    Paint.ANTI_ALIAS_FLAG
                ).apply {
                    color = Color.argb(
                        55,
                        Color.red(chartColor),
                        Color.green(chartColor),
                        Color.blue(chartColor)
                    )
                    style = Paint.Style.FILL
                }
            )
        }
    }

    // ==============================
    // SECTION 9 END
    // ==============================
    // ==============================
    // FINAL NAVIGATION HANDLER
    // ==============================

    @Suppress("DEPRECATION")
    override fun onBackPressed() {

        when (currentPage) {

            "home" -> {
                super.onBackPressed()
            }

            "details" -> {
                navigate("market")
            }

            "history" -> {
                navigate("analysis")
            }

            "market",
            "analysis",
            "settings" -> {
                navigate("home")
            }

            else -> {
                navigate("home")
            }
        }
    }

    // ==============================
    // SAFE MESSAGE HELPER
    // ==============================

    private fun showMessage(
        message: String,
        long: Boolean = false
    ) {

        Toast.makeText(
            this,
            message,
            if (long)
                Toast.LENGTH_LONG
            else
                Toast.LENGTH_SHORT
        ).show()
    }

    // ==============================
    // PROJECT COMPLETE
    // ==============================

}
