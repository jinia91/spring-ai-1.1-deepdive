package kata.ai_1_1_kata

import java.util.Map
import org.springframework.ai.chat.client.ChatClientRequest
import org.springframework.ai.chat.client.ChatClientResponse
import org.springframework.ai.chat.client.advisor.api.AdvisorChain
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor
import org.springframework.ai.chat.prompt.PromptTemplate

// https://arxiv.org/pdf/2309.06275
class ReReadingAdvisor @JvmOverloads constructor(private val re2AdviseTemplate: String? = DEFAULT_RE2_ADVISE_TEMPLATE) :
    BaseAdvisor {
    private var order = 0

    override fun before(chatClientRequest: ChatClientRequest, advisorChain: AdvisorChain): ChatClientRequest {
        val augmentedUserText = PromptTemplate.builder()
            .template(this.re2AdviseTemplate)
            .variables(Map.of<String?, Any?>("re2_input_query", chatClientRequest.prompt().getUserMessage().getText()))
            .build()
            .render()

        return chatClientRequest.mutate()
            .prompt(chatClientRequest.prompt().augmentUserMessage(augmentedUserText))
            .build()
    }

    override fun after(chatClientResponse: ChatClientResponse, advisorChain: AdvisorChain): ChatClientResponse {
        return chatClientResponse
    }

    override fun getOrder(): Int {
        return this.order
    }

    fun withOrder(order: Int): ReReadingAdvisor {
        this.order = order
        return this
    }

    companion object {
        private val DEFAULT_RE2_ADVISE_TEMPLATE = """
			{re2_input_query}
			Read the question again: {re2_input_query}
			
			""".trimIndent()
    }
}