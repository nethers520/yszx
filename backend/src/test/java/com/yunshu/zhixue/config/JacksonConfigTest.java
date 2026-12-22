package com.yunshu.zhixue.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.exception.FieldErrorItem;
import com.yunshu.zhixue.common.response.ApiResponse;
import com.yunshu.zhixue.common.response.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验 04.API接口设计.md 2.1 / 2.3 节的 JSON 约定：ID 为字符串、计数为数字、时间为 UTC ISO-8601 毫秒格式。
 */
class JacksonConfigTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();
        new JacksonConfig().apiJsonCustomizer().customize(builder);
        objectMapper = builder.build();
    }

    @Test
    void longWrapperSerializedAsString_primitiveLongAndIntegerStayNumbers() throws Exception {
        // 字段声明类型决定序列化方式：Long（ID）-> 字符串；int / 基本类型 long（计数）-> 数字
        record Sample(Long id, int count, long total) {
        }
        Sample sample = new Sample(1234567890123456789L, 15, 21L);

        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(sample));
        assertTrue(node.get("id").isTextual());
        assertEquals("1234567890123456789", node.get("id").asText());
        assertTrue(node.get("count").isNumber());
        assertTrue(node.get("total").isNumber());
    }

    @Test
    void localDateTimeSerializedAsUtcMillis() throws Exception {
        Map<String, Object> payload = Map.of("time", LocalDateTime.of(2026, 12, 20, 8, 15, 30, 123_000_000));
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(payload));
        assertEquals("2026-12-20T08:15:30.123Z", node.get("time").asText());
    }

    @Test
    void localDateTimeDeserializedFromUtcIso() throws Exception {
        LocalDateTime value = objectMapper.readValue("\"2026-12-20T16:15:30.123+08:00\"", LocalDateTime.class);
        assertEquals(LocalDateTime.of(2026, 12, 20, 8, 15, 30, 123_000_000), value);
    }

    @Test
    void successResponseStructure() throws Exception {
        ApiResponse<Map<String, Object>> response = ApiResponse.ok(Map.of("id", 1L));
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(response));

        assertEquals("OK", node.get("code").asText());
        assertEquals("操作成功", node.get("message").asText());
        assertEquals("1", node.get("data").get("id").asText());
        assertFalse(node.has("errors"));
        assertTrue(node.get("timestamp").asText().matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z"));
    }

    @Test
    void errorResponseStructureWithFieldErrors() throws Exception {
        ApiResponse<Void> response = ApiResponse.error(
                ErrorCode.VALIDATION_ERROR,
                ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                List.of(new FieldErrorItem("phone", "手机号格式不正确")));
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(response));

        assertEquals("VALIDATION_ERROR", node.get("code").asText());
        assertTrue(node.get("data").isNull());
        assertEquals("phone", node.get("errors").get(0).get("field").asText());
        assertEquals("手机号格式不正确", node.get("errors").get(0).get("reason").asText());
    }

    @Test
    void pageResultNumbersStayNumeric() throws Exception {
        PageResult<String> page = PageResult.of(List.of("a"), 1, 10, 21);
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(page));

        assertTrue(node.get("total").isNumber());
        assertEquals(21L, node.get("total").asLong());
        assertTrue(node.get("totalPages").isNumber());
        assertEquals(3L, node.get("totalPages").asLong());
        assertTrue(node.get("page").isNumber());
        assertTrue(node.get("size").isNumber());
    }

    @Test
    void instantSerializedAsUtcMillis() throws Exception {
        JsonNode node = objectMapper.readTree(objectMapper.writeValueAsString(
                Map.of("ts", Instant.parse("2026-12-20T08:15:30.123Z"))));
        assertEquals("2026-12-20T08:15:30.123Z", node.get("ts").asText());
    }
}
