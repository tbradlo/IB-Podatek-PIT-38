import tbradlo.csv.CsvTradesReader
import tbradlo.csv.CsvWriter
import tbradlo.domain.ReportCalculator
import tbradlo.domain.fx.FxCache
import tbradlo.domain.fx.FxCalculator
import tbradlo.domain.trade.Trade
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

    val trades = CsvTradesReader.readTrades(inputPath)

    val fxCache = buildFxCache(trades)

    val tradeResults  = FxCalculator(fxCache).calculate(trades)

    val summary = ReportCalculator().calculate(tradeResults)
    println("Trades : ${summary.tradeCount}")
    println("Cost   : ${summary.totalCost}")
    println("Revenue: ${summary.totalRevenue}")
    println("Profit : ${summary.totalProfit}")

    CsvWriter("results/out_trades.csv").write(tradeResults)
}

private fun buildFxCache(trades: List<Trade>): FxCache {
    val currencies: Set<String> = trades.map { it.currencyPrimary }.toSet()
    val fxCache = FxCache()
    fxCache.load(currencies)
    return fxCache
}