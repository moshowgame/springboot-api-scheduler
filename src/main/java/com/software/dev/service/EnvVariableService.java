package com.software.dev.service;

import com.software.dev.entity.EnvVariable;

import java.util.List;
import java.util.Map;

/**
 * 环境变量服务：值加密存储、页面掩码展示、执行期占位符解析。
 */
public interface EnvVariableService {

    /** 查询全部变量（varValue 为掩码，绝不返回密文/明文） */
    List<EnvVariable> findAllMasked();

    /** 按 id 查询（varValue 为掩码），供编辑表单使用 */
    EnvVariable findMaskedById(String id);

    /**
     * 保存（新建或更新）。编辑时 varValue 留空表示保持原值不变。
     *
     * @throws IllegalArgumentException 校验失败
     */
    boolean save(EnvVariable variable);

    boolean deleteById(String id);

    boolean setEnabled(String id, boolean enabled);

    /** 解密所有启用的变量，返回 变量名 -> 明文值 */
    Map<String, String> resolveEnabledValues();

    /** 使用当前启用的变量解析模板中的 ${KEY} 占位符 */
    String resolve(String template);
}
