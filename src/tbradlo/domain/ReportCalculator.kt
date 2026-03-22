package tbradlo.domain

import tbradlo.domain.cashtransaction.DividendSummary
import tbradlo.domain.cashtransaction.InterestSummary
import tbradlo.domain.cashtransaction.OtherSummary
import tbradlo.domain.trade.TradeResult
import tbradlo.domain.trade.TradeSummary
import java.math.BigDecimal
import java.math.RoundingMode

class ReportCalculator {

    fun calculate(results: List<TradeResult>): TradeSummary {
        var totalCost    = BigDecimal.ZERO
        var totalRevenue = BigDecimal.ZERO

        results.forEach { r ->
            totalCost    = totalCost.add(r.plnCost)
            totalRevenue = totalRevenue.add(r.plnRevenue)
        }

        printProfitBySymbol(results)

        val scale2 = { v: BigDecimal -> v.setScale(2, RoundingMode.HALF_UP) }

        return TradeSummary(
            totalCost = scale2(totalCost),
            totalRevenue = scale2(totalRevenue),
            totalProfit = scale2(totalRevenue.subtract(totalCost)),
            tradeCount = results.size
        )
    }

    fun printProfitBySymbol(results: List<TradeResult>) {
        println("\n=== Zysk/Strata według instrumentu ===")
        println("  %-10s %15s %15s %15s".format("Symbol", "Koszt", "Przychód", "Zysk"))
        println("  " + "-".repeat(58))

        data class SymbolAgg(val symbol: String, val cost: BigDecimal, val revenue: BigDecimal, val profit: BigDecimal)

        results
            .groupBy { it.trade.symbol }
            .map { (symbol, trades) ->
                SymbolAgg(
                    symbol  = symbol,
                    cost    = trades.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.plnCost) },
                    revenue = trades.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.plnRevenue) },
                    profit  = trades.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.plnProfit) }
                )
            }
            .sortedByDescending { it.profit }
            .forEach { println("  %-10s %15.2f %15.2f %15.2f".format(it.symbol, it.cost, it.revenue, it.profit)) }

        println("======================================")
    }

    fun printDividendSummaries(summaries: List<DividendSummary>) {
        println("\n=== Dywidendy per instrument ===")
        var totalGrossDividend  = BigDecimal.ZERO
        var totalPlTaxDuePln   = BigDecimal.ZERO
        var totalTaxPaidPln   = BigDecimal.ZERO
        var totalAdrFeesPln    = BigDecimal.ZERO

        val byCountry = summaries.groupBy { it.countryCode }.toSortedMap()

        byCountry.forEach { (country, group) ->
            val ccy = group.first().ccy

            println("\n  --- $country ---")
            println("  %-10s %12s %12s %12s %12s %9s %12s %12s %12s".format(
                "Symbol",
                "Brutto $ccy",
                "Brutto PLN",
                "Pobrany $ccy",
                "Pobrany PLN",
                "Rate%",
                "Należny PLN",
                "ADR $ccy",
                "ADR PLN"
            ))
            println("  " + "-".repeat(106))

            group.forEach { s ->
                println("  %-10s %12s %12s %12s %12s %8s%% %12s %12s %12s".format(
                    s.symbol,
                    s.grossDividend,
                    s.grossDividendPln,
                    s.withheldTax,
                    s.withheldTaxPln,
                    s.withheldRatePercent,
                    s.plTaxDuePln,
                    s.adrFees,
                    s.adrFeesPln
                ))
            }

            val groupGrossDividendPln   = group.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.grossDividendPln) }
            val groupTaxPaidPln     = group.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.withheldTaxPln) }
            val groupAdrFeesPln = group.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.adrFeesPln) }
            val groupPlTaxDuePln  = groupGrossDividendPln.multiply(BigDecimal("0.19")).setScale(2, RoundingMode.HALF_UP)

            totalGrossDividend = totalGrossDividend.add(groupGrossDividendPln)
            totalTaxPaidPln = totalTaxPaidPln.add(groupTaxPaidPln)
            totalPlTaxDuePln  = totalPlTaxDuePln.add(groupPlTaxDuePln)
            totalAdrFeesPln   = totalAdrFeesPln.add(groupAdrFeesPln)

            println("  Suma $country   Podstawa: $groupGrossDividendPln PLN               Pobrany: $groupTaxPaidPln PLN     Należny: $groupPlTaxDuePln PLN")
        }

        val totalDoZaplaty = totalPlTaxDuePln.subtract(totalTaxPaidPln).max(BigDecimal.ZERO).setScale(2,
            RoundingMode.HALF_UP
        )

        println("\n  " + "=".repeat(130))
        println("  SUMA      Podstawa: $totalGrossDividend PLN           Pobrany: $totalTaxPaidPln PLN     Należny: $totalPlTaxDuePln PLN    Do zapłaty: $totalDoZaplaty PLN   ADR Fees: $totalAdrFeesPln PLN")
        println("================================")
    }

    fun printInterestSummaries(summaries: List<InterestSummary>) {
        println("\n=== Odsetki ===")

        summaries.groupBy { it.type }.forEach { (type, group) ->
            println("\n  --- $type ---")
            println("  %-5s %15s %15s %12s %12s %12s".format(
                "CCY", "Kwota CCY", "Kwota PLN", "Pobrany CCY", "Pobrany PLN", "Należny PLN"
            ))
            println("  " + "-".repeat(80))

            group.forEach { s ->
                println("  %-5s %15s %15s %12s %12s %12s".format(
                    s.ccy,
                    s.interest,
                    s.interestPln,
                    s.withheldTax,
                    s.withheldTaxPln,
                    s.plTaxDuePln
                ))
            }
        }

        val totalPln        = summaries.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.interestPln) }
        val totalTaxPaidPln = summaries.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.withheldTaxPln) }
        val totalTaxDuePln  = summaries.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.plTaxDuePln) }
        val taxToPay        = totalTaxDuePln.subtract(totalTaxPaidPln).max(BigDecimal.ZERO)

        println("\n  " + "=".repeat(80))
        println("  Podstawa:   $totalPln PLN")
        println("  Należny:    $totalTaxDuePln PLN")
        println("  Zapłacony:  $totalTaxPaidPln PLN")
        println("  Do zapłaty: $taxToPay PLN")
        println("===============")
    }

    fun printOtherSummaries(summaries: List<OtherSummary>) {
        println("\n=== Pozostałe transakcje ===")

        summaries.groupBy { it.type }.forEach { (type, group) ->
            println("\n  --- ${type.ibkrValue} ---")
            println("  %-5s %15s %15s".format("CCY", "Kwota CCY", "Kwota PLN"))
            println("  " + "-".repeat(40))

            group.forEach { s ->
                println("  %-5s %15s %15s".format(s.ccy, s.amount, s.amountPln))
            }

            val totalPln = group.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.amountPln) }
            println("  " + "-".repeat(40))
            println("  Suma: $totalPln PLN")
        }
        println("============================")
    }
}