package tbradlo.csv

import tbradlo.domain.cashtransaction.CashTransactionResult
import tbradlo.domain.trade.TradeResult
import java.io.File
import java.math.BigDecimal
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class CsvWriter(private val outputPath: String = "output.csv") {

    private val usFormatter = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.of("America/New_York"))

    private val plFormatter = DateTimeFormatter
        .ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.of("Europe/Warsaw"))

    private fun BigDecimal.toCsvString(): String =
        this.toPlainString()
            .replace(".", ",")

    fun write(results: List<TradeResult>) {
        val header = (CsvTradesReader.columnsToKeep +
                listOf("Open PL Time", "Close PL Time", "FX Open", "FX Close", "Koszt", "Przychod", "Zysk"))
            .joinToString(",") { "\"$it\"" }

        val rows = results.map { r ->
            listOf(
                r.trade.currencyPrimary,
                r.trade.assetClass,
                r.trade.symbol,
                usFormatter.format(r.trade.closeDateTime),
                r.trade.quantity,
                r.trade.tradePrice,
                r.trade.costBasis.toCsvString(),
                r.trade.fifoPnlRealized.toCsvString(),
                usFormatter.format(r.trade.openDateTime),
                r.openPlTime,
                r.closePlTime,
                r.openFxRate.toCsvString(),
                r.closeFxRate.toCsvString(),
                r.plnCost.toCsvString(),
                r.plnRevenue.toCsvString(),
                r.plnProfit.toCsvString()
            ).joinToString(",") { "\"$it\"" }
        }

        File(outputPath).writeText((listOf(header) + rows).joinToString("\n"))
        println("Written ${rows.size} trades to '$outputPath'")
    }

    fun writeCash(results: List<CashTransactionResult>) {
        val header = listOf(
            "Symbol", "Description", "Type", "Date PL",
            "Amount CCY", "CCY", "FX Rate", "Amount PLN"
        ).joinToString(",") { "\"$it\"" }

        val rows = results.map { r ->
            val t = r.transaction
            listOf(
                t.symbol,
                t.description,
                t.type.ibkrValue,
                r.datePL.toString(),
                t.amount.toCsvString(),
                t.currencyPrimary,
                r.fxRate.toCsvString(),
                r.amountPln.toCsvString()
            ).joinToString(",") { "\"$it\"" }
        }

        File(outputPath).writeText((listOf(header) + rows).joinToString("\n"))
        println("Written ${rows.size} cash transactions to '$outputPath'")
    }

}