package tbradlo.csv

import tbradlo.domain.trade.Trade
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object CsvTradesReader {

    val columnsToKeep = listOf("CurrencyPrimary", "AssetClass", "Symbol", "DateTime", "Quantity", "TradePrice", "CostBasis", "FifoPnlRealized", "OpenDateTime")

    val NY_ZONE = ZoneId.of("America/New_York")
    private val FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun parseUSDateTime(raw: String): Instant =
        LocalDateTime
            .parse(raw.replace(";", "T"), FORMATTER)
            .atZone(NY_ZONE)
            .toInstant()

    fun readTrades(inputPath: String): List<Trade> {
        val lines = File(inputPath).readLines()
        if (lines.isEmpty()) return emptyList()

        val headers = parseCsvLine(lines[0])
        val indices = columnsToKeep.map { col ->
            val idx = headers.indexOfFirst { it.trim('"') == col }
            if (idx == -1) error("Column '$col' not found in CSV header")
            idx
        }

        return lines.drop(1).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val fields = parseCsvLine(line)
            fun get(i: Int) = fields.getOrElse(indices[i]) { "" }.trim('"')

            Trade(
                currencyPrimary = get(0),
                assetClass = get(1),
                symbol = get(2),
                closeDateTime = parseUSDateTime(get(3)),
                quantity = get(4),
                tradePrice = get(5),
                costBasis = get(6).replace(",", ".").toBigDecimal(),
                fifoPnlRealized = get(7).replace(",", ".").toBigDecimal(),
                openDateTime = parseUSDateTime(get(8))
            )
        }
    }
}
