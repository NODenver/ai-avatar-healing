package com.wenge.ai.avatar.healing.config;

import com.alibaba.dashscope.audio.ttsv2.enrollment.VoiceEnrollmentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p>
 * VoiceEnrollmentService 配置
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 17:49
 **/
@Configuration
public class VoiceEnrollmentServiceConfig {

    @Value("${spring.ai.dashscope.api-key}")
    private String apiKey;

    @Bean
    public VoiceEnrollmentService voiceEnrollmentService() {
        return new VoiceEnrollmentService(apiKey);
    }
}
