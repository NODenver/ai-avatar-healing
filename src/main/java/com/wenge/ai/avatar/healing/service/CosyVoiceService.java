package com.wenge.ai.avatar.healing.service;

/**
 * <p>
 * 声音复刻 service
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 17:11
 **/
public interface CosyVoiceService {

    /**
     * 创建音色
     *
     * @param url 音频URL
     */
    void createVoice(String url);

    /**
     * 查询音色列表
     *
     * @return 音色列表
     */
    String listVoice();
}
