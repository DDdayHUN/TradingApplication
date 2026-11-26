package tradingapp.core.api.dto

import java.util.*

//===========================================================//
//===========================================================//
// Response(s)

data class SecurityHoldingResponse(
    val id: UUID,
    val entryPrice: Double,
    val amount: Int
)

//===========================================================//

data class SecurityIdentifierResponse(
    val isin: String,
    val tickerSymbol: String,
    val currency: String
)