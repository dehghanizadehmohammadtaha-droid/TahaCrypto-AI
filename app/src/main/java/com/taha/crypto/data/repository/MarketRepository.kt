package com.taha.crypto.data.repository

import com.taha.crypto.data.remote.CoinPrice
import com.taha.crypto.data.remote.MarketApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MarketRepository {

    suspend fun getMarketPrices(): Result<List<CoinPrice>> {
        return withContext(Dispatchers.IO) {
            runCatching {
                MarketApi.getPrices()
            }
        }
    }
}
