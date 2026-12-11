package com.taha.crypto.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.taha.crypto.data.remote.CoinPrice
import com.taha.crypto.data.repository.MarketRepository
import com.taha.crypto.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun MarketScreen() {
    val repository = remember { MarketRepository() }
    val scope = rememberCoroutineScope()

    var coins by remember { mutableStateOf<List<CoinPrice>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refresh() {
        scope.launch {
            loading = true
            error = null

            val result = repository.getMarketPrices()

            result.onSuccess {
                coins = it
            }.onFailure {
                error = it.message ?: "خطا در دریافت اطلاعات"
            }

            loading = false
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "بازار ارزهای دیجیتال",
            color = TextWhite,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Button(
            onClick = { refresh() },
            enabled = !loading
        ) {
            Text(if (loading) "در حال دریافت..." else "به‌روزرسانی قیمت‌ها")
        }

        if (loading && coins.isEmpty()) {
            CircularProgressIndicator(color = NeonBlue)
        }

        error?.let {
            Text("خطا: $it", color = Color.Red)
        }

        if (coins.isEmpty() && !loading && error == null) {
            Text("هنوز اطلاعاتی دریافت نشده است.", color = TextMuted)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 450.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(coins) { coin ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = SurfaceDark
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                coin.symbol,
                                color = TextWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "قیمت: ${coin.price}",
                                color = NeonBlue
                            )
                        }

                        Text(
                            "${"%.2f".format(coin.change24h)}%",
                            color = if (coin.change24h >= 0)
                                Color(0xFF35D07F)
                            else
                                Color(0xFFFF5C70)
                        )
                    }
                }
            }
        }
    }
}
