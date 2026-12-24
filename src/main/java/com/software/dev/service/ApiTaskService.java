package com.software.dev.service;

import com.software.dev.entity.ApiTask;
import java.util.List;

public interface ApiTaskService {
    List<ApiTask> findAll();
    
    ApiTask findById(String id);
    
    int save(ApiTask apiTask);
    
    int update(ApiTask apiTask);
    
    int deleteById(String id);
    
    List<ApiTask> findByStatus(String status);
    
    void startTask(String id);
    
    void pauseTask(String id);
    
    void executeTask(String id);

    /**
     * 复制任务配置生成一个已暂停的副本（含断言），返回新任务 id；原任务不存在时返回 null。
     */
    String duplicateTask(String id);
}
