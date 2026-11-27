package tradingapp.core.data.network.ibkr.backtest

import com.google.gson.GsonBuilder
import org.springframework.stereotype.Component
import tradingapp.core.application.logging.logger
import tradingapp.core.application.service.infrastructure.broker.ibkr.IbkrHistoricalBar
import java.nio.file.Files
import java.nio.file.Path

@Component
class BacktestFileWriter{

    private val logger = logger<BacktestFileWriter>()
    private val gson = GsonBuilder().setPrettyPrinting().create()
    fun save (ticker: String, bars: List<IbkrHistoricalBar>){
            val path = Path.of("trading-core/src/tradingapp.core.main/resources/backtest/ibkr/us",
                "${ticker.lowercase()}.json")

        logger.info("Writing backtest file to: {}", path.toAbsolutePath())

        Files.createDirectories(path.parent)
        Files.writeString(path, gson.toJson(bars))

        logger.info(
            "Backtest file saved: {} bars={}",
            path.toAbsolutePath(),
            bars.size
        )
    }
}