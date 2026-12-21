package tradingapp.core.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.IbkrAccountSummaryResponse
import tradingapp.core.api.dto.IbkrOrderResponse
import tradingapp.core.api.dto.IbkrUserRequest
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.auth.IAuthenticationService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersGatewayService
import tradingapp.core.application.service.infrastructure.ibkr.broker.InteractiveBrokersUser
import tradingapp.core.data.infrastructure.ibkr.sql.user.InteractiveBrokersUserEntity
import tradingapp.core.data.infrastructure.ibkr.sql.user.InteractiveBrokersUserRepository
import tradingapp.core.data.infrastructure.ibkr.sql.user.toEntity
import tradingapp.core.data.repository.user.IUserRepository
import java.util.*

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/ibkr")
class IbkrController(
    private val authService: IAuthenticationService,
    private val brokerService: InteractiveBrokersGatewayService,
    private val ibkrUserRepository: InteractiveBrokersUserRepository,
    private val userRepository: IUserRepository,
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping("/order")
    fun getOutStandingOrders(): ResponseEntity<List<IbkrOrderResponse>> {
        val response = brokerService.getAllIbkrOrderForUser(authService.currentUser())
            .map { order -> order.toResponse() }
            .sortedByDescending { order -> order.timestamp }

        return ResponseEntity.ok(response)
    }

    //===========================================================//

    @GetMapping("/status")
    fun isConnected(): ResponseEntity<Boolean> {
        return if (brokerService.isActive()) {
            ResponseEntity.ok(true)
        }else {
            ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(false)
        }
    }

    //===========================================================//

    @GetMapping("/analytics")
    fun getStatistics(): ResponseEntity<IbkrAccountSummaryResponse> {
        val userId = authService.currentUser()

        val response = brokerService.getAccountSummary(userId).toResponse()

        return ResponseEntity.ok(response)
    }

    //===========================================================//

    @GetMapping("/order/{orderId}")
    fun getOrder(@PathVariable orderId: UUID): ResponseEntity<IbkrOrderResponse> {
        val order = brokerService.getAllIbkrOrderForUser(authService.currentUser())
            .find {order -> order.tradingOrder.id == orderId}
            ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(order.toResponse())
    }

    //===========================================================//
    //===========================================================//
    // POST

    //Note TEMP
    @PostMapping("/user/create")
    fun createIbkrUser(@RequestBody request: IbkrUserRequest): ResponseEntity<Boolean> {
        val userId = authService.currentUser()

        if (ibkrUserRepository.getById(userId).isSuccess) {
            return ResponseEntity.ok(false)
        }

        val user = userRepository.getById(userId).getOrThrow()
        val ibkrUser = InteractiveBrokersUserEntity(
            user = user,
            accountId = request.accountId,
        )

        ibkrUserRepository.save(ibkrUser)
        return ResponseEntity.ok(true)
    }
}