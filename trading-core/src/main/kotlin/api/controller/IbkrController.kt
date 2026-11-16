package api.controller

import api.dto.ConnectIbkrRequest
import api.service.auth.IAuthenticationService
import data.infrastructure.broker.ibkr.InteractiveBrokerSessionManager
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/ibkr")
class IbkrController(
    private val authService: IAuthenticationService,
    private val ibkrSessionManager: InteractiveBrokerSessionManager
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping("/status")
    suspend fun isConnected(): ResponseEntity<Boolean>{
        val userId = authService.currentUser()

        return ResponseEntity.ok(
            ibkrSessionManager.isActive(userId)
        )
    }

    //===========================================================//
    //===========================================================//
    // POST

    @PostMapping("/connect")
    suspend fun ibkrConnect(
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

        return ResponseEntity.ok(response)
    }

    //===========================================================//

    @PostMapping("/disconnect")
    suspend fun ibkrDisconnect(): ResponseEntity<Boolean>{
        val userId = authService.currentUser()

        ibkrSessionManager.disconnect(userId)

        val response = ibkrSessionManager.isActive(userId)
        return ResponseEntity.ok(response)
    }
}