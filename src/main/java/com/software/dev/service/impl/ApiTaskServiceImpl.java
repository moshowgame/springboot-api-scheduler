package com.software.dev.service.impl;

import com.software.dev.entity.ApiTask;
import com.software.dev.entity.ApiAssertion;
import com.software.dev.mapper.ApiTaskMapper;
import com.software.dev.service.ApiAssertionService;
import com.software.dev.service.ApiTaskService;
import com.software.dev.service.TaskSchedulerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class ApiTaskServiceImpl implements ApiTaskService {

    @Autowired
    private ApiTaskMapper apiTaskMapper;
    
    @Autowired
    private TaskSchedulerService taskSchedulerService;

    @Autowired
    private ApiAssertionService apiAssertionService;

    @Override
    public List<ApiTask> findAll() {
        return apiTaskMapper.findAll();
    }

    @Override
    public ApiTask findById(String id) {
        return apiTaskMapper.findById(id);
    }

    @Override
    @Transactional
    public int save(ApiTask apiTask) {
        apiTask.setId(UUID.randomUUID().toString());
        apiTask.setStatus("PAUSED");
        // 警报开关默认关闭，避免 Boolean 为 null（数据库无默认值，页面按 null 判断会取反失败）
        if (apiTask.getAlertEnabled() == null) {
            apiTask.setAlertEnabled(false);
        }
        return apiTaskMapper.insert(apiTask);
    }

    @Override
    @Transactional
    public int update(ApiTask apiTask) {
        return apiTaskMapper.update(apiTask);
    }

    @Override
    @Transactional
    public int deleteById(String id) {
        taskSchedulerService.removeTask(id);
        return apiTaskMapper.deleteById(id);
    }

    @Override
    public List<ApiTask> findByStatus(String status) {
        return apiTaskMapper.findByStatus(status);
    }

    @Override
    @Transactional
    public void startTask(String id) {
        ApiTask task = apiTaskMapper.findById(id);
        if (task != null) {
            task.setStatus("RUNNING");
            apiTaskMapper.update(task);
            taskSchedulerService.scheduleTask(task);
        }
    }

    @Override
    @Transactional
    public void pauseTask(String id) {
        ApiTask task = apiTaskMapper.findById(id);
        if (task != null) {
            task.setStatus("PAUSED");
            apiTaskMapper.update(task);
            taskSchedulerService.removeTask(id);
        }
    }

    @Override
    public void executeTask(String id) {
        ApiTask task = apiTaskMapper.findById(id);
        if (task != null) {
            taskSchedulerService.executeTaskNow(task);
        }
    }

    @Override
    @Transactional
    public String duplicateTask(String id) {
        ApiTask original = apiTaskMapper.findById(id);
        if (original == null) {
            return null;
        }
        Set<String> existingNames = new HashSet<>();
        for (ApiTask t : apiTaskMapper.findAll()) {
            if (t.getTaskName() != null) {
                existingNames.add(t.getTaskName());
            }
        }
        ApiTask copy = new ApiTask();
        copy.setTaskName(copyName(original.getTaskName(), existingNames));
        copy.setUrl(original.getUrl());
        copy.setMethod(original.getMethod());
        copy.setTimeout(original.getTimeout());
        copy.setHeaders(original.getHeaders());
        copy.setParameters(original.getParameters());
        copy.setCronExpression(original.getCronExpression());
        copy.setDescription(original.getDescription());
        copy.setAssertions(original.getAssertions());
        copy.setTriggerType(original.getTriggerType());
        // 副本默认暂停、不启用警报、不继承下游触发关系，避免复制后意外调度或改变任务链
        copy.setStatus("PAUSED");
        copy.setAlertEnabled(false);
        copy.setNextTaskId(null);
        copy.setTriggerCondition("ALWAYS");
        save(copy);

        // 同步复制断言配置
        for (ApiAssertion assertion : apiAssertionService.findByTaskId(id)) {
            ApiAssertion assertionCopy = new ApiAssertion();
            assertionCopy.setTaskId(copy.getId());
            assertionCopy.setAssertionType(assertion.getAssertionType());
            assertionCopy.setExpectedValue(assertion.getExpectedValue());
            assertionCopy.setSortOrder(assertion.getSortOrder());
            apiAssertionService.saveOrUpdate(assertionCopy);
        }
        return copy.getId();
    }

    private String copyName(String originalName, Set<String> existingNames) {
        String base = (originalName == null || originalName.isBlank()) ? "未命名任务" : originalName.trim();
        if (base.length() > 240) {
            base = base.substring(0, 240);
        }
        String candidate = base + " (副本)";
        int index = 2;
        while (existingNames.contains(candidate) && index < 1000) {
            candidate = base + " (副本 " + index + ")";
            index++;
        }
        if (candidate.length() > 255) {
            candidate = candidate.substring(0, 255);
        }
        return candidate;
    }
}
