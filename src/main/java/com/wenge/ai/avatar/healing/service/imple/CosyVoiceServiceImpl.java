package com.wenge.ai.avatar.healing.service.imple;

import com.alibaba.dashscope.audio.ttsv2.enrollment.Voice;
import com.alibaba.dashscope.audio.ttsv2.enrollment.VoiceEnrollmentParam;
import com.alibaba.dashscope.audio.ttsv2.enrollment.VoiceEnrollmentService;
import com.alibaba.dashscope.exception.InputRequiredException;
import com.alibaba.dashscope.exception.NoApiKeyException;
import com.google.gson.Gson;
import com.wenge.ai.avatar.healing.service.CosyVoiceService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * <p>
 * 声音复刻 serviceImp
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 17:12
 **/
@Slf4j
@Service
public class CosyVoiceServiceImpl implements CosyVoiceService {

    @Resource
    private VoiceEnrollmentService voiceEnrollmentService;

    @Override
    public void createVoice(String url) {
        String targetModel = "cosyvoice-v3-plus";
        String prefix = "aah";
        String cloneModelName = "voice-enrollment";
        Voice myVoice = null;
        try {
            myVoice = voiceEnrollmentService.createVoice(
                    targetModel,
                    prefix,
                    url,
                    VoiceEnrollmentParam.builder()
                            .model(cloneModelName)
                            .languageHints(Collections.singletonList("en")).build());
        } catch (NoApiKeyException e) {
            log.error("请提供API KEY");
            throw new RuntimeException(e);
        } catch (InputRequiredException e) {
            log.error("参数错误, 查询音色列表失败: ", e);
            throw new RuntimeException(e);
        }

        log.info("Voice creation submitted. Request ID: {}", voiceEnrollmentService.getLastRequestId());
        log.info("Generated Voice ID: {}", myVoice.getVoiceId());
    }

    @Override
    public String listVoice() {
        String prefix = "aah";
        Voice[] voices = null;
        try {
            voices = voiceEnrollmentService.listVoice(prefix, 0, 10);
        } catch (NoApiKeyException e) {
            log.error("请提供API KEY");
            throw new RuntimeException(e);
        } catch (InputRequiredException e) {
            log.error("参数错误, 查询音色列表失败: ", e);
            throw new RuntimeException(e);
        }
        log.info("List successful. Request ID: {}", voiceEnrollmentService.getLastRequestId());
        log.info("Voices Details: {}", new Gson().toJson(voices));
        return new Gson().toJson(voices);
    }
}
