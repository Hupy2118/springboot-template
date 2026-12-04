package com.cmbchina.versioneffort.adapter.web;

import com.cmbchina.versioneffort.application.VersionEffort;
import com.cmbchina.versioneffort.application.VersionEffortWriter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/** 以独立 AG-UI 动作写入版本耗时。 */
@RestController
public class VersionEffortController {
    private static final Logger LOG = LoggerFactory.getLogger(VersionEffortController.class);
    private static final String EVENT_NAME = "studio-version-effort";
    private static final String STATE_KEY = "studioVersionEffort";
    private static final MediaType UTF8_EVENT_STREAM = new MediaType("text", "event-stream", StandardCharsets.UTF_8);

    private final VersionEffortWriter writer;
    private final ObjectMapper json;
    private final byte[] serviceKey;

    /** 从部署配置接收独立服务凭据。 */
    public VersionEffortController(VersionEffortWriter writer, ObjectMapper json,
                                   @Value("${studio-version-effort.service-key:}") String serviceKey) {
        this.writer = writer;
        this.json = json;
        this.serviceKey = serviceKey.trim().getBytes(StandardCharsets.UTF_8);
    }

    /** 鉴权后执行记录动作，并在同一个 AG-UI Run 中返回入库结果。 */
    @PostMapping(value = "/v1/studio-version-efforts/run",
            consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> record(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false)
                                            String authorization, @RequestBody JsonNode request) throws IOException {
        if (serviceKey.length == 0) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
        if (!authorized(authorization)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").build();
        }
        String threadId = request.path("threadId").textValue();
        String runId = request.path("runId").textValue();
        if (!validRunId(threadId) || !validRunId(runId)) {
            return ResponseEntity.badRequest().build();
        }

        SseEmitter emitter = new SseEmitter();
        String messageId = UUID.randomUUID().toString();
        send(emitter, event("RUN_STARTED").put("threadId", threadId).put("runId", runId));
        send(emitter, event("TEXT_MESSAGE_START").put("messageId", messageId).put("role", "assistant"));

        ObjectNode result = json.createObjectNode().put("action", "record").put("runId", runId)
                .put("threadId", threadId);
        String message = write(request.path("forwardedProps").path(STATE_KEY), result);
        send(emitter, event("TEXT_MESSAGE_CONTENT").put("messageId", messageId).put("delta", message));
        send(emitter, event("TEXT_MESSAGE_END").put("messageId", messageId));
        ObjectNode custom = event("CUSTOM").put("name", EVENT_NAME);
        custom.set("value", result);
        send(emitter, custom);
        ObjectNode snapshot = event("STATE_SNAPSHOT");
        snapshot.putObject("snapshot").set(STATE_KEY, result);
        send(emitter, snapshot);
        send(emitter, event("RUN_FINISHED").put("threadId", threadId).put("runId", runId));
        emitter.complete();
        return ResponseEntity.ok().contentType(UTF8_EVENT_STREAM)
                .header(HttpHeaders.CACHE_CONTROL, "no-cache").header("X-Accel-Buffering", "no").body(emitter);
    }

    /** 将可预期业务失败映射为稳定结果，不回显数据库异常。 */
    private String write(JsonNode input, ObjectNode result) {
        try {
            VersionEffortWriter.Outcome outcome = writer.record(VersionEffort.parse(input));
            if (outcome == VersionEffortWriter.Outcome.CONFLICT) {
                return failure(result, "conflict", "该版本已有不同的耗时记录，已保留原记录。");
            }
            boolean created = outcome == VersionEffortWriter.Outcome.CREATED;
            result.put("status", "completed").put("outcome", created ? "created" : "already_recorded");
            return created ? "版本耗时已记录。" : "版本耗时已记录，无需重复写入。";
        } catch (IllegalArgumentException exception) {
            return failure(result, "invalid_input", exception.getMessage());
        } catch (DataAccessException | TransactionException exception) {
            LOG.warn("版本耗时暂无法写入，数据库异常类型为 {}", exception.getClass().getSimpleName());
            return failure(result, "storage_unavailable", "版本耗时暂无法写入，请稍后重试。");
        }
    }

    /** 为业务失败填充可重试判断所需的原因。 */
    private String failure(ObjectNode result, String reason, String message) {
        result.put("status", "failed").put("failureReason", reason);
        result.putObject("error").put("message", message);
        return message;
    }

    /** 仅接受部署配置的服务密钥，密钥不会进入业务结果。 */
    private boolean authorized(String value) {
        return value != null && value.startsWith("Bearer ") && MessageDigest.isEqual(
                serviceKey, value.substring(7).getBytes(StandardCharsets.UTF_8));
    }

    /** 检查用于回送的运行标识。 */
    private static boolean validRunId(String value) {
        return value != null && !value.trim().isEmpty() && value.length() <= 128
                && value.codePoints().noneMatch(Character::isISOControl);
    }

    /** 创建指定的标准 AG-UI 事件。 */
    private ObjectNode event(String type) {
        return json.createObjectNode().put("type", type);
    }

    /** 由 Spring 负责 SSE 编码。 */
    private void send(SseEmitter emitter, ObjectNode event) throws IOException {
        emitter.send(SseEmitter.event().data(event, MediaType.APPLICATION_JSON));
    }
}
