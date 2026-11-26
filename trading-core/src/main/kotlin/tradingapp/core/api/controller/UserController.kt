package tradingapp.core.api.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tradingapp.core.api.dto.UserResponse
import tradingapp.core.api.dto.toResponse
import tradingapp.core.api.service.IControllerService
import tradingapp.core.api.service.auth.IAuthenticationService

//===========================================================//
//===========================================================//

@RestController
@RequestMapping("/api/user")
class UserController(
    private val auth: IAuthenticationService,
    private val controllerService: IControllerService
) {
    //===========================================================//
    //===========================================================//
    // GET

    @GetMapping
    fun getCurrentUser(): ResponseEntity<UserResponse> {
        val userId = auth.currentUser()

        return ResponseEntity.ok(
            controllerService.getUser(userId).toResponse()
        )
    }

    //===========================================================//
    //===========================================================//
    // POST

    @PostMapping
    fun create(): ResponseEntity<UserResponse> {
        val userId = auth.createUser()

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(controllerService.getUser(userId).toResponse())
    }
}