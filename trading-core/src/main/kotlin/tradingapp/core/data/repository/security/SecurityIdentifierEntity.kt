package tradingapp.core.data.repository.security

import jakarta.persistence.Embeddable
import tradingapp.core.domain.market.security.SecurityIdentifier

@Embeddable
class SecurityIdentifierEntity (
    var isin: String,
    var tickerSymbol: String,
    var currency: String,
)

fun SecurityIdentifier.toEntity(): SecurityIdentifierEntity {
    return SecurityIdentifierEntity(
        isin = isin,
        tickerSymbol = tickerSymbol,
        currency = currency
    )
}

fun SecurityIdentifierEntity.toDomain(): SecurityIdentifier {
    return SecurityIdentifier(
        isin = isin,
        tickerSymbol = tickerSymbol,
        currency = currency
    )
}