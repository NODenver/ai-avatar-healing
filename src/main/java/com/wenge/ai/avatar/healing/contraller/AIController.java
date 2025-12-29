package com.wenge.ai.avatar.healing.contraller;

import com.wenge.ai.avatar.healing.bean.ai.ChatRequest;
import com.wenge.ai.avatar.healing.service.AiService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * <p>
 * AI 控制器
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 20:56
 **/
@RestController
@RequestMapping("/ai")
public class AIController {

    @Resource
    private AiService aiService;


    @PostMapping("/chat")
    public String chat(@RequestBody ChatRequest chatRequest) {
        return aiService.chat(chatRequest);
    }

    @PostMapping("/stream")
    public Flux<String> stream(@RequestBody ChatRequest chatRequest) {
        return aiService.stream(chatRequest);
    }

    @PostMapping("/chatVoice")
    public byte[] chatVoice(ChatRequest chatRequest) {
        return aiService.chatVoice(chatRequest);
    }
}
