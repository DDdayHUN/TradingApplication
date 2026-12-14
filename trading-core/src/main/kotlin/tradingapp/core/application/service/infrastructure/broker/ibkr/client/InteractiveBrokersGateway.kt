package tradingapp.core.application.service.infrastructure.broker.ibkr.client

class InteractiveBrokersGateway {
    //===========================================================//
    //===========================================================//
    // Public Field(s)

    val host: String
    val port: Int

    //===========================================================//
    //===========================================================//
    // Constructor(s)

    constructor(host: String, port: Int) {
        this.host = host
        this.port = port
    }
}