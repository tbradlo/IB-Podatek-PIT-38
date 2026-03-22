import tbradlo.csv.CsvCashTransactionReader
import tbradlo.csv.CsvWriter
import tbradlo.domain.ReportCalculator
import tbradlo.domain.cashtransaction.CashTransaction
import tbradlo.domain.cashtransaction.CashTransactionCalculator
import tbradlo.domain.fx.FxCache
import tbradlo.domain.fx.FxCalculator
import java.io.File

fun main(args: Array<String>) {
    if (args.size != 1) {
        println("""
            Usage: main <inputFile>
            
            Example:
              main trades.csv
        """.trimIndent())
        return
    }
    val inputPath = args[0]
    if (!File(inputPath).exists()) {
        System.err.println("Error: input file '$inputPath' not found")
        return
    }

    val cashTransactions = CsvCashTransactionReader.readEvents(inputPath)
    val fxCache = buildFxCache(cashTransactions)

    val cashTransactionResults = FxCalculator(fxCache).calculateCash(cashTransactions)
    val reportCalculator = ReportCalculator()

    val cashSummaries = CashTransactionCalculator().calculateDividends(cashTransactionResults)
    reportCalculator.printDividendSummaries(cashSummaries)

    val interestSummaries = CashTransactionCalculator().calculateInterest(cashTransactionResults)
    reportCalculator.printInterestSummaries(interestSummaries)

    val otherSummaries = CashTransactionCalculator().calculateOther(cashTransactionResults)
    reportCalculator.printOtherSummaries(otherSummaries)

    CsvWriter("results/out_cash.csv").writeCash(cashTransactionResults)

}

private fun buildFxCache(cashEvents: List<CashTransaction>): FxCache {
    val currencies: Set<String> = cashEvents.map { it.currencyPrimary }.toSet()
    val fxCache = FxCache()
    fxCache.load(currencies)
    return fxCache
}