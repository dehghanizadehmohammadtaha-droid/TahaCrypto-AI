package com.taha.crypto

import android.os.Bundle
import com.taha.crypto.ui.MarketScreen
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.crypto.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TahaCryptoTheme {
                TahaCryptoApp()
            }
        }
    }
}

@Composable
fun TahaCryptoApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                val tabs = listOf("خانه", "بازار", "تحلیل", "تنظیمات")
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {},
                        label = { Text(title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = NeonBlue,
                            unselectedTextColor = TextMuted,
                            indicatorColor = Color(0xFF203449)
                        )
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    "TAHA CRYPTO",
                    color = TextWhite,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "INTELLIGENT MARKET TERMINAL",
                    color = NeonBlue,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp
                )
            }

            item {
                when (selectedTab) {
                    0 -> HomeScreen()
                    1 -> MarketScreen()
                    2 -> PlaceholderScreen("مرکز تحلیل بازار")
                    3 -> PlaceholderScreen("تنظیمات برنامه")
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text("وضعیت سیستم", color = TextMuted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "TAHA AI ENGINE",
                    color = TextWhite,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "در انتظار اتصال به سرور محلی",
                    color = NeonBlue,
                    fontSize = 12.sp
                )
            }
        }

        Text(
            "داشبورد بازار",
            color = TextWhite,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        MarketCard("BITCOIN", "BTC")
        MarketCard("ETHEREUM", "ETH")
        MarketCard("BINANCE COIN", "BNB")

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF17152B)
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    "AI MARKET SCANNER",
                    color = NeonPurple,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "اسکن وضعیت بازار پس از اتصال موتور داده فعال می‌شود.",
                    color = TextWhite,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun MarketCard(name: String, symbol: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(18.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(name, color = TextWhite, fontWeight = FontWeight.Bold)
                Text(symbol, color = TextMuted, fontSize = 12.sp)
            }
            Text("در انتظار داده", color = NeonBlue, fontSize = 12.sp)
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(35.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(title, color = TextWhite, fontSize = 18.sp)
        }
    }
}
