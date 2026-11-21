package api.controller

import api.dto.TraderResponse
import api.dto.toResponse
import api.service.IControllerService
import api.service.auth.IAuthenticationService
import data.repository.trader.sql.toDomain
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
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