package com.wenge.ai.avatar.healing.service.imple;

import com.alibaba.cloud.ai.dashscope.api.DashScopeAudioSpeechApi;
import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioSpeechOptions;
import com.wenge.ai.avatar.healing.service.TtsService;
import jakarta.annotation.Resource;
import org.springframework.ai.audio.tts.Speech;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * TTS 服务实现
 * <p>
 *
 * @author ziqian
 * @since 2025/12/29 22:02
 **/
@Service
public class TtsServiceImpl implements TtsService {

    @Resource
    private DashScopeAudioSpeechModel dashScopeAudioSpeechModel;

    @Override
    public byte[] tts(String text) {
        // 2. 配置合成参数 - 使用配置文件中的模型名称
        DashScopeAudioSpeechOptions speechOptions = DashScopeAudioSpeechOptions.builder()
                .model("cosyvoice-v3-plus")
                .voice("cosyvoice-v3-plus-aah-3b5c8e07e07444a2b73cec5ed5868dfd")
                .responseFormat(DashScopeAudioSpeechApi.ResponseFormat.MP3)
                .speed(1.0)
                .sampleRate(22050)
                .volume(50)
                .build();

        // 3. 合成音频 - 使用异步方式避免阻塞
        // TextToSpeechPrompt speechPrompt = new TextToSpeechPrompt("登高。 风急天高猿啸哀， 渚清沙白鸟飞回。无边落木萧萧下， 不尽长江滚滚来。万里悲秋常作客，百年多病独登台。艰难苦恨繁霜鬓， 潦倒新停浊酒杯。", speechOptions);
        TextToSpeechPrompt speechPrompt = new TextToSpeechPrompt(text, speechOptions);
        TextToSpeechResponse response = dashScopeAudioSpeechModel.call(speechPrompt);
        List<Speech> results = response.getResults();
        int arrSize = 0;
        for (Speech result : results) {
            arrSize += result.getOutput().length;
        }
        byte[] arr = new byte[arrSize];
        int offset = 0;
        for (Speech result : results) {
            System.arraycopy(result.getOutput(), 0, arr, offset, result.getOutput().length);
            offset += result.getOutput().length;
        }
        return arr;
    }
}
