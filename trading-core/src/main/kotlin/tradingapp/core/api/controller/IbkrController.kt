package tradingapp.core.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.IbkrAccountSummaryResponse
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.auth.IAuthenticationService
import tradingapp.core.api.service.broker.IApiBrokerService
import tradingapp.core.application.service.infrastructure.IBrokerService

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/ibkr")
class IbkrController(
    private val authService: IAuthenticationService,
    private val ibkrService: IApiBrokerService
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping("/status")
    fun isConnected(): ResponseEntity<Boolean> {
        return if (ibkrService.isActive()) {
            ResponseEntity.ok(true)
        }else {
            ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(false)
        }
    }

    //===========================================================//

    @GetMapping("/analytics")
    fun getStatistics(): ResponseEntity<IbkrAccountSummaryResponse> {
        val userId = authService.currentUser()

        val response = ibkrService.getAccountSummary(userId).toResponse()

        return ResponseEntity.ok(response)
    }
}