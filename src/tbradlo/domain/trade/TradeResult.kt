package tbradlo.domain.trade

import java.math.BigDecimal

data class TradeResult(
    val trade: Trade,
    val openPlTime: String,
    val closePlTime: String,
    val openFxRate: BigDecimal,
    val closeFxRate: BigDecimal,
    val plnCost: BigDecimal,
    val plnRevenue: BigDecimal,
    val plnProfit: BigDecimal
)