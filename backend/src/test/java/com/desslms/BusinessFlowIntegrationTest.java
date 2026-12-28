package com.desslms;

import com.desslms.entity.BatteryAssessment;
import com.desslms.entity.BatteryData;
import com.desslms.mapper.AssessmentMapper;
import com.desslms.mapper.BatteryDataMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BusinessFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private BatteryDataMapper batteryDataMapper;
    @Autowired
    private AssessmentMapper assessmentMapper;

    @Test
    void basicBusinessLoopWorksThroughHttpApi() throws Exception {
        JsonNode adminLogin = login("admin", "Admin@123");
        JsonNode operatorLogin = login("operator", "Operator@123");
        String adminToken = adminLogin.path("data").path("token").asText();
        String operatorToken = operatorLogin.path("data").path("token").asText();
        long operatorId = operatorLogin.path("data").path("user").path("id").asLong();
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // 电站与设备 CRUD
        Map<String, Object> stationBody = new LinkedHashMap<>();
        stationBody.put("stationName", "集成测试储能站-" + suffix);
        stationBody.put("stationCode", "TEST-ST-" + suffix);
        stationBody.put("region", "华东");
        stationBody.put("address", "测试路1号");
        stationBody.put("installedCapacityMw", 50);
        stationBody.put("commissionDate", "2025-01-10");
        stationBody.put("status", "RUNNING");
        JsonNode station = requestJson(post("/api/stations"), adminToken, stationBody, 200).path("data");
        long stationId = station.path("id").asLong();

        Map<String, Object> deviceBody = new LinkedHashMap<>();
        deviceBody.put("stationId", stationId);
        deviceBody.put("deviceCode", "TEST-BAT-" + suffix);
        deviceBody.put("deviceName", "集成测试电池舱");
        deviceBody.put("deviceType", "BATTERY");
        deviceBody.put("model", "TEST-280Ah");
        deviceBody.put("ratedCapacity", 280);
        deviceBody.put("commissionedAt", "2025-01-12");
        deviceBody.put("status", "ONLINE");
        JsonNode device = requestJson(post("/api/devices"), adminToken, deviceBody, 200).path("data");
        long deviceId = device.path("id").asLong();

        // 模拟采集与查询
        JsonNode collected = requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        assertThat(collected.path("data").path("collected").asInt()).isGreaterThanOrEqualTo(1);
        mockMvc.perform(get("/api/monitoring/devices/{id}/latest", deviceId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deviceId").value(deviceId))
                .andExpect(jsonPath("$.data.soc").isNumber());
        mockMvc.perform(get("/api/monitoring/devices/{id}/history", deviceId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].deviceId").value(deviceId));

        // 模拟异常、告警自动生成与去重
        mockMvc.perform(post("/api/monitoring/simulation/anomaly/{id}", deviceId)
                        .param("faultType", "HIGH_TEMPERATURE")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        MvcResult alarmResult = mockMvc.perform(get("/api/alarms")
                        .param("deviceId", String.valueOf(deviceId))
                        .param("alarmType", "HIGH_TEMPERATURE")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andReturn();
        JsonNode alarm = objectMapper.readTree(alarmResult.getResponse().getContentAsByteArray()).path("data").path("records").get(0);
        long alarmId = alarm.path("id").asLong();
        assertThat(alarm.path("triggerCount").asInt()).isEqualTo(3);

        // 运维人员处理告警
        Map<String, Object> handleBody = Map.of("alarmStatus", "RESOLVED", "note", "集成测试：已检查散热系统");
        requestJson(put("/api/alarms/{id}/handle", alarmId), operatorToken, handleBody, 200);

        // 工单创建、分配与状态闭环
        Map<String, Object> orderBody = new LinkedHashMap<>();
        orderBody.put("deviceId", deviceId);
        orderBody.put("title", "集成测试温升工单-" + suffix);
        orderBody.put("description", "验证工单从待处理到完成的完整状态流转");
        orderBody.put("priority", "HIGH");
        orderBody.put("assigneeId", operatorId);
        JsonNode order = requestJson(post("/api/orders"), operatorToken, orderBody, 200).path("data");
        long orderId = order.path("id").asLong();
        assertThat(order.path("status").asText()).isEqualTo("PENDING");

        requestJson(put("/api/orders/{id}/status", orderId), operatorToken,
                Map.of("status", "PROCESSING", "note", "开始排查"), 200);
        JsonNode completedOrder = requestJson(put("/api/orders/{id}/status", orderId), operatorToken,
                Map.of("status", "COMPLETED", "note", "已更换散热风扇并复测正常"), 200).path("data");
        assertThat(completedOrder.path("status").asText()).isEqualTo("COMPLETED");
        assertThat(completedOrder.path("records").size()).isGreaterThanOrEqualTo(3);

        // 写入历史评估依据后，通过接口执行 SOH/RUL 评估
        BatteryData latest = batteryDataMapper.selectLatestByDeviceId(deviceId);
        BigDecimal currentCycle = latest.getCycleCount();
        BigDecimal rated = new BigDecimal("280");
        for (int i = 0; i < 6; i++) {
            BigDecimal cycle = currentCycle.subtract(BigDecimal.valueOf((5 - i) * 6L));
            BigDecimal soh = BigDecimal.valueOf(100).subtract(cycle.multiply(new BigDecimal("0.008")));
            BatteryAssessment history = new BatteryAssessment();
            history.setDeviceId(deviceId);
            history.setRatedCapacityAh(rated);
            history.setActualCapacityAh(rated.multiply(soh).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
            history.setSoh(soh.setScale(4, RoundingMode.HALF_UP));
            history.setCycleCount(cycle);
            history.setModelName("集成测试历史数据");
            history.setPredictionStatus("HISTORICAL_SEED");
            history.setNote("用于构造回归历史点");
            history.setAssessedAt(LocalDateTime.now().minusDays(30L - i * 5L));
            assessmentMapper.insert(history);
        }
        JsonNode report = requestJson(post("/api/assessments/devices/{id}", deviceId), operatorToken, null, 200).path("data");
        assertThat(report.path("currentSoh").decimalValue()).isBetween(new BigDecimal("80"), new BigDecimal("100"));
        assertThat(report.path("predictionStatus").asText()).isEqualTo("OK");
        assertThat(report.path("rulCycles").decimalValue()).isPositive();
        assertThat(report.path("estimate").asBoolean()).isTrue();
        assertThat(report.path("history").size()).isGreaterThanOrEqualTo(7);

        // 首页统计、已解决告警后的设备与电站逻辑删除
        mockMvc.perform(get("/api/dashboard/overview").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stationTotal").isNumber());
        mockMvc.perform(delete("/api/devices/{id}", deviceId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/stations/{id}", stationId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnauthenticatedAndUnauthorizedRequests() throws Exception {
        mockMvc.perform(get("/api/dashboard/overview"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));

        JsonNode managerLogin = login("manager", "Manager@123");
        String managerToken = managerLogin.path("data").path("token").asText();
        Map<String, Object> stationBody = Map.of(
                "stationName", "无权限测试站", "stationCode", "NO-AUTH-" + UUID.randomUUID(),
                "region", "华东", "address", "测试地址", "installedCapacityMw", 10,
                "commissionDate", "2025-01-01", "status", "RUNNING");
        requestJson(post("/api/stations"), managerToken, stationBody, 403);
    }

    @Test
    void enforcesOrderClaimRulesAndReturnsCompleteHistoryWindow() throws Exception {
        JsonNode adminLogin = login("admin", "Admin@123");
        JsonNode operatorLogin = login("operator", "Operator@123");
        JsonNode operator2Login = login("operator2", "Operator@123");
        String adminToken = adminLogin.path("data").path("token").asText();
        String operatorToken = operatorLogin.path("data").path("token").asText();
        String operator2Token = operator2Login.path("data").path("token").asText();
        long adminId = adminLogin.path("data").path("user").path("id").asLong();
        long operatorId = operatorLogin.path("data").path("user").path("id").asLong();
        long operator2Id = operator2Login.path("data").path("user").path("id").asLong();
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Map<String, Object> stationBody = new LinkedHashMap<>();
        stationBody.put("stationName", "工单权限测试站-" + suffix);
        stationBody.put("stationCode", "RULE-ST-" + suffix);
        stationBody.put("region", "华东");
        stationBody.put("address", "权限测试路1号");
        stationBody.put("installedCapacityMw", 20);
        stationBody.put("commissionDate", "2025-03-01");
        stationBody.put("status", "RUNNING");
        long stationId = requestJson(post("/api/stations"), adminToken, stationBody, 200)
                .path("data").path("id").asLong();

        Map<String, Object> deviceBody = new LinkedHashMap<>();
        deviceBody.put("stationId", stationId);
        deviceBody.put("deviceCode", "RULE-BAT-" + suffix);
        deviceBody.put("deviceName", "工单权限测试电池舱");
        deviceBody.put("deviceType", "BATTERY");
        deviceBody.put("model", "TEST-280Ah");
        deviceBody.put("ratedCapacity", 280);
        deviceBody.put("commissionedAt", "2025-03-02");
        deviceBody.put("status", "ONLINE");
        long deviceId = requestJson(post("/api/devices"), adminToken, deviceBody, 200)
                .path("data").path("id").asLong();

        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        requestJson(post("/api/monitoring/simulation/collect"), adminToken, null, 200);
        JsonNode fullHistory = requestJson(get("/api/monitoring/devices/{id}/history", deviceId), adminToken, null, 200);
        assertThat(fullHistory.path("data").size()).isEqualTo(3);
        JsonNode limitedHistory = requestJson(get("/api/monitoring/devices/{id}/history", deviceId)
                .param("limit", "1"), adminToken, null, 200);
        assertThat(limitedHistory.path("data").size()).isEqualTo(1);

        JsonNode assignees = requestJson(get("/api/users/assignees"), adminToken, null, 200).path("data");
        assertThat(assignees.findValuesAsText("roleNames")).allMatch(role -> role.contains("运维人员") && !role.contains("管理员"));
        assertThat(assignees.findValuesAsText("id")).doesNotContain(String.valueOf(adminId));

        Map<String, Object> orderBody = new LinkedHashMap<>();
        orderBody.put("deviceId", deviceId);
        orderBody.put("title", "未分配工单-" + suffix);
        orderBody.put("description", "验证领取与处理权限");
        orderBody.put("priority", "MEDIUM");
        long orderId = requestJson(post("/api/orders"), adminToken, orderBody, 200).path("data").path("id").asLong();

        requestJson(put("/api/orders/{id}/assign", orderId), operatorToken, Map.of("assigneeId", operator2Id), 403);
        requestJson(put("/api/orders/{id}/status", orderId), operatorToken,
                Map.of("status", "PROCESSING", "note", "未领取直接处理"), 403);
        requestJson(post("/api/orders/{id}/records", orderId), operatorToken,
                Map.of("actionType", "NOTE", "content", "未领取直接记录"), 403);

        JsonNode claimed = requestJson(put("/api/orders/{id}/assign", orderId), operatorToken,
                Map.of("assigneeId", operatorId), 200).path("data");
        assertThat(claimed.path("status").asText()).isEqualTo("PENDING");
        assertThat(claimed.path("assigneeId").asLong()).isEqualTo(operatorId);
        assertThat(claimed.path("records").get(claimed.path("records").size() - 1).path("actionType").asText())
                .isEqualTo("CLAIM");

        requestJson(put("/api/orders/{id}/status", orderId), operatorToken,
                Map.of("status", "PROCESSING", "note", "领取后开始处理"), 200);
        requestJson(put("/api/orders/{id}/assign", orderId), operatorToken,
                Map.of("assigneeId", operator2Id), 403);

        JsonNode reassigned = requestJson(put("/api/orders/{id}/assign", orderId), adminToken,
                Map.of("assigneeId", operator2Id), 200).path("data");
        assertThat(reassigned.path("assigneeId").asLong()).isEqualTo(operator2Id);
        requestJson(put("/api/orders/{id}/status", orderId), operatorToken,
                Map.of("status", "COMPLETED", "note", "非本人处理"), 403);
        requestJson(put("/api/orders/{id}/status", orderId), operator2Token,
                Map.of("status", "COMPLETED", "note", "已由领取人完成处理"), 200);

        Map<String, Object> adminAsAssignee = new LinkedHashMap<>(orderBody);
        adminAsAssignee.put("title", "管理员处理人测试-" + suffix);
        adminAsAssignee.put("assigneeId", adminId);
        requestJson(post("/api/orders"), adminToken, adminAsAssignee, 400);

        requestJson(delete("/api/devices/{id}", deviceId), adminToken, null, 200);
        requestJson(delete("/api/stations/{id}", stationId), adminToken, null, 200);
    }

    @Test
    void concurrentOperatorsCannotBothClaimTheSameOrder() throws Exception {
        JsonNode adminLogin = login("admin", "Admin@123");
        JsonNode operatorLogin = login("operator", "Operator@123");
        JsonNode operator2Login = login("operator2", "Operator@123");
        String adminToken = adminLogin.path("data").path("token").asText();
        String operatorToken = operatorLogin.path("data").path("token").asText();
        String operator2Token = operator2Login.path("data").path("token").asText();
        long operatorId = operatorLogin.path("data").path("user").path("id").asLong();
        long operator2Id = operator2Login.path("data").path("user").path("id").asLong();
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Map<String, Object> stationBody = new LinkedHashMap<>();
        stationBody.put("stationName", "并发领取测试站-" + suffix);
        stationBody.put("stationCode", "RACE-ST-" + suffix);
        stationBody.put("region", "华东");
        stationBody.put("address", "并发测试路1号");
        stationBody.put("installedCapacityMw", 20);
        stationBody.put("commissionDate", "2025-03-01");
        stationBody.put("status", "RUNNING");
        long stationId = requestJson(post("/api/stations"), adminToken, stationBody, 200)
                .path("data").path("id").asLong();

        Map<String, Object> deviceBody = new LinkedHashMap<>();
        deviceBody.put("stationId", stationId);
        deviceBody.put("deviceCode", "RACE-BAT-" + suffix);
        deviceBody.put("deviceName", "并发领取测试电池舱");
        deviceBody.put("deviceType", "BATTERY");
        deviceBody.put("model", "TEST-280Ah");
        deviceBody.put("ratedCapacity", 280);
        deviceBody.put("commissionedAt", "2025-03-02");
        deviceBody.put("status", "ONLINE");
        long deviceId = requestJson(post("/api/devices"), adminToken, deviceBody, 200)
                .path("data").path("id").asLong();

        Map<String, Object> orderBody = new LinkedHashMap<>();
        orderBody.put("deviceId", deviceId);
        orderBody.put("title", "并发领取工单-" + suffix);
        orderBody.put("description", "验证两个运维人员同时领取时只有一个成功");
        orderBody.put("priority", "HIGH");
        long orderId = requestJson(post("/api/orders"), adminToken, orderBody, 200)
                .path("data").path("id").asLong();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = Collections.synchronizedList(new ArrayList<>());
        try {
            List<Future<?>> futures = List.of(
                    pool.submit(claimTask(orderId, operatorToken, operatorId, ready, start, statuses)),
                    pool.submit(claimTask(orderId, operator2Token, operator2Id, ready, start, statuses))
            );
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        statuses.sort(Integer::compareTo);
        assertThat(statuses).containsExactly(200, 409);
        JsonNode detail = requestJson(get("/api/orders/{id}", orderId), adminToken, null, 200).path("data");
        long assigneeId = detail.path("assigneeId").asLong();
        assertThat(List.of(operatorId, operator2Id)).contains(assigneeId);
        int claimRecords = 0;
        for (JsonNode record : detail.path("records")) {
            if ("CLAIM".equals(record.path("actionType").asText())) {
                claimRecords++;
            }
        }
        assertThat(claimRecords).isEqualTo(1);

        requestJson(put("/api/orders/{id}/status", orderId), adminToken,
                Map.of("status", "CANCELLED", "note", "并发测试清理"), 200);
        requestJson(delete("/api/devices/{id}", deviceId), adminToken, null, 200);
        requestJson(delete("/api/stations/{id}", stationId), adminToken, null, 200);
    }

    private Runnable claimTask(long orderId, String token, long operatorId, CountDownLatch ready,
                               CountDownLatch start, List<Integer> statuses) {
        return () -> {
            try {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                MvcResult result = mockMvc.perform(put("/api/orders/{id}/assign", orderId)
                                .header("Authorization", bearer(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsBytes(Map.of("assigneeId", operatorId))))
                        .andReturn();
                statuses.add(result.getResponse().getStatus());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        };
    }

    private JsonNode login(String username, String password) throws Exception {
        return requestJson(post("/api/auth/login"), null,
                Map.of("username", username, "password", password), 200);
    }

    private JsonNode requestJson(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder,
                                 String token, Object body, int expectedStatus) throws Exception {
        if (token != null) {
            builder.header("Authorization", bearer(token));
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(body));
        }
        MvcResult result = mockMvc.perform(builder).andExpect(status().is(expectedStatus)).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
