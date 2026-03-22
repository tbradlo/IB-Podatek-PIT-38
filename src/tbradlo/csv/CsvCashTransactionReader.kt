package tbradlo.csv

import tbradlo.domain.cashtransaction.CashTransaction
import tbradlo.domain.cashtransaction.CashTransactionType
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object CsvCashTransactionReader {

    private val columnsToKeep = listOf(
        "CurrencyPrimary",
        "Symbol",
        "Description",
        "IssuerCountryCode",
        "Date/Time",
        "SettleDate",
        "Amount",
        "Type",
        "ActionID"
    )

    private val NY_ZONE = ZoneId.of("America/New_York")
    private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun readEvents(inputPath: String): List<CashTransaction> {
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

            CashTransaction(
                currencyPrimary    = get(0),
                symbol             = get(1),
                description        = get(2),
                issuerCountryCode  = get(3),
                dateTime           = parseDateTime(get(4)),
                settleDate         = LocalDate.parse(get(5), DATE_FORMATTER),
                amount             = get(6).replace(",", ".").toBigDecimal(),
                type               = CashTransactionType.fromIbkr(get(7)),
                actionId           =  get(8)
            )
        }
    }

    private fun parseDateTime(raw: String): Instant {
        val normalized = raw.replace(";", "T")
        return if (normalized.length == 8) {
            LocalDate.parse(normalized, DATE_FORMATTER)
                .atStartOfDay(NY_ZONE)
                .toInstant()
        } else {
            LocalDateTime.parse(normalized, DATE_TIME_FORMATTER)
                .atZone(NY_ZONE)
                .toInstant()
        }
    }

}