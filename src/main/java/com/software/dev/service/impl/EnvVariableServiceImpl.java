package com.software.dev.service.impl;

import com.software.dev.entity.EnvVariable;
import com.software.dev.mapper.EnvVariableMapper;
import com.software.dev.service.EnvVariableService;
import com.software.dev.util.EnvTemplateResolver;
import lombok.extern.slf4j.Slf4j;
import org.jasypt.encryption.StringEncryptor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Slf4j
@Service
public class EnvVariableServiceImpl implements EnvVariableService {

    /** 页面/日志中用于代替真实值的掩码 */
    public static final String MASK = "••••••••";

    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    private final EnvVariableMapper envVariableMapper;
    private final StringEncryptor encryptor;

    public EnvVariableServiceImpl(EnvVariableMapper envVariableMapper,
                                  @Qualifier("envStringEncryptor") StringEncryptor encryptor) {
        this.envVariableMapper = envVariableMapper;
        this.encryptor = encryptor;
    }

    @Override
    public List<EnvVariable> findAllMasked() {
        List<EnvVariable> result = new ArrayList<>();
        for (EnvVariable variable : envVariableMapper.selectAll()) {
            result.add(mask(variable));
        }
        return result;
    }

    @Override
    public EnvVariable findMaskedById(String id) {
        EnvVariable variable = envVariableMapper.selectById(id);
        return variable == null ? null : mask(variable);
    }

    @Override
    @Transactional
    public boolean save(EnvVariable variable) {
        if (variable == null) {
            throw new IllegalArgumentException("环境变量不能为空");
        }
        String key = variable.getVarKey() == null ? "" : variable.getVarKey().trim();
        if (!KEY_PATTERN.matcher(key).matches() || key.length() > 100) {
            throw new IllegalArgumentException("变量名只能包含字母、数字、下划线，不能以数字开头，且长度不超过 100");
        }
        variable.setVarKey(key);

        String description = variable.getDescription() == null ? null : variable.getDescription().trim();
        if (description != null && description.length() > 500) {
            throw new IllegalArgumentException("描述长度不能超过 500 个字符");
        }
        variable.setDescription(description == null || description.isEmpty() ? null : description);

        String id = variable.getId();
        EnvVariable existing = null;
        if (id != null && !id.isBlank()) {
            existing = envVariableMapper.selectById(id);
            if (existing == null) {
                throw new IllegalArgumentException("环境变量不存在或已被删除");
            }
        }
        EnvVariable sameKey = envVariableMapper.selectByKey(key);
        if (sameKey != null && (existing == null || !sameKey.getId().equals(existing.getId()))) {
            throw new IllegalArgumentException("变量名「" + key + "」已存在");
        }

        String plainValue = variable.getVarValue();
        if (plainValue != null && !plainValue.isEmpty()) {
            // 变量值不做 trim，保留用户输入的空格等字符
            variable.setVarValue(encryptor.encrypt(plainValue));
        } else if (existing != null) {
            // 编辑时留空 = 保持原密文不变
            variable.setVarValue(existing.getVarValue());
        } else {
            throw new IllegalArgumentException("变量值不能为空");
        }

        if (variable.getEnabled() == null) {
            variable.setEnabled(true);
        }

        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            variable.setId(existing.getId());
            variable.setCreateTime(existing.getCreateTime());
            variable.setUpdateTime(now);
            envVariableMapper.update(variable);
        } else {
            variable.setId(UUID.randomUUID().toString());
            variable.setCreateTime(now);
            variable.setUpdateTime(now);
            envVariableMapper.insert(variable);
        }
        return true;
    }

    @Override
    @Transactional
    public boolean deleteById(String id) {
        return envVariableMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional
    public boolean setEnabled(String id, boolean enabled) {
        return envVariableMapper.updateEnabled(id, enabled) > 0;
    }

    @Override
    public Map<String, String> resolveEnabledValues() {
        Map<String, String> values = new LinkedHashMap<>();
        for (EnvVariable variable : envVariableMapper.selectAllEnabled()) {
            try {
                String plain = encryptor.decrypt(variable.getVarValue());
                values.put(variable.getVarKey(), plain);
            } catch (Exception e) {
                // 不打印密文/明文，避免敏感信息进入日志
                log.warn("环境变量 [{}] 解密失败，已跳过（请检查 jasypt 加密配置）", variable.getVarKey());
            }
        }
        return values;
    }

    @Override
    public String resolve(String template) {
        return EnvTemplateResolver.resolve(template, resolveEnabledValues());
    }

    private EnvVariable mask(EnvVariable source) {
        EnvVariable view = new EnvVariable();
        view.setId(source.getId());
        view.setVarKey(source.getVarKey());
        view.setVarValue(source.getVarValue() == null || source.getVarValue().isEmpty() ? "" : MASK);
        view.setDescription(source.getDescription());
        view.setEnabled(source.getEnabled());
        view.setCreateTime(source.getCreateTime());
        view.setUpdateTime(source.getUpdateTime());
        return view;
    }
}
