package com.suda.ragassistant.infra.llm;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class LlmChatService {

    private final ChatClient chatClient;

    public LlmChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    public String answer(String systemPrompt, String userPrompt) {
        return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .call()
                .content();
    }

    public Flux<String> streamAnswer(String systemPrompt, String userPrompt) {
        return chatClient.prompt()
                .system(systemPrompt)
                .user(userPrompt)
                .stream()
                .content();
    }
}
