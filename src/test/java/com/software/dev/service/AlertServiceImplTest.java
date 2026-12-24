package com.software.dev.service;

import com.software.dev.entity.AlertConfig;
import com.software.dev.entity.AlertRecord;
import com.software.dev.entity.ApiResponse;
import com.software.dev.entity.ApiTask;
import com.software.dev.mapper.AlertConfigMapper;
import com.software.dev.mapper.AlertRecordMapper;
import com.software.dev.mapper.ApiResponseMapper;
import com.software.dev.mapper.ApiTaskMapper;
import com.software.dev.service.impl.AlertServiceImpl;
import com.software.dev.util.HttpUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertServiceImplTest {

    @Mock
    private AlertConfigMapper alertConfigMapper;
    @Mock
    private AlertRecordMapper alertRecordMapper;
    @Mock
    private ApiTaskMapper apiTaskMapper;
    @Mock
    private ApiResponseMapper apiResponseMapper;

    @InjectMocks
    private AlertServiceImpl service;

    private ApiTask task;

    @BeforeEach
    void setUp() {
        task = new ApiTask();
        task.setId("task-a");
        task.setTaskName("任务A");
        task.setAlertEnabled(true);
    }

    @Test
    void saveCreatesIndependentConfigPerTask() {
        when(apiTaskMapper.findById("task-a")).thenReturn(task);
        when(alertConfigMapper.selectByTaskId("task-a")).thenReturn(null);
        AlertConfig config = validConfig("task-a", "https://hooks.example.com/a");

        assertTrue(service.saveAlertConfig(config));

        ArgumentCaptor<AlertConfig> captor = ArgumentCaptor.forClass(AlertConfig.class);
        verify(alertConfigMapper).insert(captor.capture());
        verify(alertConfigMapper, never()).update(any());
        assertNotNull(captor.getValue().getId());
        assertEquals("task-a", captor.getValue().getTaskId());
        assertEquals("POST", captor.getValue().getHttpMethod());
        assertTrue(captor.getValue().getEnabled());
        verify(apiTaskMapper).updateTaskAlertEnabled("task-a", true);
    }

    @Test
    void saveUpdatesOnlyTheSameTaskConfig() {
        AlertConfig existing = new AlertConfig();
        existing.setId("cfg-a");
        existing.setTaskId("task-a");
        existing.setCreateTime(java.time.LocalDateTime.now().minusDays(1));
        when(apiTaskMapper.findById("task-a")).thenReturn(task);
        when(alertConfigMapper.selectByTaskId("task-a")).thenReturn(existing);
        AlertConfig config = validConfig("task-a", "https://hooks.example.com/a2");
        config.setFailureRateThreshold(80);
        config.setEnabled(false);

        assertTrue(service.saveAlertConfig(config));

        ArgumentCaptor<AlertConfig> captor = ArgumentCaptor.forClass(AlertConfig.class);
        verify(alertConfigMapper).update(captor.capture());
        verify(alertConfigMapper, never()).insert(any());
        assertEquals("cfg-a", captor.getValue().getId());
        assertEquals(existing.getCreateTime(), captor.getValue().getCreateTime());
        assertNotNull(captor.getValue().getUpdateTime());
        verify(apiTaskMapper).updateTaskAlertEnabled("task-a", false);
    }

    @Test
    void saveRejectsInvalidConfig() {
        when(apiTaskMapper.findById("task-a")).thenReturn(task);

        AlertConfig thresholdZero = validConfig("task-a", "https://hooks.example.com/a");
        thresholdZero.setFailureRateThreshold(0);
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(thresholdZero));

        AlertConfig thresholdTooHigh = validConfig("task-a", "https://hooks.example.com/a");
        thresholdTooHigh.setFailureRateThreshold(101);
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(thresholdTooHigh));

        AlertConfig intervalZero = validConfig("task-a", "https://hooks.example.com/a");
        intervalZero.setCheckInterval(0);
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(intervalZero));

        AlertConfig intervalTooHigh = validConfig("task-a", "https://hooks.example.com/a");
        intervalTooHigh.setCheckInterval(1441);
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(intervalTooHigh));

        AlertConfig badUrl = validConfig("task-a", "ftp://hooks.example.com/a");
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(badUrl));

        AlertConfig badMethod = validConfig("task-a", "https://hooks.example.com/a");
        badMethod.setHttpMethod("DELETE");
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(badMethod));

        AlertConfig badHeaders = validConfig("task-a", "https://hooks.example.com/a");
        badHeaders.setHeaders("[1,2,3]");
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(badHeaders));

        AlertConfig badHeaders2 = validConfig("task-a", "https://hooks.example.com/a");
        badHeaders2.setHeaders("not-json");
        assertThrows(IllegalArgumentException.class, () -> service.saveAlertConfig(badHeaders2));

        verify(alertConfigMapper, never()).insert(any());
        verify(alertConfigMapper, never()).update(any());
    }

    @Test
    void failureDefinitionIncludesHttpErrorsAndNetworkErrorsNotOnlyAssertions() {
        ApiResponse networkError = response("ERROR", null, null);
        ApiResponse http500NoAssertion = response("SUCCESS", 500, null);
        ApiResponse http404 = response("SUCCESS", 404, null);
        ApiResponse assertionFailed = response("SUCCESS", 200, false);
        ApiResponse assertionPassed = response("SUCCESS", 200, true);
        ApiResponse http200NoAssertion = response("SUCCESS", 200, null);
        ApiResponse redirect = response("SUCCESS", 302, null);

        assertTrue(service.isFailureResponse(networkError));
        assertTrue(service.isFailureResponse(http500NoAssertion));
        assertTrue(service.isFailureResponse(http404));
        assertTrue(service.isFailureResponse(assertionFailed));
        assertFalse(service.isFailureResponse(assertionPassed));
        assertFalse(service.isFailureResponse(http200NoAssertion));
        assertFalse(service.isFailureResponse(redirect));
        assertFalse(service.isFailureResponse(null));
    }

    @Test
    void checkUsesEachTasksOwnConfigAndCountsHttpFailuresWithoutAssertions() {
        ApiTask taskB = new ApiTask();
        taskB.setId("task-b");
        taskB.setTaskName("任务B");
        taskB.setAlertEnabled(true);

        AlertConfig configA = validConfig("task-a", "https://hooks.example.com/a");
        configA.setId("cfg-a");
        configA.setHeaders("{\"X-Token\":\"a,b:c\",\"Authorization\":\"Bearer token\"}");
        configA.setBody("{\"task\":\"${taskName}\",\"rate\":\"${failureRate}\",\"value\":${failureRateValue},\"threshold\":${threshold}}");
        AlertConfig configB = validConfig("task-b", "https://hooks.example.com/b");
        configB.setId("cfg-b");
        configB.setHttpMethod("PUT");
        configB.setCheckInterval(30);

        when(alertConfigMapper.selectAllEnabled()).thenReturn(List.of(configA, configB));
        when(apiTaskMapper.findById("task-a")).thenReturn(task);
        when(apiTaskMapper.findById("task-b")).thenReturn(taskB);

        // A: 1 个 HTTP 500（无断言）+ 1 个断言失败 + 1 个成功 => 2/3 ≈ 67% >= 50%
        when(apiResponseMapper.findByPageWithConditions(eq(1), eq(1000), eq("task-a"), anyString(), anyString()))
                .thenReturn(List.of(response("SUCCESS", 500, null), response("SUCCESS", 200, false), response("SUCCESS", 200, true)));
        // B: 1 个 HTTP 500 + 1 个成功 => 50% >= 50%
        when(apiResponseMapper.findByPageWithConditions(eq(1), eq(1000), eq("task-b"), anyString(), anyString()))
                .thenReturn(List.of(response("SUCCESS", 500, null), response("SUCCESS", 200, true)));

        try (MockedStatic<HttpUtil> http = mockStatic(HttpUtil.class)) {
            http.when(() -> HttpUtil.request(anyString(), anyString(), anyMap(), anyMap(), anyString(), anyString()))
                    .thenReturn("{\"ok\":true}");

            service.checkAndTriggerAlerts();

            ArgumentCaptor<AlertRecord> recordCaptor = ArgumentCaptor.forClass(AlertRecord.class);
            verify(alertRecordMapper, times(2)).insert(recordCaptor.capture());
            List<AlertRecord> records = recordCaptor.getAllValues();
            AlertRecord recordA = records.stream().filter(r -> "task-a".equals(r.getTaskId())).findFirst().orElseThrow();
            AlertRecord recordB = records.stream().filter(r -> "task-b".equals(r.getTaskId())).findFirst().orElseThrow();
            assertEquals(67, recordA.getFailureRate());
            assertEquals(2, recordA.getFailureCount());
            assertEquals(3, recordA.getTotalCount());
            assertEquals(50, recordB.getFailureRate());
            assertEquals("https://hooks.example.com/a", recordA.getApiUrl());
            assertEquals("https://hooks.example.com/b", recordB.getApiUrl());
            assertTrue(recordA.getAlertMessage().contains("失败率"));

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, String>> headersCaptor = ArgumentCaptor.forClass(Map.class);
            ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
            http.verify(() -> HttpUtil.request(eq("https://hooks.example.com/a"), eq("POST"), headersCaptor.capture(),
                    anyMap(), bodyCaptor.capture(), anyString()));
            assertEquals("a,b:c", headersCaptor.getValue().get("X-Token"));
            assertEquals("Bearer token", headersCaptor.getValue().get("Authorization"));
            assertTrue(bodyCaptor.getValue().contains("\"task\":\"任务A\""));
            assertTrue(bodyCaptor.getValue().contains("\"rate\":\"67%\""));
            assertTrue(bodyCaptor.getValue().contains("\"value\":67"));
            assertTrue(bodyCaptor.getValue().contains("\"threshold\":50"));

            http.verify(() -> HttpUtil.request(eq("https://hooks.example.com/b"), eq("PUT"), anyMap(), anyMap(), anyString(), anyString()));
        }

        verify(alertConfigMapper).updateLastCheckTime("cfg-a");
        verify(alertConfigMapper).updateLastCheckTime("cfg-b");
    }

    @Test
    void checkSkipsTaskWhoseAlertFlagIsDisabled() {
        AlertConfig config = validConfig("task-a", "https://hooks.example.com/a");
        config.setId("cfg-a");
        task.setAlertEnabled(false);
        when(alertConfigMapper.selectAllEnabled()).thenReturn(List.of(config));
        when(apiTaskMapper.findById("task-a")).thenReturn(task);

        service.checkAndTriggerAlerts();

        verify(apiResponseMapper, never()).findByPageWithConditions(anyInt(), anyInt(),
                anyString(), anyString(), anyString());
        verify(alertRecordMapper, never()).insert(any());
    }

    private AlertConfig validConfig(String taskId, String apiUrl) {
        AlertConfig config = new AlertConfig();
        config.setTaskId(taskId);
        config.setFailureRateThreshold(50);
        config.setCheckInterval(60);
        config.setApiUrl(apiUrl);
        config.setHttpMethod("POST");
        config.setHeaders("{\"Content-Type\":\"application/json\"}");
        config.setBody("{\"message\":\"detected\"}");
        config.setEnabled(true);
        return config;
    }

    private ApiResponse response(String status, Integer code, Boolean allAssertionsPassed) {
        ApiResponse response = new ApiResponse();
        response.setStatus(status);
        response.setResponseCode(code);
        response.setAllAssertionsPassed(allAssertionsPassed);
        return response;
    }
}
