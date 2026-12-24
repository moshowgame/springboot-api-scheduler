package com.software.dev.service.impl;

import com.alibaba.fastjson2.JSON;
import com.software.dev.entity.ApiAssertion;
import com.software.dev.entity.ApiResponse;
import com.software.dev.entity.ApiTask;
import com.software.dev.mapper.ApiTaskMapper;
import com.software.dev.service.ApiAssertionService;
import com.software.dev.service.ApiResponseService;
import com.software.dev.service.EnvVariableService;
import com.software.dev.service.TaskSchedulerService;
import com.software.dev.util.EnvTemplateResolver;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Service
public class TaskSchedulerServiceImpl implements TaskSchedulerService {

    @Autowired
    private TaskScheduler taskScheduler;
    
    @Autowired
    private ApiTaskMapper apiTaskMapper;
    
    @Autowired
    private ApiResponseService apiResponseService;
    
    @Autowired
    private ApiAssertionService apiAssertionService;

    @Autowired
    private EnvVariableService envVariableService;
    
    private final OkHttpClient httpClient;
    private final Map<String, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();

    /**
     * 创建一个不验证证书的HttpClient
     * @author Moshow
     */
    public TaskSchedulerServiceImpl() {
        final TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                        //nothing to verify
                    }

                    @Override
                    public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                        //nothing to verify
                    }

                    @Override
                    public X509Certificate[] getAcceptedIssuers() {
                        return new X509Certificate[]{};
                    }
                }
        };
        SSLContext sslContext = null;
        {
            try {
                sslContext = SSLContext.getInstance("SSL");
                sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();
        OkHttpClient.Builder builder = new OkHttpClient.Builder();

        builder.sslSocketFactory(sslSocketFactory, (X509TrustManager) trustAllCerts[0]);
        builder.hostnameVerifier((hostname, session) -> true);

        this.httpClient = builder
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void scheduleTask(ApiTask task) {
        // 触发类型互斥：被链式调用的任务不参与 Cron 调度，仅由上游任务触发或手动执行
        if (task.isChainTriggered()) {
            log.info("Task {} is CHAIN triggered, skip cron scheduling", task.getTaskName());
            return;
        }
        try {
            CronTrigger cronTrigger = new CronTrigger(task.getCronExpression());
            ScheduledFuture<?> scheduledFuture = taskScheduler.schedule(
                () -> executeTask(task),
                cronTrigger
            );
            scheduledTasks.put(task.getId(), scheduledFuture);
            log.info("Task scheduled: {} with cron: {}", task.getTaskName(), task.getCronExpression());
        } catch (Exception e) {
            log.error("Failed to schedule task: {}", task.getTaskName(), e);
        }
    }

    @Override
    public void removeTask(String taskId) {
        ScheduledFuture<?> scheduledFuture = scheduledTasks.remove(taskId);
        if (scheduledFuture != null) {
            scheduledFuture.cancel(false);
            log.info("Task removed: {}", taskId);
        }
    }

    @Override
    public void executeTaskNow(ApiTask task) {
        executeTask(task);
    }

    @Override
    public void loadAllTasks() {
        var tasks = apiTaskMapper.findByStatus("RUNNING");
        for (ApiTask task : tasks) {
            scheduleTask(task);
        }
        log.info("Loaded {} running tasks", tasks.size());
    }

    /**
     * 构建带参数的URL
     * @param baseUrl 基础URL
     * @param params 参数Map
     * @return 带参数的完整URL
     */
    private String buildUrlWithParams(String baseUrl, Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return baseUrl;
        }

        StringBuilder urlBuilder = new StringBuilder(baseUrl);
        boolean hasQuery = baseUrl.contains("?");
        for (Map.Entry<String, String> entry : params.entrySet()) {
            try {
                String key = URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8.name());
                String value = URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8.name());
                if (!hasQuery) {
                    urlBuilder.append("?");
                    hasQuery = true;
                } else {
                    urlBuilder.append("&");
                }
                urlBuilder.append(key).append("=").append(value);
            } catch (Exception e) {
                log.warn("Failed to encode URL parameter: {}={}", entry.getKey(), entry.getValue(), e);
            }
        }
        return urlBuilder.toString();
    }

    private void executeTask(ApiTask task) {
        executeTask(task, new java.util.LinkedHashSet<>());
    }

    /**
     * 执行任务。
     * @param chain 当前链式调用栈中已执行过的任务 id，用于防止任务链成环（A→B→A）导致无限递归
     */
    private void executeTask(ApiTask task, java.util.Set<String> chain) {
        log.info("Executing task: {}", task.getTaskName());
        chain.add(task.getId());

        ApiResponse response = new ApiResponse();
        response.setTaskId(task.getId());
        response.setRequestUrl(task.getUrl());
        response.setRequestMethod(task.getMethod());
        response.setRequestHeaders(task.getHeaders());
        response.setRequestParams(task.getParameters());
        response.setExecuteTime(LocalDateTime.now());
        
        long startTime = System.currentTimeMillis();
        
        try {
            // 解析环境变量占位符（${KEY}）：仅用于真正发出的请求，日志中仍保存未解析的原始模板，避免密钥泄漏
            Map<String, String> envVariables = envVariableService.resolveEnabledValues();
            String resolvedUrl = EnvTemplateResolver.resolve(task.getUrl(), envVariables);
            String resolvedHeaders = EnvTemplateResolver.resolve(task.getHeaders(), envVariables);
            String resolvedParameters = EnvTemplateResolver.resolve(task.getParameters(), envVariables);
            // 引用了未定义/已停用的环境变量时直接失败并给出明确提示，避免把占位符原样发给上游
            java.util.LinkedHashSet<String> missingVariables = new java.util.LinkedHashSet<>();
            missingVariables.addAll(EnvTemplateResolver.findUnresolved(task.getUrl(), envVariables));
            missingVariables.addAll(EnvTemplateResolver.findUnresolved(task.getHeaders(), envVariables));
            missingVariables.addAll(EnvTemplateResolver.findUnresolved(task.getParameters(), envVariables));
            if (!missingVariables.isEmpty()) {
                throw new IllegalArgumentException("存在未定义或已停用的环境变量: " + String.join(", ", missingVariables));
            }

            // 解析参数
            Map<String, String> params = null;
            if (resolvedParameters != null && !resolvedParameters.isEmpty()) {
                try {
                    params = JSON.parseObject(resolvedParameters, Map.class);
                } catch (Exception e) {
                    log.warn("Failed to parse parameters for task: {}", task.getTaskName(), e);
                }
            }
            
            // 构建带参数的URL（仅对GET请求）
            String requestUrl = resolvedUrl;
            if ("GET".equalsIgnoreCase(task.getMethod()) && params != null && !params.isEmpty()) {
                requestUrl = buildUrlWithParams(resolvedUrl, params);
            }
            
            Request.Builder requestBuilder = new Request.Builder().url(requestUrl);
            
            // Set method：请求体统一取 parameters 字段（JSON），与任务表单提供的 GET/POST/PUT/DELETE/PATCH 对齐
            String method = task.getMethod().toUpperCase();
            String requestBody = resolvedParameters;
            MediaType jsonType = MediaType.parse("application/json; charset=utf-8");
            switch (method) {
                case "GET":
                    requestBuilder.get();
                    break;
                case "HEAD":
                    requestBuilder.head();
                    break;
                case "DELETE":
                    // DELETE 允许携带请求体（部分接口需要），为空时发标准无体 DELETE
                    if (requestBody != null && !requestBody.isEmpty()) {
                        requestBuilder.method("DELETE", RequestBody.create(requestBody, jsonType));
                    } else {
                        requestBuilder.delete();
                    }
                    break;
                case "POST":
                case "PUT":
                case "PATCH":
                    requestBuilder.method(method, RequestBody.create(requestBody != null ? requestBody : "", jsonType));
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported HTTP method: " + task.getMethod());
            }
            
            // Set headers
            if (resolvedHeaders != null && !resolvedHeaders.isEmpty()) {
                try {
                    Map<String, String> headers = JSON.parseObject(resolvedHeaders, Map.class);
                    for (Map.Entry<String, String> entry : headers.entrySet()) {
                        requestBuilder.addHeader(entry.getKey(), entry.getValue());
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse headers for task: {}", task.getTaskName(), e);
                }
            }
            
            // Set timeout：任务超时单位为毫秒。callTimeout 覆盖整个调用周期（DNS+连接+写入+读取），
            // 通过 newBuilder() 派生一次性 client，与原 client 共享连接池和线程池，开销可忽略
            int timeout = task.getTimeout() != null ? task.getTimeout() : 30000;
            OkHttpClient callClient = httpClient.newBuilder()
                    .callTimeout(timeout, java.util.concurrent.TimeUnit.MILLISECONDS)
                    .build();

            Request request = requestBuilder.build();

            try (Response httpResponse = callClient.newCall(request).execute()) {
                long endTime = System.currentTimeMillis();
                response.setResponseTime(endTime - startTime);
                response.setResponseCode(httpResponse.code());
                response.setResponseBody(httpResponse.body() != null ? httpResponse.body().string() : "");
                response.setStatus("SUCCESS");
            }
            
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            response.setResponseTime(endTime - startTime);
            response.setStatus("ERROR");
            response.setErrorMessage(e.getMessage());
            log.error("Task execution failed: {}", task.getTaskName(), e);
        }
        
        // 执行断言
        try {
            List<ApiAssertion> assertionResults = apiAssertionService.executeAssertions(
                task.getId(), 
                response.getResponseBody(), 
                response.getResponseCode()
            );
            
            if (!assertionResults.isEmpty()) {

                // 汇总断言结果
                boolean allPassed = assertionResults.stream().allMatch(ApiAssertion::getPassed);
                response.setAllAssertionsPassed(allPassed);
                
                StringBuilder resultSummary = new StringBuilder();
                resultSummary.append("断言总数: ").append(assertionResults.size());
                resultSummary.append(", 通过: ").append(assertionResults.stream().mapToInt(a -> a.getPassed() ? 1 : 0).sum());
                resultSummary.append(", 失败: ").append(assertionResults.stream().mapToInt(a -> !a.getPassed() ? 1 : 0).sum());
                
                if (!allPassed) {
                    resultSummary.append(" | 失败原因: ");
                    assertionResults.stream()
                        .filter(a -> !a.getPassed() && a.getErrorMessage() != null)
                        .findFirst()
                        .ifPresent(a -> resultSummary.append(a.getErrorMessage()));
                }
                
                response.setAssertionResult(resultSummary.toString());
                
                log.info("断言执行完成 - 任务: {}, 结果: {}", task.getTaskName(), resultSummary.toString());
            }
        } catch (Exception e) {
            log.error("断言执行异常 - 任务: {}", task.getTaskName(), e);
            response.setAssertionResult("断言执行异常: " + e.getMessage());
            response.setAllAssertionsPassed(false);
        }
        
        apiResponseService.save(response);
        log.info("Task execution completed: {} - Status: {} - Assertions: {}",
            task.getTaskName(), response.getStatus(), response.getAssertionResult());

        triggerNextTask(task, response, chain);
    }

    /**
     * 链式触发：按本任务配置的条件判断是否触发下游任务。
     * 条件语义：
     *  - ALWAYS: HTTP 调用完成即触发（无论成败）
     *  - ASSERTION_PASS: 执行成功（SUCCESS）且断言全部通过（未配置断言视为通过）
     *  - ASSERTION_FAIL: 断言未全部通过（含断言执行异常；未配置断言时永不触发）
     */
    private void triggerNextTask(ApiTask task, ApiResponse response, java.util.Set<String> chain) {
        String nextTaskId = task.getNextTaskId();
        if (nextTaskId == null || nextTaskId.isEmpty()) {
            return;
        }
        boolean pass = !"ERROR".equals(response.getStatus())
                && !Boolean.FALSE.equals(response.getAllAssertionsPassed());
        boolean fail = Boolean.FALSE.equals(response.getAllAssertionsPassed());

        String condition = task.getTriggerCondition() == null ? "ALWAYS" : task.getTriggerCondition();
        boolean shouldTrigger = switch (condition) {
            case "ASSERTION_PASS" -> pass;
            case "ASSERTION_FAIL" -> fail;
            default -> true;
        };
        if (!shouldTrigger) {
            log.info("任务链条件未满足，跳过触发下游 - 任务: {}, 条件: {}", task.getTaskName(), condition);
            return;
        }

        ApiTask next = apiTaskMapper.findById(nextTaskId);
        if (next == null) {
            log.warn("下游任务不存在，链式触发中止 - 任务: {}, nextTaskId: {}", task.getTaskName(), nextTaskId);
            return;
        }
        if (chain.contains(nextTaskId)) {
            log.warn("检测到任务链成环（{} -> {}），跳过触发以防止无限循环", task.getTaskName(), next.getTaskName());
            return;
        }

        log.info("链式触发下游任务: {} -[{}]-> {}", task.getTaskName(), condition, next.getTaskName());
        // 拷贝链路集合后异步执行，避免并发修改
        java.util.Set<String> nextChain = new java.util.LinkedHashSet<>(chain);
        taskScheduler.schedule(() -> executeTask(next, nextChain), java.time.Instant.now());
    }
}
