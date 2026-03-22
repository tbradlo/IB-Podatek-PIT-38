package tbradlo.domain.fx

import tbradlo.csv.parseCsvLine
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

class FxCache {

    private val warsawZone = ZoneId.of("Europe/Warsaw")

    // currency -> sorted map of date -> rate (always per 1 unit of currency)
    private val cache: MutableMap<String, TreeMap<LocalDate, BigDecimal>> = mutableMapOf()

    fun load(currencies: Set<String>) {
        val nbpDir = File("NBP")
        if (!nbpDir.exists()) error("Directory 'NBP' not found")

        nbpDir.listFiles { f -> f.name.matches(Regex("NBP_\\d{4}\\.csv")) }
            ?.sorted()
            ?.forEach { file -> loadFile(file, currencies) }
            ?: error("No NBP_*.csv files found in 'NBP' directory")

        println("FxCache loaded. Currencies: ${cache.keys}, total date entries per currency:")
        cache.forEach { (cur, map) -> println("  $cur: ${map.size} entries") }
    }

    private fun loadFile(file: File, currencies: Set<String>) {
        val lines = file.readLines(/*charset("windows-1250")*/).filter { it.isNotBlank() }
        if (lines.size < 3) return

        val headers = parseCsvLine(lines[0])

        // Parse header cell like "1USD", "100JPY" -> Pair(colIndex, multiplier)
        val currencyColumnIndex: Map<String, Pair<Int, BigDecimal>> = headers.mapIndexedNotNull { idx, cell ->
            val match = Regex("^(\\d+)([A-Z]+)$").find(cell.trim()) ?: return@mapIndexedNotNull null
            val multiplier = BigDecimal(match.groupValues[1])
            val code = match.groupValues[2]
            code to Pair(idx, multiplier)
        }.toMap()

        val relevantIndices: Map<String, Pair<Int, BigDecimal>> = currencies.mapNotNull { cur ->
            val entry = currencyColumnIndex[cur]
            if (entry == null) {
                System.err.println("Warning [${file.name}]: currency '$cur' not found in header")
                null
            } else cur to entry
        }.toMap()

        if (relevantIndices.isEmpty()) return

        // Lines 0 = header, 1 = description row (skip), 2+ = data
        lines.drop(2).forEach { line ->
            val cells = parseCsvLine(line)
            val dateStr = cells.getOrNull(0)?.trim() ?: return@forEach
            val date = runCatching { LocalDate.parse(dateStr, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull() ?: return@forEach

            relevantIndices.forEach { (currency, indexAndMultiplier) ->
                val (colIdx, multiplier) = indexAndMultiplier
                val rawValue = cells.getOrNull(colIdx)?.trim()?.trim('"') ?: return@forEach
                val rawRate = BigDecimal(rawValue.replace(",", "."))
                // Normalize to rate per 1 unit: e.g. 100JPY = 3.3469 → 1JPY = 0.033469
                val rate = rawRate.divide(multiplier, 10, RoundingMode.HALF_UP)
                cache.getOrPut(currency) { TreeMap() }[date] = rate
            }
        }
    }

    private fun getPreviousBusinessDay(date: LocalDate): LocalDate {
        var day = date.minusDays(1)
        while (day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY) {
            day = day.minusDays(1)
        }
        return day
    }

    fun getExchangeRate(currency: String, instant: Instant): BigDecimal? {
        if (currency == "PLN")
            return BigDecimal.ONE

        val transactionDate = instant.atZone(warsawZone).toLocalDate()
        val rateDate = getPreviousBusinessDay(transactionDate)
        val rateMap = cache[currency] ?: return null
        val key = rateMap.floorKey(rateDate) ?: return null
        return rateMap[key]
    }
}