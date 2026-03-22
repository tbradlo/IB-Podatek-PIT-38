package tbradlo.domain.cashtransaction

import java.math.BigDecimal

data class OtherSummary(
    val type: CashTransactionType,
    val ccy: String,
    val amount: BigDecimal,
    val amountPln: BigDecimal
)