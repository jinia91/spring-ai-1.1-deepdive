package kata.ai_1_1_kata.llm

import org.springframework.ai.tool.annotation.Tool
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class TFTCrawlingToolBox {
    val apiKey = "RGAPI-606a4d17-0db3-4746-b91e-efeb498d7967"
    val restClient = RestClient.builder()
        .baseUrl("https://kr.api.riotgames.com")
        .build()

    data class LeagueListDto(
        val leagueId: String,
        val tier: String,
        val queue: String,
        val name: String,
        val entries: List<LeagueItemDto>
    )

    data class LeagueItemDto(
        val summonerId: String,
        val summonerName: String,
        val leaguePoints: Int,
        val rank: String,
        val wins: Int,
        val losses: Int,
        val veteran: Boolean,
        val inactive: Boolean,
        val freshBlood: Boolean,
        val hotStreak: Boolean
    )

    @Tool(
        name = "tft_challenger_info_crawler",
        description = "Crawl TFT challenger tier player information from riot dev api"
    )
    fun getTFTChallengerInfo(): List<LeagueListDto> {
        val uri = "/tft/league/v1/challenger?queue=RANKED_TFT&api_key=${apiKey}"
        val response = restClient.get()
            .uri(uri)
            .retrieve()
            .body(LeagueListDto::class.java)

        return response?.let { listOf(it) } ?: emptyList()
    }
}