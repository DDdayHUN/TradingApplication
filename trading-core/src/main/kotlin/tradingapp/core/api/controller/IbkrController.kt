package tradingapp.core.api.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import tradingapp.core.api.dto.ConnectIbkrRequest
import tradingapp.core.api.service.auth.IAuthenticationService
import tradingapp.core.application.service.infrastructure.broker.ibkr.client.InteractiveBrokersSessionManager

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/ibkr")
class IbkrController(
    private val authService: IAuthenticationService,
    private val ibkrSessionManager: InteractiveBrokersSessionManager
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping("/status")
    fun isConnected(): ResponseEntity<Boolean>{
        val userId = authService.currentUser()

        return ResponseEntity.ok(
            ibkrSessionManager.isActive(userId)
        )
    }

    //===========================================================//
    //===========================================================//
    // POST

    @PostMapping("/connect")
    fun ibkrConnect(
        @Valid
        @RequestBody
        request: ConnectIbkrRequest
    ): ResponseEntity<Boolean> {
        val userId = authService.currentUser()

        ibkrSessionManager.startClientSession(
            userId = userId,
            port = request.port
        )

        val response = ibkrSessionManager.isActive(userId)

        return if(response){
            ResponseEntity.ok(true)
        } else {
            ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(false)
        }
    }

    //===========================================================//

    @PostMapping("/disconnect")
    fun ibkrDisconnect(): ResponseEntity<Boolean>{
        val userId = authService.currentUser()

        ibkrSessionManager.disconnect(userId)

        val response = ibkrSessionManager.isActive(userId)
        return ResponseEntity.ok(response)
    }
}