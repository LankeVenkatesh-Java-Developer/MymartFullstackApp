package com.mymart.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mymart.ai.client.CatalogClient;
import com.mymart.ai.context.AiUserContext;
import com.mymart.ai.dto.ChatResponse;
import com.mymart.ai.llm.LlmService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock LlmService llmService;
    @Mock CatalogClient catalogClient;
    @Mock ObjectProvider<ChatClient> chatClientProvider;

    private AiService aiService;

    @AfterEach
    void tearDown() {
        AiUserContext.clear();
    }

    private AiService serviceWithoutChatClient() {
        when(chatClientProvider.getIfAvailable()).thenReturn(null);
        return new AiService(llmService, catalogClient, new ObjectMapper(), chatClientProvider);
    }

    @Test
    void chatReturnsFallbackWhenNoChatClientConfigured() {
        AiService service = serviceWithoutChatClient();
        ChatResponse response = service.chat(null, "hello");

        assertFalse(response.aiPowered());
        assertNotNull(response.conversationId());
        assertTrue(response.message().contains("not configured"));
        assertTrue(response.products().isEmpty());
    }

    @Test
    void chatGeneratesConversationIdWhenMissing() {
        AiService service = serviceWithoutChatClient();
        ChatResponse first = service.chat(null, "hi");
        ChatResponse second = service.chat(null, "hi again");

        assertNotEquals(first.conversationId(), second.conversationId());
    }

    @Test
    void chatKeepsProvidedConversationId() {
        AiService service = serviceWithoutChatClient();
        ChatResponse response = service.chat("conv-123", "hello");

        assertEquals("conv-123", response.conversationId());
    }

    @Test
    void chatReturnsUnavailableMessageOnProviderFailure() {
        ChatClient chatClient = mock(ChatClient.class);
        when(chatClientProvider.getIfAvailable()).thenReturn(chatClient);
        // ChatClient.prompt() chain is complex to mock; simulate failure by
        // making prompt() throw.
        when(chatClient.prompt()).thenThrow(new RuntimeException("provider down"));

        AiService service = new AiService(llmService, catalogClient, new ObjectMapper(), chatClientProvider);
        ChatResponse response = service.chat("conv-1", "hello");

        assertFalse(response.aiPowered());
        assertTrue(response.message().contains("unavailable"));
        assertEquals("conv-1", response.conversationId());
    }
}
