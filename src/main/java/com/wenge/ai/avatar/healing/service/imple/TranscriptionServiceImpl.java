package com.wenge.ai.avatar.healing.service.imple;

import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioTranscriptionModel;
import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioTranscriptionOptions;
import com.alibaba.cloud.ai.dashscope.spec.DashScopeModel;
import com.wenge.ai.avatar.healing.service.TranscriptionService;
import jakarta.annotation.Resource;
import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.AudioTranscriptionResponse;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * <p>
 * 语音转写服务实现
 * <p>
 *
 * @author ziqian
 * @since 2025/12/29 20:50
 **/
@Service
public class TranscriptionServiceImpl implements TranscriptionService {

    @Resource
    private DashScopeAudioTranscriptionModel dashScopeAudioTranscriptionModel;

    @Override
    public String transcribe(MultipartFile file) {
        try {
            // 检查文件是否存在，尝试使用另一个音频文件
            java.io.File audioFile = new java.io.File("D:\\workspace\\java\\ai-avatar-healing\\audio\\valid_voice-1.mp3");
            if (!audioFile.exists()) {
                // 如果第二个文件不存在，使用原来的
                audioFile = new java.io.File("D:\\workspace\\java\\ai-avatar-healing\\audio\\valid_voice.mp3");
            }
            if (!audioFile.exists()) {
                throw new RuntimeException("音频文件不存在: " + audioFile.getAbsolutePath());
            }
            System.out.println("使用音频文件: " + audioFile.getName() + "，大小: " + audioFile.length() + " bytes");
            
            var transcriptionOptions = DashScopeAudioTranscriptionOptions.builder()
                    .model(DashScopeModel.AudioModel.PARAFORMER_V1.getValue())
                    .languageHints(List.of("zh"))
                    .punctuationPredictionEnabled(false)
                    .build();
            
            FileSystemResource resource = new FileSystemResource(audioFile);
            System.out.println("创建 FileSystemResource: " + resource.getFilename());
            
            AudioTranscriptionPrompt transcriptionRequest = new AudioTranscriptionPrompt(new UrlResource("https://moheuipnirufzquk.public.blob.vercel-storage.com/valid_voice.mp3"), transcriptionOptions);
            System.out.println("开始调用 DashScope API...");
            
            AudioTranscriptionResponse response = dashScopeAudioTranscriptionModel.call(transcriptionRequest);
            System.out.println("API 调用成功");
            
            return response.getResult().getOutput();
        } catch (Exception e) {
            System.err.println("语音转写失败: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("语音转写失败", e);
        }
    }
}
