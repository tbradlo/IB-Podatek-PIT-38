package tbradlo.domain.cashtransaction

import tbradlo.domain.CountryResolver
import java.math.BigDecimal

data class DividendSummary(
    val symbol: String,
    val ccy: String,
    val issuerCountryCode: String,
    val grossDividend: BigDecimal,
    val grossDividendPln: BigDecimal,
    val withheldTax: BigDecimal,
    val withheldTaxPln: BigDecimal,
    val withheldRatePercent: BigDecimal,
    val plTaxDuePln: BigDecimal,
    val plAdditionalTaxPln: BigDecimal,
    val adrFees: BigDecimal,
    val adrFeesPln: BigDecimal
) {
    val countryCode: String
        get() = CountryResolver.resolve(symbol, issuerCountryCode)
}