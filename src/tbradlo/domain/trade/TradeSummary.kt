package tbradlo.domain.trade

import java.math.BigDecimal

data class TradeSummary(
    val totalCost: BigDecimal,
    val totalRevenue: BigDecimal,
    val totalProfit: BigDecimal,
    val tradeCount: Int
)