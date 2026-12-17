package tradingapp.core.api.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.OrderResponse
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.auth.IAuthenticationService
import tradingapp.core.api.service.broker.IApiBrokerService
import tradingapp.core.application.service.infrastructure.IBrokerService
import java.util.UUID

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/order")
class OrderController(
    private val authService: IAuthenticationService,
    private val brokerService: IApiBrokerService
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping
    fun getOutStandingOrders(): ResponseEntity<List<OrderResponse>> {
        val response = brokerService.getOrders(authService.currentUser())
            .map { order -> order.toResponse() }
            .sortedByDescending { order -> order.timestamp }

        return ResponseEntity.ok(response)
    }

    @GetMapping("/{orderId}")
    fun getOrder(@PathVariable orderId: UUID): ResponseEntity<OrderResponse> {
        val order = brokerService.getOrders(authService.currentUser())
            .find {order -> order.tradingOrder.id == orderId}
            ?: return ResponseEntity.notFound().build()

        return ResponseEntity.ok(order.toResponse())
    }
}