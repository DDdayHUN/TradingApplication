package api.dto

import jakarta.validation.constraints.*

//===========================================================//
//===========================================================//
// Request(s)

data class ConnectIbkrRequest(
    @field:Min(value = 4001, message = "Port must be 4001 (Live) or 4002 (Paper)")
    @field:Max(value = 4002, message = "Port must be 4001 (Live) or 4002 (Paper)")
    val port: Int
)