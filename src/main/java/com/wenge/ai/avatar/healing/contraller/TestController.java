package com.wenge.ai.avatar.healing.contraller;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.api.DashScopeAudioSpeechApi;
import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioSpeechModel;
import com.alibaba.cloud.ai.dashscope.audio.DashScopeAudioSpeechOptions;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.alibaba.cloud.ai.graph.streaming.OutputType;
import com.alibaba.cloud.ai.graph.streaming.StreamingOutput;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.audio.tts.Speech;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.ai.audio.tts.TextToSpeechResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * <p>
 * 测试控制器
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 15:52
 **/
@Slf4j
@RestController
public class TestController {

    @Value("${spring.ai.dashscope.api-key}")
    private String apiKey;

    @GetMapping("/test")
    public String test() throws GraphRunnerException {
        // 初始化 ChatModel
        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(apiKey)
                .build();

        ChatModel chatModel = DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .model("qwen-plus-2025-07-14")
                        .build())
                .build();


        // 创建 agent
        ReactAgent agent = ReactAgent.builder()
                .name("first agent")
                .model(chatModel)
                .systemPrompt("You are a helpful assistant")
                .saver(new MemorySaver())
                .build();

        // 运行 agent
        AssistantMessage response = agent.call("你是谁？");
        return response.getText();
    }


    @GetMapping("/test/stream")
    public Flux<String> testStream() throws GraphRunnerException {
        // 初始化 ChatModel
        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(apiKey)
                .build();

        ChatModel chatModel = DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .model("qwen-plus-2025-07-14")
                        .stream(true)
                        .build())
                .build();


        // 创建 agent
        ReactAgent agent = ReactAgent.builder()
                .name("first agent")
                .model(chatModel)
                .systemPrompt("You are a helpful assistant")
                .saver(new MemorySaver())
                .build();

        // 运行 agent
        Flux<NodeOutput> stream  = agent.stream("你是谁？");
        // 转换 NodeOutput 为前端可接收的字符串流，替代System.out.println输出
        return stream
                .filter(output -> output instanceof StreamingOutput) // 过滤出流式输出类型
                .cast(StreamingOutput.class) // 类型转换为 StreamingOutput
                .map(streamingOutput -> {
                    OutputType type = streamingOutput.getOutputType();
                    String responseContent = "";

                    // 处理模型推理的流式增量输出（对应原System.out.print）
                    if (type == OutputType.AGENT_MODEL_STREAMING) {
                        // 直接返回增量文本内容，前端可实时接收
                        responseContent = streamingOutput.message().getText();
                    }
                    // 处理模型推理完成（对应原System.out.println("\n模型输出完成")）
                    else if (type == OutputType.AGENT_MODEL_FINISHED) {
                        responseContent = "\n模型输出完成";
                    }
                    // 处理工具调用完成（对应原System.out.println("工具调用完成: ...")）
                    else if (type == OutputType.AGENT_TOOL_FINISHED) {
                        responseContent = "工具调用完成: " + streamingOutput.node();
                    }
                    // 处理Hook执行完成（对应原System.out.println("Hook 执行完成: ...")）
                    else if (type == OutputType.AGENT_HOOK_FINISHED) {
                        responseContent = "Hook 执行完成: " + streamingOutput.node();
                    }

                    // 返回格式化后的字符串（SSE格式，前端可直接解析）
                    return "data: " + responseContent + "\n\n";
                })
                .onErrorResume(error -> {
                    // 异常时返回错误信息，替代原System.err.println
                    String errorMsg = "data: 错误: " + error.getMessage() + "\n\n";
                    return Flux.just(errorMsg);
                });
    }

    @GetMapping("/test/copy/voice")
    public String testCopyVoice() {
        try {
            // 1. 初始化音频服务 - 使用正确的API构建方式
            DashScopeAudioSpeechApi dashScopeAudioSpeechApi = new DashScopeAudioSpeechApi(apiKey);
            DashScopeAudioSpeechModel dashScopeAudioSpeechModel = new DashScopeAudioSpeechModel(dashScopeAudioSpeechApi);

            // 2. 配置合成参数 - 使用配置文件中的模型名称
            DashScopeAudioSpeechOptions speechOptions = DashScopeAudioSpeechOptions.builder()
                    // .model(DashScopeModel.AudioModel.COSYVOICE_V1.getValue())
                    .model("cosyvoice-v3-plus")
                    .voice("cosyvoice-v3-plus-aah-3b5c8e07e07444a2b73cec5ed5868dfd")
                    .responseFormat(DashScopeAudioSpeechApi.ResponseFormat.MP3)
                    .speed(1.0)
                    .sampleRate(22050)
                    .volume(50)
                    .build();

            // 3. 合成音频 - 使用异步方式避免阻塞
            // TextToSpeechPrompt speechPrompt = new TextToSpeechPrompt("登高。 风急天高猿啸哀， 渚清沙白鸟飞回。无边落木萧萧下， 不尽长江滚滚来。万里悲秋常作客，百年多病独登台。艰难苦恨繁霜鬓， 潦倒新停浊酒杯。", speechOptions);
            TextToSpeechPrompt speechPrompt = new TextToSpeechPrompt("窗前明月光，疑是地上霜。举头望明月，低头思故乡。", speechOptions);
            TextToSpeechResponse response = dashScopeAudioSpeechModel.call(speechPrompt);
            // TextToSpeechResponse response = dashScopeAudioSpeechModel.(speechPrompt);

            // 4. 校验响应和字节数组
            if (response == null || response.getResult() == null) {
                throw new RuntimeException("语音合成响应为空，请检查API配置");
            }

            byte[] audioBytes = response.getResult().getOutput();
            if (audioBytes == null || audioBytes.length < 1000) {
                throw new RuntimeException("合成的音频字节数组无效，长度：" + (audioBytes == null ? 0 : audioBytes.length));
            }
            System.out.println("合成音频字节长度：" + audioBytes.length);
            
            // 验证音频文件头
            if (audioBytes.length >= 3) {
                System.out.println("文件头前3字节: " + String.format("%02X %02X %02X",
                    audioBytes[0], audioBytes[1], audioBytes[2]));
            }

            // 5. 定义带父目录的保存路径
            String savePath = "audio/valid_voice.mp3";
            Path audioPath = Paths.get(savePath);
            Path parentDir = audioPath.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }

            // 6. 可靠写入文件（强制刷新缓冲区）
            try (FileOutputStream fos = new FileOutputStream(audioPath.toFile())) {
                for (Speech result : response.getResults()) {
                    fos.write(result.getOutput());
                }
                fos.flush();
            }

            // 7. 校验生成的文件大小
            long fileSize = audioPath.toFile().length();
            // if (fileSize != audioBytes.length) {
            //     throw new RuntimeException("文件写入不完整，预期大小：" + audioBytes.length + "，实际大小：" + fileSize);
            // }

            return "音频保存成功！路径：" + audioPath.toAbsolutePath() + "，文件大小：" + fileSize + " 字节";

        } catch (Exception e) {
            e.printStackTrace();
            return "音频保存失败：" + e.getMessage();
        }
    }

    // @GetMapping("/test/voice/simple")
    // public String testVoiceSimple() {
    //     try {
    //         log.info("开始简单语音合成测试");
    //
    //         // 使用最基础的配置
    //         DashScopeAudioSpeechApi api = new DashScopeAudioSpeechApi(apiKey);
    //
    //         // 最简单的配置
    //         DashScopeAudioSpeechOptions options = DashScopeAudioSpeechOptions.builder()
    //                 .model("cosyvoice-v3")
    //                 .voice("longhua")
    //                 .responseFormat(DashScopeAudioSpeechApi.ResponseFormat.MP3)
    //                 .build();
    //
    //         TextToSpeechPrompt prompt = new TextToSpeechPrompt("测试", options);
    //
    //         log.info("调用语音合成API...");
    //         TextToSpeechResponse response = api.call(prompt);
    //
    //         if (response == null || response.getResult() == null) {
    //             return "响应为空";
    //         }
    //
    //         byte[] audio = response.getResult().getOutput();
    //         if (audio == null || audio.length == 0) {
    //             return "音频数据为空";
    //         }
    //
    //         log.info("音频合成成功，长度: {} 字节", audio.length);
    //
    //         // 保存文件
    //         Path path = Paths.get("audio/simple_test.mp3");
    //         Files.createDirectories(path.getParent());
    //         Files.write(path, audio);
    //
    //         return "成功！文件大小: " + audio.length + " 字节，路径: " + path.toAbsolutePath();
    //
    //     } catch (Exception e) {
    //         log.error("语音合成失败", e);
    //         return "失败: " + e.getMessage();
    //     }
    // }
    //
    // @GetMapping("/test/voice/detailed")
    // public String testVoiceDetailed() {
    //     try {
    //         // 1. 初始化音频服务
    //         DashScopeAudioSpeechApi dashScopeAudioSpeechApi = new DashScopeAudioSpeechApi(apiKey);
    //         DashScopeAudioSpeechModel dashScopeAudioSpeechModel = new DashScopeAudioSpeechModel(dashScopeAudioSpeechApi);
    //
    //         // 2. 尝试不同的配置组合
    //         String[] models = {"cosyvoice-v3", "cosyvoice-v1"};
    //         String[] voices = {"longhua", "xiaofeng", "zhiyan"};
    //
    //         for (String model : models) {
    //             for (String voice : voices) {
    //                 try {
    //                     System.out.println("尝试配置: model=" + model + ", voice=" + voice);
    //
    //                     DashScopeAudioSpeechOptions speechOptions = DashScopeAudioSpeechOptions.builder()
    //                             .model(model)
    //                             .voice(voice)
    //                             .responseFormat(DashScopeAudioSpeechApi.ResponseFormat.MP3)
    //                             .speed(1.0)
    //                             .sampleRate(22050)
    //                             .volume(50)
    //                             .build();
    //
    //                     TextToSpeechPrompt speechPrompt = new TextToSpeechPrompt("测试语音合成", speechOptions);
    //                     TextToSpeechResponse response = dashScopeAudioSpeechModel.call(speechPrompt);
    //
    //                     if (response != null && response.getResult() != null) {
    //                         byte[] audioBytes = response.getResult().getOutput();
    //                         if (audioBytes != null && audioBytes.length > 1000) {
    //                             // 保存成功的配置
    //                             String fileName = String.format("audio/voice_%s_%s.mp3", model, voice);
    //                             Path audioPath = Paths.get(fileName);
    //                             Path parentDir = audioPath.getParent();
    //                             if (parentDir != null) {
    //                                 Files.createDirectories(parentDir);
    //                             }
    //
    //                             try (FileOutputStream fos = new FileOutputStream(audioPath.toFile())) {
    //                                 fos.write(audioBytes);
    //                                 fos.flush();
    //                             }
    //
    //                             long fileSize = audioPath.toFile().length();
    //                             return "成功！配置: " + model + " + " + voice +
    //                                    "，文件: " + fileName + "，大小: " + fileSize + " 字节";
    //                         }
    //                     }
    //                 } catch (Exception e) {
    //                     System.out.println("配置失败: " + model + " + " + voice + " - " + e.getMessage());
    //                 }
    //             }
    //         }
    //
    //         return "所有配置都失败了";
    //
    //     } catch (Exception e) {
    //         e.printStackTrace();
    //         return "测试失败：" + e.getMessage();
    //     }
    // }

}
