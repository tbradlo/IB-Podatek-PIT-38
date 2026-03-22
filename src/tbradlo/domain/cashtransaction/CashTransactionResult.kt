package tbradlo.domain.cashtransaction

import java.math.BigDecimal
import java.time.Instant

data class CashTransactionResult(
    val transaction: CashTransaction,
    val datePL: Instant,
    val fxRate: BigDecimal,
    val amountPln: BigDecimal
)