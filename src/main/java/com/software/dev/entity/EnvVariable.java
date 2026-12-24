package com.software.dev.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 环境变量（任务模板变量）。
 * <p>
 * 数据库中的 {@code varValue} 为 jasypt 加密后的密文；页面列表只展示掩码值，
 * 执行任务时在服务端解密并替换 URL / 请求头 / 请求体中的 {@code ${变量名}}。
 */
@Data
public class EnvVariable {
    private String id;
    private String varKey;
    /** 加密后的密文；仅服务端内部使用，页面渲染前会被替换为掩码 */
    private String varValue;
    private String description;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
