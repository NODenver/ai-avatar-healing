package com.wenge.ai.avatar.healing.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 语音转写服务，用于将语音转写为文本
 * <p>
 *
 * @author ziqian
 * @since 2025/12/29 20:50
 **/
public interface TranscriptionService {

    /**
     * 语音转写
     * @param file 语音文件
     * @return 转写结果
     */
    String transcribe(MultipartFile file);
}
