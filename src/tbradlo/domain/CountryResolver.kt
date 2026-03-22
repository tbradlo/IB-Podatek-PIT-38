package tbradlo.domain

object CountryResolver {

    private val symbolOverrides: Map<String, String> = mapOf(
        "VNA.DRTS" to "DE"
    )

    fun resolve(symbol: String, issuerCountryCode: String): String =
        symbolOverrides[symbol] ?: issuerCountryCode
}