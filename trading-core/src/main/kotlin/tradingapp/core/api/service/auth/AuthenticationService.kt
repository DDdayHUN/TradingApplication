package tradingapp.core.api.service.auth

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tradingapp.core.api.ValidationRegex
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.user.User
import tradingapp.core.data.repository.user.IUserRepository
import tradingapp.core.data.repository.user.sql.toEntity
import tradingapp.core.domain.Portfolio
import tradingapp.core.exception.AuthenticationException
import java.util.*

@Service
class AuthenticationService(
    private val userRepository: IUserRepository
) : IAuthenticationService {
    // TODO [v1.0] : Recheck this class so that we don't allow any non sanitised userInput to be used.
    //===========================================================//
    //===========================================================//
    // Private Field(s)

    private val m_Logger = logger<AuthenticationService>()

    //===========================================================//
    //===========================================================//
    // Public Method(s)

    override fun currentUser(): UUID {
        val auth = SecurityContextHolder.getContext().authentication
            ?: throw AuthenticationException("No authentication present")

        return try {
            UUID.fromString(auth.name)
        } catch (_: IllegalArgumentException) {
            throw AuthenticationException("Invalid UUID in authentication.")
        }
    }

    //===========================================================//

    @Transactional
    override fun createUser(): UUID {
        val auth = SecurityContextHolder.getContext().authentication
            ?: run {
                m_Logger.warn("User creation attempted without authentication.") // Maybe remove later as to not clutter logs with bot accesses.
                throw AuthenticationException("No authentication present.")
            }

        val uuid: UUID = // TODO : Especially check this code block.
            try { UUID.fromString(auth.name) }
            catch (_: IllegalArgumentException) {
                m_Logger.warn("User creation attempted with invalid UUID in authentication.") // Maybe remove later as to not clutter logs with bot accesses.
                throw AuthenticationException("Invalid UUID in authentication.")
            }

        val jwtAuth = auth as? JwtAuthenticationToken
            ?: run {
                m_Logger.warn("User creation attempted with invalid JWT token in authentication.") // Maybe remove later as to not clutter logs with bot accesses.
                throw AuthenticationException("Invalid JWT token in authentication.")
            }

        val userName = jwtAuth.token.getClaimAsString("preferred_username")
            ?: run {
                m_Logger.warn("User creation attempted with missing username from token.") // Maybe remove later as to not clutter logs with bot accesses.
                throw AuthenticationException("Username is missing from token.")
            }

        if(!userName.matches(ValidationRegex.DEFAULT)) {
            m_Logger.warn("User creation attempted with invalid username from token, according to regex rules.") // Maybe remove later as to not clutter logs with bot accesses.
            throw AuthenticationException("Username is invalid according to regex rules.")
        }

        val query = userRepository.getById(uuid)

        if(query.isSuccess) {
            m_Logger.warn("Attempted to register a duplicate user with ID:{$uuid}")
            throw IllegalArgumentException("Attempted to register a duplicate user with ID:{$uuid}")
        }
        else {
            val newUser = User(
                id = uuid,
                userName = userName,
                portfolio = Portfolio()
            )

            return userRepository.save(newUser.toEntity())
                .onSuccess { user ->
                    m_Logger.info("User created successfully with ID:{${user.id}}")
                }
                .onFailure { throwable ->
                  m_Logger.error("Failed to create user with ID:{$uuid}", throwable)
                }
                .getOrThrow()
                .id
        }
    }
}