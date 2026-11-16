package api.dto

object Regex {
    /**
     * Default validation pattern allowing alphanumeric characters,
     * underscores, dots, and hyphens (zero or more times).
     */
    const val DEFAULT: String = "^[a-zA-Z0-9_.-]*$"

    /**
     * ISIN identifier format.
     */
    const val ISIN: String = "^[A-Z]{2}[A-Z0-9]{9}[0-9]$"

    /**
     * Strict 3-letter uppercase currency code format, specified by ISO 4217.
     */
    const val CURRENCY: String = "^[A-Z]{3}$"
}
