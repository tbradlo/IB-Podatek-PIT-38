package tbradlo.domain.cashtransaction

enum class CashTransactionType(val ibkrValue: String) {
    WITHHOLDING_TAX("Withholding Tax"),
    DIVIDENDS("Dividends"),
    PAYMENT_IN_LIEU_OF_DIVIDENDS("Payment In Lieu Of Dividends"),
    BROKER_INTEREST_PAID("Broker Interest Paid"),
    BROKER_INTEREST_RECEIVED("Broker Interest Received"),
    DEPOSITS_WITHDRAWALS("Deposits/Withdrawals"),
    OTHER_FEES("Other Fees"),
    UNKNOWN("Unknown");

    companion object {
        fun fromIbkr(value: String): CashTransactionType =
            entries.firstOrNull { it.ibkrValue == value } ?: UNKNOWN
    }
}