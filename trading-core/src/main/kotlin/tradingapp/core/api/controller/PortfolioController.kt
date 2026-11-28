package tradingapp.core.api.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.PortfolioResponse
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.IControllerService
import tradingapp.core.api.service.auth.IAuthenticationService

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/portfolio")
class PortfolioController(
    private val authService: IAuthenticationService,
    private val controllerService: IControllerService,
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping
    fun getPortfolio(): ResponseEntity<PortfolioResponse> {
        val userId = authService.currentUser()

        val response = controllerService.getPortfolio(userId).toResponse()

        val sortedResponse = response.copy(
            traders =  response.traders.sortedBy {trader ->
                trader.securityIdentifier.tickerSymbol
            }
        )

        return ResponseEntity.ok(
            sortedResponse
        )
    }
}