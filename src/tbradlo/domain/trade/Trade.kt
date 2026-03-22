package tbradlo.domain.trade

import java.math.BigDecimal
import java.time.Instant

data class Trade(
    val currencyPrimary: String,
    val assetClass: String,
    val symbol: String,
    val closeDateTime: Instant,
    val quantity: String,
    val tradePrice: String,
    val costBasis: BigDecimal,
    val fifoPnlRealized: BigDecimal,
    val openDateTime: Instant
)
