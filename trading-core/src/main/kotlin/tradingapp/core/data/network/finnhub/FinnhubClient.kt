package tradingapp.core.data.network.finnhub

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.future.await
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Component
import tradingapp.core.data.network.httpGetRequestBuilder
import tradingapp.core.domain.market.security.SecurityIdentifier
import java.io.IOException
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets

//===========================================================//
/**
 * Client class for communicating with the Finnhub API.
 * 
 * This class is responsible for HTTP communication with Finnhub.
 * It sends requests, receives JSON response, converts the response
 * DTO into Quote domain model
 */
//===========================================================//
@Component
class FinnhubClient (
    private val m_Config: FinnhubConfig,
    private val m_HttpClient: HttpClient = HttpClient.newHttpClient(),
)
{
    companion object {
        private val s_GSON: Gson = GsonBuilder()
            .setPrettyPrinting()
            .create()
        private val s_HEADER_NAME = "X-Finnhub-Token"
        private const val s_HTTP_MIN = 200
        private const val s_HTTP_MAX = 299
    }

    /*===================================================*/
    /*===================================================*/
    // Public Method(s)

    /**
     * Gets the latest quote for a given stock symbol.
     *
     * @param identifier The security identifier containing the isin number
     * @return [Result] containing finnhub quote dto.
     */

    fun getQuote(identifier: SecurityIdentifier): Result<FinnhubQuoteResponseDto> = runBlocking {
        val ticker = identifier.tickerSymbol
        val encodedTicker = URLEncoder.encode(ticker, StandardCharsets.UTF_8)

        val tickerResult =
            getJsonAsync<FinnhubQuoteResponseDto>("/quote?symbol=$encodedTicker")

        if (tickerResult.isSuccess) {
            return@runBlocking tickerResult
        }

        val symbol = getSymbolAsync(identifier.isin).getOrElse {
            return@runBlocking Result.failure(it)
        }

        val encodedSymbol =
            URLEncoder.encode(symbol, StandardCharsets.UTF_8)

        return@runBlocking getJsonAsync("/quote?symbol=$encodedSymbol")
    }

    /*===================================================*/
    /*===================================================*/
    // Private Method(s)

    /**
     * Gets Ticker Symbol for a given isin number.
     *
     * @param isin International Securities Identification Number
     * @returns result ticker symbol
     */
    private suspend fun getSymbolAsync(isin: String): Result<String> {
        val encodedIsin = URLEncoder.encode(isin, StandardCharsets.UTF_8)

        val dto = getJsonAsync<FinnhubSymbolResponseDto>("/search/?q=$encodedIsin").getOrElse{
            error -> return Result.failure(error)
        }

        val symbol = dto.result.firstOrNull()?.symbol

        if(symbol.isNullOrBlank()){
            return Result.failure(
                IllegalStateException("Finnhub did not return a ticker symbol")
            )
        }

        return Result.success(symbol)
    }

    /**
     * Sends Get request to the given Finnhub endpoint and parses JSON response
     *
     * @param endpoint finnhub endpoint, including query parameter
     * @return [Result] containing the dto
     */
    private suspend inline fun <reified T> getJsonAsync(endpoint: String): Result<T> {
        val url = m_Config.baseUrl + endpoint

        val request = httpGetRequestBuilder(
            url,
            s_HEADER_NAME,
            m_Config.timeout,
            m_Config.apiKey
        )

        return try {
            val response: HttpResponse<String> = m_HttpClient.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString()
            ).await()

            if (response.statusCode() !in s_HTTP_MIN..s_HTTP_MAX) {
                return Result.failure(
                    IOException("Finnhub request failed. Status code: ${response.statusCode()}, URL: $url")
                )
            }

            val body = response.body()

            if (body.isNullOrBlank()) {
                return Result.failure(
                    IOException("Finnhub returned an empty response. URL: $url")
                )
            }

            val dto = s_GSON.fromJson(body, T::class.java)

            if (dto == null) {
                Result.failure(IOException("Failed to parse Finnhub response. URL: $url"))
            } else {
                Result.success(dto)
            }

        } catch (exception: IOException) {
            Result.failure(exception)
        } catch (exception: JsonSyntaxException) {
            Result.failure(IOException("Finnhub returned invalid JSON. URL: $url", exception))
        } catch (exception: IllegalArgumentException) {
            Result.failure(IOException("Invalid Finnhub request URL: $url", exception))
        }
    }
}
