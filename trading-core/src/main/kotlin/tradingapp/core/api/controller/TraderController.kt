package tradingapp.core.api.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.TraderResponse
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.IControllerService
import tradingapp.core.api.service.auth.IAuthenticationService
import java.util.*

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/portfolio/trader")
class TraderController(
    private val authService: IAuthenticationService,
    private val controllerService: IControllerService
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping
    fun getAllTraders(): ResponseEntity<List<TraderResponse>> {
        val userId = authService.currentUser()
        val tradersResponse = controllerService.getAllTraders(userId)
            .map { it.toResponse() }
            .sortedBy { it.securityIdentifier.tickerSymbol }

        return ResponseEntity.ok(
            tradersResponse
        )
    }

    //===========================================================//

    @GetMapping("/{traderId}")
    fun getTraderById(@PathVariable traderId: UUID): ResponseEntity<TraderResponse> {
        val userId = authService.currentUser()
        val traderResponse = controllerService.getTrader(userId, traderId).toResponse()


        return ResponseEntity.ok(
            traderResponse
        )
    }
}