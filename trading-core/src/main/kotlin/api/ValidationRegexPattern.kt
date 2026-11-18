package api

object ValidationRegexPattern {
    /**
     * Default validation pattern allowing alphanumeric characters,
     * underscores, dots, and hyphens (1 or max 30 times).
     */
    const val DEFAULT: String = """^[a-zA-Z0-9_.\-]{1,30}$""""
}