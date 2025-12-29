package com.wenge.ai.avatar.healing.service.imple;

import com.alibaba.cloud.ai.graph.NodeOutput;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.agent.hook.summarization.SummarizationHook;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.alibaba.cloud.ai.graph.streaming.OutputType;
import com.alibaba.cloud.ai.graph.streaming.StreamingOutput;
import com.wenge.ai.avatar.healing.bean.ai.ChatRequest;
import com.wenge.ai.avatar.healing.service.AiService;
import com.wenge.ai.avatar.healing.service.TranscriptionService;
import com.wenge.ai.avatar.healing.service.TtsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * AI 服务实现
 * <p>
 *
 * @author ziqian
 * @since 2025/12/28 20:58
 **/
@Slf4j
@Service
public class AIServiceImpl implements AiService {

    private final static List<String> VOICE_FILE_EXTENSIONS = List.of("pcm", "wav", "mp3", "opus", "speex", "aac", "amr");

    private final static Map<Integer, ReactAgent> AGENT_MAP = new HashMap<>();


    @Resource
    private ChatModel chatModel;

    @Resource
    private TranscriptionService transcriptionService;

    @Resource
    private TtsService ttsService;

    @Override
    public String chat(ChatRequest chatRequest) {
        // TODO 通过 AGENT ID 获取 agent
        ReactAgent agent = getReactAgent(chatRequest);
        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(String.valueOf(chatRequest.getUserId()))
                .build();
        try {
            AssistantMessage response = agent.call(chatRequest.getMessage(), runnableConfig);
            return response.getText();
        } catch (GraphRunnerException e) {
            log.error("请求大模型出错：", e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public Flux<String> stream(ChatRequest chatRequest) {
        // TODO 通过 AGENT ID 获取 agent
        ReactAgent agent = getReactAgent(chatRequest);
        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(String.valueOf(chatRequest.getUserId()))
                .build();
        try {
            Flux<NodeOutput> stream = agent.stream(chatRequest.getMessage(), runnableConfig);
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
        } catch (GraphRunnerException e) {
            log.error("请求大模型出错：", e);
            throw new RuntimeException(e);
        }
    }

    @Override
    public byte[] chatVoice(ChatRequest chatRequest) {
        // 检查 file 是否正确
        if (chatRequest.getFile() == null || chatRequest.getFile().isEmpty()) {
            throw new IllegalArgumentException("语音文件不能为空");
        }
        
        // 获取文件扩展名
        String fileName = chatRequest.getFile().getOriginalFilename();
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex == -1) {
            throw new IllegalArgumentException("语音文件格式不正确，缺少扩展名");
        }
        
        String extension = fileName.substring(lastDotIndex + 1).toLowerCase();
        if (!VOICE_FILE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("不支持的语音文件格式: " + extension + "，支持的格式有: " + String.join(", ", VOICE_FILE_EXTENSIONS));
        }

        // 使用 Spring Ai alibaba 封装的语音识别功能
        String transcribe = transcriptionService.transcribe(chatRequest.getFile());

        // TODO 通过 AGENT ID 获取 agent
        ReactAgent agent = getReactAgent(chatRequest);
        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId(String.valueOf(chatRequest.getUserId()))
                .build();
        try {
            AssistantMessage response = agent.call(transcribe, runnableConfig);

            String text = response.getText();

            // TODO 使用 Spring Ai alibaba 封装的语音合成功能
            return ttsService.tts(text);

        } catch (GraphRunnerException e) {
            log.error("请求大模型出错：", e);
            throw new RuntimeException(e);
        }
    }

    private ReactAgent getReactAgent(ChatRequest chatRequest) {
        ReactAgent agent = AGENT_MAP.get(chatRequest.getAgentId());
        if (agent == null) {
            // 创建消息压缩 Hook
            SummarizationHook summarizationHook = SummarizationHook.builder()
                    .model(chatModel)
                    .maxTokensBeforeSummary(4000)
                    .messagesToKeep(20)
                    .build();
            // 创建 AGENT
            agent = ReactAgent.builder()
                    .name(chatRequest.getAgentName())
                    .model(chatModel)
                    .systemPrompt("你叫" + chatRequest.getAgentName() + ", 你是一个非常善解人意的心理咨询师。")
                    .saver(new MemorySaver())
                    .hooks(summarizationHook)
                    .build();
            AGENT_MAP.put(chatRequest.getAgentId(), agent);
        }
        return agent;
    }
}
