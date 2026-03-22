package tbradlo.domain.cashtransaction

import tbradlo.domain.cashtransaction.CashTransactionType.*
import java.math.BigDecimal
import java.math.BigDecimal.ZERO
import java.math.RoundingMode.HALF_UP

class CashTransactionCalculator {

    fun calculateDividends(results: List<CashTransactionResult>): List<DividendSummary> {
        val bySymbol = results
            .filter { it.transaction.symbol.isNotBlank() }
            .groupBy { it.transaction.symbol }
            .toSortedMap()

        return bySymbol.map { (symbol, group) ->
            val dividendRows = group.filter {
                it.transaction.type == DIVIDENDS || it.transaction.type == PAYMENT_IN_LIEU_OF_DIVIDENDS
            }

            assertUniqueCurrency(symbol, dividendRows.map { it.transaction })

            val grossDividend    = dividendRows.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) }
            val grossDividendPln = dividendRows.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.setScale(2, HALF_UP)

            val withholdingRows  = group.filter {
                it.transaction.type == WITHHOLDING_TAX &&
                        it.transaction.description.contains("DIVIDEND", ignoreCase = true)
            }
            val withheldTax      = withholdingRows.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) }.abs()
            val withheldTaxPln   = withholdingRows.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.abs().setScale(2, HALF_UP)

            val adrRows          = group.filter { it.transaction.type == OTHER_FEES }
            val adrFees          = adrRows.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) }.abs()
            val adrFeesPln       = adrRows.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.abs().setScale(2, HALF_UP)

            val withheldRatePercent = if (grossDividendPln > ZERO) {
                withheldTaxPln.divide(grossDividendPln, 4, HALF_UP)
                    .multiply(BigDecimal("100"))
                    .setScale(2, HALF_UP)
            } else ZERO

            val plTaxDuePln       = grossDividendPln.multiply(BigDecimal("0.19")).setScale(2, HALF_UP)
            // NSA wyrok II FSK 1302/22
            val plAdditionalTaxPln = plTaxDuePln.subtract(withheldTaxPln).max(ZERO).setScale(2, HALF_UP)

            val ccy         = dividendRows.firstOrNull()?.transaction?.currencyPrimary ?: ""
            //val countryCode = CountryResolver.resolve(symbol, ccy)

            DividendSummary(
                symbol              = symbol,
                ccy                 = ccy,
                issuerCountryCode   = dividendRows.firstOrNull()?.transaction?.issuerCountryCode ?: "",
                grossDividend       = grossDividend,
                grossDividendPln    = grossDividendPln,
                withheldTax         = withheldTax,
                withheldTaxPln      = withheldTaxPln,
                withheldRatePercent = withheldRatePercent,
                plTaxDuePln         = plTaxDuePln,
                plAdditionalTaxPln  = plAdditionalTaxPln,
                adrFees             = adrFees,
                adrFeesPln          = adrFeesPln
            )
        }
    }

    fun calculateInterest(results: List<CashTransactionResult>): List<InterestSummary> {
        val receivedRows = results.filter { it.transaction.type == BROKER_INTEREST_RECEIVED }

        val grouped = receivedRows.groupBy { r ->
            val type = when {
                isSyepInterest(r.transaction.description)   -> "SYEP"
                isCreditInterest(r.transaction.description) -> "CREDIT"
                else                                         -> "OTHER"
            }
            type to r.transaction.currencyPrimary
        }

        return grouped.entries
            .sortedWith(compareBy({ it.key.first }, { it.key.second }))
            .map { (key, group) ->
                val (type, ccy) = key

                val interest    = group.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) }
                val interestPln = group.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.setScale(2, HALF_UP)

                val withholdingRows = results.filter {
                    it.transaction.type == WITHHOLDING_TAX &&
                            it.transaction.currencyPrimary == ccy &&
                            it.transaction.description.contains("CREDIT INT", ignoreCase = true)
                }

                val withheldTax = if (type == "CREDIT") {
                    withholdingRows.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) }.abs()
                } else ZERO

                val withheldTaxPln = if (type == "CREDIT") {
                    withholdingRows.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.abs().setScale(2, HALF_UP)
                } else ZERO

                val plTaxDuePln = interestPln.multiply(BigDecimal("0.19")).setScale(2, HALF_UP)

                InterestSummary(
                    type         = type,
                    ccy          = ccy,
                    interest     = interest,
                    interestPln  = interestPln,
                    withheldTax  = withheldTax,
                    withheldTaxPln = withheldTaxPln,
                    plTaxDuePln  = plTaxDuePln
                )
            }
    }

    fun calculateOther(results: List<CashTransactionResult>): List<OtherSummary> {
        val otherTypes = setOf(
            BROKER_INTEREST_PAID,
            DEPOSITS_WITHDRAWALS,
            OTHER_FEES
        )

        return results
            .filter { it.transaction.type in otherTypes }
            .groupBy { it.transaction.type to it.transaction.currencyPrimary }
            .entries
            .sortedWith(compareBy({ it.key.first.ibkrValue }, { it.key.second }))
            .map { (key, group) ->
                val (type, ccy) = key
                OtherSummary(
                    type      = type,
                    ccy       = ccy,
                    amount    = group.fold(ZERO) { acc, r -> acc.add(r.transaction.amount) },
                    amountPln = group.fold(ZERO) { acc, r -> acc.add(r.amountPln) }.setScale(2, HALF_UP)
                )
            }
    }

    private fun assertUniqueCurrency(symbol: String, transactions: List<CashTransaction>) {
        val currencies = transactions.map { it.currencyPrimary }.toSet()
        if (currencies.size > 1) error("Symbol '$symbol' has mixed currencies: $currencies")
    }

    private fun isSyepInterest(description: String) =
        description.contains("SYEP", ignoreCase = true)

    private fun isCreditInterest(description: String) =
        description.contains("CREDIT INT", ignoreCase = true)
}