package com.wenge.ai.avatar.healing.service;

import com.wenge.ai.avatar.healing.bean.ai.ChatRequest;
import reactor.core.publisher.Flux;

/**
 * <p>
 * AI 服务
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 20:57
 **/
public interface AiService {

    /**
     * 聊天
     *
     * @param chatRequest 消息
     * @return 回复
     */
    String chat(ChatRequest chatRequest);


    /**
     * 聊天
     *
     * @param chatRequest 消息
     * @return 回复
     */
    Flux<String> stream(ChatRequest chatRequest);

    /**
     * 聊天
     *
     * @param chatRequest 消息
     * @return 回复
     */
    byte[] chatVoice(ChatRequest chatRequest);
}
