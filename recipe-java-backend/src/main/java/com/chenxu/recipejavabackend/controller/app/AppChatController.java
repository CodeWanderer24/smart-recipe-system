package com.chenxu.recipejavabackend.controller.app;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.chenxu.recipejavabackend.common.Result;
import com.chenxu.recipejavabackend.dto.ai.ChatRequestDTO;
import com.chenxu.recipejavabackend.dto.ai.ChatResponseDTO;
import com.chenxu.recipejavabackend.feign.PythonAiClient;
import com.chenxu.recipejavabackend.service.IAppFamilyService;
import com.chenxu.recipejavabackend.vo.AppFamilyVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@RestController
@RequestMapping({"/api/app/chat", "/app/chat"})
@RequiredArgsConstructor
@Tag(name = "App-AI问答", description = "C端AI智能问答相关接口")
public class AppChatController {

    private final PythonAiClient pythonAiClient;
    private final IAppFamilyService appFamilyService;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @Value("${python.ai.service.url:http://localhost:8000}")
    private String pythonServiceUrl;

    @PostMapping("/ask")
    @SaCheckLogin
    @Operation(summary = "AI智能问答", description = "向AI提问营养健康相关问题，支持家庭上下文")
    public Result<ChatResponseDTO> ask(
            @RequestBody
            @Parameter(description = "问题内容")
            ChatRequestDTO request
    ) {
        Long userId = StpUtil.getLoginIdAsLong();
        Long familyId = getFamilyId(userId);
        
        log.info("收到AI问答请求, userId={}, familyId={}, question={}", userId, familyId, request.getQuestion());
        
        ChatRequestDTO chatRequest = ChatRequestDTO.builder()
                .question(request.getQuestion())
                .familyId(familyId)
                .history(request.getHistory())
                .build();
        
        try {
            var result = pythonAiClient.chatAsk(chatRequest);
            log.info("Python AI 返回结果: code={}, msg={}, data={}", result.getCode(), result.getMsg(), result.getData());
            
            if (result.isSuccess() && result.getData() != null) {
                return Result.success(result.getData());
            }
            
            return Result.error(result.getMsg() != null ? result.getMsg() : "AI服务返回异常");
        } catch (Exception e) {
            log.error("调用Python AI服务失败", e);
            return Result.error("AI服务暂时不可用，请稍后重试: " + e.getMessage());
        }
    }

    @GetMapping("/stream")
    @SaCheckLogin
    @Operation(summary = "AI流式问答", description = "SSE流式返回AI回答，实现打字机效果")
    public SseEmitter streamAsk(
            @RequestParam
            @Parameter(description = "问题内容")
            String question
    ) {
        Long userId = StpUtil.getLoginIdAsLong();
        Long familyId = getFamilyId(userId);
        
        SseEmitter emitter = new SseEmitter(60000L);
        
        executorService.execute(() -> {
            try {
                String url = pythonServiceUrl + "/api/chat/stream";
                String jsonBody = objectMapper.writeValueAsString(new java.util.HashMap<String, Object>() {{
                    put("question", question);
                    put("family_id", familyId);
                }});
                
                HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("Accept", "text/event-stream");
                connection.setDoOutput(true);
                connection.getOutputStream().write(jsonBody.getBytes(StandardCharsets.UTF_8));
                
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data: ")) {
                            String data = line.substring(6);
                            if ("[DONE]".equals(data)) {
                                emitter.complete();
                                break;
                            }
                            emitter.send(SseEmitter.event().data(data));
                        }
                    }
                }
            } catch (Exception e) {
                log.error("流式问答失败", e);
                emitter.completeWithError(e);
            }
        });
        
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> log.error("SSE连接错误", e));
        
        return emitter;
    }

    private Long getFamilyId(Long userId) {
        try {
            AppFamilyVO family = appFamilyService.getMyFamily();
            return family != null ? family.getFamilyId() : null;
        } catch (Exception e) {
            log.warn("获取用户家庭信息失败: {}", e.getMessage());
            return null;
        }
    }
}
