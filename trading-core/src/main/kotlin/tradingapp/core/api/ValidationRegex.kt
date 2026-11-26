package tradingapp.core.api

object ValidationRegex {
    /**
     * Default validation pattern allowing alphanumeric characters,
     * underscores, dots, and hyphens (1 or max 30 times).
     */
    val DEFAULT = Regex("^[a-zA-Z0-9_.-]{1,30}$")
}