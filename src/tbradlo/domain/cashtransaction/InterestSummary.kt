package tbradlo.domain.cashtransaction

import java.math.BigDecimal

data class InterestSummary(
    val type: String,
    val ccy: String,
    val interest: BigDecimal,
    val interestPln: BigDecimal,
    val withheldTax: BigDecimal,
    val withheldTaxPln: BigDecimal,
    val plTaxDuePln: BigDecimal
)