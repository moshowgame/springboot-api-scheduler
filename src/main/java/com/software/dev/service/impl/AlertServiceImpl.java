package com.software.dev.service.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.software.dev.entity.AlertConfig;
import com.software.dev.entity.AlertRecord;
import com.software.dev.entity.ApiResponse;
import com.software.dev.entity.ApiTask;
import com.software.dev.mapper.AlertConfigMapper;
import com.software.dev.mapper.AlertRecordMapper;
import com.software.dev.mapper.ApiResponseMapper;
import com.software.dev.mapper.ApiTaskMapper;
import com.software.dev.service.AlertService;
import com.software.dev.util.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class AlertServiceImpl implements AlertService {

    @Autowired
    private AlertConfigMapper alertConfigMapper;

    @Autowired
    private AlertRecordMapper alertRecordMapper;

    @Autowired
    private ApiTaskMapper apiTaskMapper;

    @Autowired
    private ApiResponseMapper apiResponseMapper;

    @Override
    @Transactional
    public boolean saveAlertConfig(AlertConfig alertConfig) {
        validateAlertConfig(alertConfig);
        LocalDateTime now = LocalDateTime.now();
        // 每个任务独立保存一条配置（数据库 alert_config.task_id 唯一）
        AlertConfig existing = alertConfigMapper.selectByTaskId(alertConfig.getTaskId());
        if (existing != null) {
            alertConfig.setId(existing.getId());
            alertConfig.setCreateTime(existing.getCreateTime());
            alertConfig.setUpdateTime(now);
            alertConfigMapper.update(alertConfig);
        } else {
            alertConfig.setId(UUID.randomUUID().toString());
            alertConfig.setCreateTime(now);
            alertConfig.setUpdateTime(now);
            alertConfigMapper.insert(alertConfig);
        }

        // 更新任务的警报启用状态
        apiTaskMapper.updateTaskAlertEnabled(alertConfig.getTaskId(), alertConfig.getEnabled());
        return true;
    }

    /**
     * 校验警报配置，非法时抛出 IllegalArgumentException（由页面/接口层转换为友好提示）。
     */
    private void validateAlertConfig(AlertConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("警报配置不能为空");
        }
        if (config.getTaskId() == null || config.getTaskId().isBlank()) {
            throw new IllegalArgumentException("请选择要配置警报的任务");
        }
        if (apiTaskMapper.findById(config.getTaskId()) == null) {
            throw new IllegalArgumentException("任务不存在或已被删除");
        }
        if (config.getFailureRateThreshold() == null
                || config.getFailureRateThreshold() < 1 || config.getFailureRateThreshold() > 100) {
            throw new IllegalArgumentException("失败率阈值必须在 1-100 之间");
        }
        if (config.getCheckInterval() == null || config.getCheckInterval() < 1 || config.getCheckInterval() > 1440) {
            throw new IllegalArgumentException("检查间隔必须在 1-1440 分钟之间");
        }
        String apiUrl = config.getApiUrl() == null ? "" : config.getApiUrl().trim();
        if (apiUrl.isEmpty()) {
            throw new IllegalArgumentException("警报 API 地址不能为空");
        }
        try {
            URI uri = URI.create(apiUrl);
            String scheme = uri.getScheme();
            if (scheme == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException("警报 API 地址必须是合法的 http/https 地址");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("警报 API 地址必须是合法的 http/https 地址");
        }
        config.setApiUrl(apiUrl);

        String method = config.getHttpMethod() == null || config.getHttpMethod().isBlank()
                ? "POST" : config.getHttpMethod().trim().toUpperCase();
        if (!"GET".equals(method) && !"POST".equals(method) && !"PUT".equals(method)) {
            throw new IllegalArgumentException("请求方法仅支持 GET / POST / PUT");
        }
        config.setHttpMethod(method);

        String headers = config.getHeaders();
        if (headers != null && !headers.isBlank()) {
            try {
                Object parsed = JSON.parse(headers);
                if (!(parsed instanceof JSONObject)) {
                    throw new IllegalArgumentException("请求头必须是合法的 JSON 对象");
                }
                config.setHeaders(JSON.toJSONString(parsed));
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalArgumentException("请求头必须是合法的 JSON 对象");
            }
        } else {
            config.setHeaders(null);
        }
        if (config.getBody() != null && config.getBody().isBlank()) {
            config.setBody(null);
        }
        if (config.getEnabled() == null) {
            config.setEnabled(true);
        }
    }

    @Override
    public AlertConfig getAlertConfigByTaskId(String taskId) {
        return alertConfigMapper.selectByTaskId(taskId);
    }

    @Override
    public List<AlertConfig> getAllEnabledAlertConfigs() {
        return alertConfigMapper.selectAllEnabled();
    }

    @Override
    @Transactional
    public boolean enableTaskAlert(String taskId, boolean enabled) {
        try {
            // 更新任务表中的警报启用状态
            apiTaskMapper.updateTaskAlertEnabled(taskId, enabled);

            // 更新警报配置表中的启用状态
            AlertConfig config = alertConfigMapper.selectByTaskId(taskId);
            if (config != null) {
                config.setEnabled(enabled);
                config.setUpdateTime(LocalDateTime.now());
                alertConfigMapper.update(config);
            }

            return true;
        } catch (Exception e) {
            log.error("更新任务警报状态失败", e);
            return false;
        }
    }

    @Override
    @Scheduled(cron = "0 0 * * * ?")
    public void checkAndTriggerAlerts() {
        try {
            // 每个任务使用自己的警报配置（阈值、窗口、通知地址互不影响）
            List<AlertConfig> enabledConfigs = alertConfigMapper.selectAllEnabled();
            if (enabledConfigs.isEmpty()) {
                log.info("未找到启用的警报配置，跳过检查");
                return;
            }
            int checked = 0;
            for (AlertConfig config : enabledConfigs) {
                ApiTask task = apiTaskMapper.findById(config.getTaskId());
                if (task == null) {
                    log.warn("警报配置关联的任务不存在，跳过: {}", config.getTaskId());
                    continue;
                }
                if (!Boolean.TRUE.equals(task.getAlertEnabled())) {
                    continue;
                }
                checkTaskFailureRate(config, task);
                alertConfigMapper.updateLastCheckTime(config.getId());
                checked++;
            }
            log.info("警报检查完成，共检查 {} 个任务", checked);
        } catch (Exception e) {
            log.error("检查警报失败", e);
        }
    }

    /**
     * 检查指定任务的失败率是否超过配置的阈值，如果超过则触发警报
     *
     * @param config 警报配置，包含检查间隔和失败率阈值等信息
     * @param task 需要检查的任务
     * @throws Exception 当查询响应记录或计算失败率过程中发生错误时抛出
     */
    private void checkTaskFailureRate(AlertConfig config, ApiTask task) {
        try {
            // 获取过去N分钟内的响应记录（N为配置的检查间隔）
            LocalDateTime timeFrom = LocalDateTime.now().minusMinutes(config.getCheckInterval());
            List<ApiResponse> responses = apiResponseMapper.findByPageWithConditions(1, 1000,
                    task.getId(), timeFrom.toString(), LocalDateTime.now().toString());

            if (responses.isEmpty()) {
                return; // 没有执行记录，不触发警报
            }

            // 计算失败率：网络/超时错误（ERROR）、HTTP 状态码 >= 400、断言失败均视为失败
            int totalCount = responses.size();
            long failureCount = responses.stream()
                    .filter(this::isFailureResponse)
                    .count();

            double rawFailureRate = totalCount > 0 ? failureCount * 100.0 / totalCount : 0;
            int failureRate = (int) Math.round(rawFailureRate);

            // 检查是否超过阈值
            if (totalCount > 0 && rawFailureRate >= config.getFailureRateThreshold()) {
                // 触发警报
                triggerAlert(config, task, failureRate, (int) failureCount, totalCount);
            }
        } catch (Exception e) {
            log.error("检查任务失败率失败", e);
        }
    }

    /**
     * 单次执行是否失败：网络/超时错误、HTTP 4xx/5xx、断言未通过，任一满足即视为失败。
     */
    public boolean isFailureResponse(ApiResponse response) {
        if (response == null) {
            return false;
        }
        if ("ERROR".equalsIgnoreCase(response.getStatus())) {
            return true;
        }
        if (response.getResponseCode() != null && response.getResponseCode() >= 400) {
            return true;
        }
        return Boolean.FALSE.equals(response.getAllAssertionsPassed());
    }

    private void triggerAlert(AlertConfig config, ApiTask task, int failureRate, int failureCount, int totalCount) {
        try {
            // 构建警报消息
            String alertMessage = String.format(
                    "任务 [%s] 在过去%d分钟内的失败率为 %d%% (%d/%d)，达到或超过阈值 %d%%",
                    task.getTaskName(), config.getCheckInterval(), failureRate, failureCount, totalCount, config.getFailureRateThreshold()
            );

            // 准备请求体
            String requestBody = config.getBody();
            if (requestBody != null && !requestBody.isEmpty()) {
                // 替换变量
                requestBody = requestBody
                        .replace("${taskId}", task.getId())
                        .replace("${taskName}", task.getTaskName())
                        .replace("${failureRate}", failureRate + "%")
                        .replace("${failureCount}", String.valueOf(failureCount))
                        .replace("${totalCount}", String.valueOf(totalCount))
                        .replace("${threshold}", String.valueOf(config.getFailureRateThreshold()))
                        .replace("${checkInterval}", String.valueOf(config.getCheckInterval()))
                        .replace("${failureRateValue}", String.valueOf(failureRate));
            }
            
            // 准备API URL，支持变量替换
            String apiUrl = config.getApiUrl();
            if (apiUrl != null && !apiUrl.isEmpty()) {
                apiUrl = apiUrl
                        .replace("${taskId}", task.getId())
                        .replace("${taskName}", task.getTaskName())
                        .replace("${failureRate}", failureRate + "%")
                        .replace("${failureCount}", String.valueOf(failureCount))
                        .replace("${totalCount}", String.valueOf(totalCount))
                        .replace("${threshold}", String.valueOf(config.getFailureRateThreshold()))
                        .replace("${checkInterval}", String.valueOf(config.getCheckInterval()))
                        .replace("${failureRateValue}", String.valueOf(failureRate));
            }

            // 解析请求头
            Map<String, String> headers = new HashMap<>();
            String configHeaders = config.getHeaders();
            if (configHeaders != null && !configHeaders.isEmpty()) {
                headers = parseHeaders(configHeaders);
            }
            
            // 解析参数
            Map<String, String> params = new HashMap<>();
            // 这里暂时没有参数需要解析，如果需要可以从config中添加参数配置

            // 发送HTTP请求
            String responseStr;
            try {
                responseStr = HttpUtil.request(apiUrl, config.getHttpMethod(), headers, params, requestBody, "application/json");
            } catch (Exception e) {
                log.error("发送警报请求失败", e);
                responseStr = "请求失败: " + e.getMessage();
            }

            // 记录警报
            AlertRecord alertRecord = new AlertRecord();
            alertRecord.setId(UUID.randomUUID().toString());
            alertRecord.setTaskId(task.getId());
            alertRecord.setTaskName(task.getTaskName());
            alertRecord.setFailureRate(failureRate);
            alertRecord.setFailureCount(failureCount);
            alertRecord.setTotalCount(totalCount);
            alertRecord.setAlertMessage(alertMessage);
            alertRecord.setApiUrl(apiUrl);
            alertRecord.setResponse(responseStr);
            alertRecord.setAlertTime(LocalDateTime.now());
            alertRecord.setCreateTime(LocalDateTime.now());

            alertRecordMapper.insert(alertRecord);

            log.info("警报已触发: {}", alertMessage);
        } catch (Exception e) {
            log.error("触发警报失败", e);
        }
    }

    /**
     * 使用 fastjson2 解析请求头 JSON，正确处理值中的逗号、冒号、转义字符等。
     */
    private Map<String, String> parseHeaders(String json) {
        Map<String, String> map = new LinkedHashMap<>();
        try {
            if (json == null || json.trim().isEmpty()) {
                return map;
            }
            JSONObject object = JSON.parseObject(json);
            if (object != null) {
                for (Map.Entry<String, Object> entry : object.entrySet()) {
                    if (entry.getKey() != null && entry.getValue() != null) {
                        map.put(entry.getKey(), String.valueOf(entry.getValue()));
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析JSON失败: {}", json, e);
        }
        return map;
    }

    @Override
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void cleanOldAlertRecords() {
        try {
            // 删除30天前的警报记录
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
            alertRecordMapper.deleteBeforeTime(thirtyDaysAgo);
            log.info("已清理30天前的警报记录");
        } catch (Exception e) {
            log.error("清理旧警报记录失败", e);
        }
    }

    @Override
    public List<AlertRecord> getAlertRecordsByTaskId(String taskId) {
        return alertRecordMapper.selectByTaskId(taskId);
    }
    
    @Override
    public List<AlertRecord> getAllAlertRecords(String taskName) {
        return alertRecordMapper.selectAllWithFilters(taskName);
    }
    
    @Override
    public List<AlertRecord> getAlertRecordsByPage(int page, int size, String taskName) {
        int offset = (page - 1) * size;
        return alertRecordMapper.selectByPageWithConditions(offset, size, taskName);
    }
    
    @Override
    public int countAlertRecords(String taskName) {
        return alertRecordMapper.countWithConditions(taskName);
    }
}
