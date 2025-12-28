package com.wenge.ai.avatar.healing.bean.ai;

import lombok.Data;

/**
 * <p>
 * 聊天请求
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 21:06
 **/
@Data
public class ChatRequest {

    private Integer agentId;

    private String agentName;

    private Long userId;

    private String message;
}
