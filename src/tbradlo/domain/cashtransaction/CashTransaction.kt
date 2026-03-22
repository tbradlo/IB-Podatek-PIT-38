package tbradlo.domain.cashtransaction

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

data class CashTransaction(
    val currencyPrimary: String,
    val symbol: String,
    val description: String,
    val issuerCountryCode: String,
    val dateTime: Instant,
    val settleDate: LocalDate,
    val amount: BigDecimal,
    val type: CashTransactionType,
    val actionId: String
)
