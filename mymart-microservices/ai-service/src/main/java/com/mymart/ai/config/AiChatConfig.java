package com.mymart.ai.config;

import com.mymart.ai.tools.ShoppingTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI chat client backed by the configured OpenAI-compatible provider
 * (Groq free tier by default). Conversation memory is kept in-memory per
 * conversationId - no database schema is introduced.
 */
@Configuration
public class AiChatConfig {

    @Bean
    public ChatClient aiChatClient(ObjectProvider<ChatModel> chatModelProvider, ShoppingTools shoppingTools) {
        ChatModel chatModel = chatModelProvider.getIfAvailable();
        if (chatModel == null) {
            return null;
        }
        ChatMemory chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();

        return ChatClient.builder(chatModel)
                .defaultTools(shoppingTools)
                .defaultAdvisors(org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
                        .builder(chatMemory).build())
                .build();
    }
}