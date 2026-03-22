package tbradlo.domain.fx

import tbradlo.domain.cashtransaction.CashTransaction
import tbradlo.domain.cashtransaction.CashTransactionResult
import tbradlo.domain.trade.Trade
import tbradlo.domain.trade.TradeResult
import java.math.RoundingMode
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class FxCalculator(private val fxCache: FxCache) {

    private val plFormatter = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.of("Europe/Warsaw"))

    fun calculate(trades: List<Trade>): List<TradeResult> =
        trades.map { calculate(it) }

    private fun calculate(trade: Trade): TradeResult {
        val openFxRate  = fxCache.getExchangeRate(trade.currencyPrimary, trade.openDateTime)
            ?: error("No FX rate for ${trade.currencyPrimary} at ${trade.openDateTime}")
        val closeFxRate = fxCache.getExchangeRate(trade.currencyPrimary, trade.closeDateTime)
            ?: error("No FX rate for ${trade.currencyPrimary} at ${trade.closeDateTime}")

        val plnCost    = trade.costBasis.multiply(openFxRate)
        val plnRevenue = trade.costBasis.add(trade.fifoPnlRealized).multiply(closeFxRate)
        val plnProfit  = plnRevenue.subtract(plnCost)

        return TradeResult(
            trade = trade,
            openPlTime = plFormatter.format(trade.openDateTime),
            closePlTime = plFormatter.format(trade.closeDateTime),
            openFxRate = openFxRate,
            closeFxRate = closeFxRate,
            plnCost = plnCost,
            plnRevenue = plnRevenue,
            plnProfit = plnProfit
        )
    }

    fun calculateCash(transactions: List<CashTransaction>): List<CashTransactionResult> =
        transactions
            .map { calculate(it) }
            .sortedWith(compareBy({ it.transaction.symbol }, { it.datePL }))

    private val warsawZone = ZoneId.of("Europe/Warsaw")


    private fun calculate(transaction: CashTransaction): CashTransactionResult {
        val datePL = transaction.dateTime.atZone(warsawZone).toInstant()
        val fxRate = fxCache.getExchangeRate(transaction.currencyPrimary, datePL)
            ?: error("No FX rate for ${transaction.currencyPrimary} at $datePL (${transaction.symbol} ${transaction.type})")

        val amountPln = transaction.amount.multiply(fxRate).setScale(2, RoundingMode.HALF_UP)

        return CashTransactionResult(
            transaction = transaction,
            datePL      = datePL,
            fxRate      = fxRate,
            amountPln   = amountPln
        )
    }
}