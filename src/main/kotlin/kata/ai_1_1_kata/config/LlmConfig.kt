package kata.ai_1_1_kata.config

import kata.ai_1_1_kata.ReReadingAdvisor
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.chat.memory.ChatMemoryRepository
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepositoryDialect
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import javax.sql.DataSource
import kata.ai_1_1_kata.DefaultToolBox
import org.springframework.ai.ollama.api.OllamaApi


@Configuration
class OllamaConfig {
    @Bean
    fun ollamaApi(): OllamaApi {
        return OllamaApi.builder()
            .baseUrl("http://localhost:11434")
            .build()
    }
}

@Configuration
class JdbcChatConfig(
    private val jdbcTemplate: JdbcTemplate,
    private val dataSource: DataSource,
) {

    @Bean
    fun chatMemoryRepository(): ChatMemoryRepository {
        val dialect = JdbcChatMemoryRepositoryDialect.from(dataSource)
        return JdbcChatMemoryRepository.builder()
            .jdbcTemplate(jdbcTemplate)
            .dialect(dialect)
            .build()
    }

    @Bean
    fun chatMemory(chatMemoryRepository: ChatMemoryRepository): ChatMemory {
        return MessageWindowChatMemory.builder()
            .chatMemoryRepository(chatMemoryRepository)
            .maxMessages(20)
            .build()
    }
}


@Configuration
class LlmChatClientConfig(
    private val chatBuilder: ChatClient.Builder,
    private val chatMemory: ChatMemory,
    private val toolBox: DefaultToolBox
) {
    @Bean
    fun chatClient(): ChatClient {
        return chatBuilder
            .defaultAdvisors(
                MessageChatMemoryAdvisor.builder(chatMemory).build(),
                SimpleLoggerAdvisor(),
                ReReadingAdvisor()
            )
            .defaultTools(toolBox)
            .build()
    }
}