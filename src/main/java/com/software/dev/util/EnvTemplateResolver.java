package com.software.dev.util;

import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 环境变量占位符解析：把模板中的 {@code ${KEY}} 替换为变量值。
 * 仅匹配合法变量名（字母/数字/下划线，且不以数字开头）；未定义的占位符原样保留。
 */
public final class EnvTemplateResolver {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Za-z_][A-Za-z0-9_]*)}");

    private EnvTemplateResolver() {
    }

    public static String resolve(String template, Map<String, String> variables) {
        if (template == null || template.isEmpty() || variables == null || variables.isEmpty()) {
            return template;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            if (variables.containsKey(key)) {
                String value = variables.get(key);
                // quoteReplacement 处理变量值中的 $ 与 \，避免被当作正则替换语法
                matcher.appendReplacement(result, Matcher.quoteReplacement(value == null ? "" : value));
            } else {
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * 找出模板中未定义（或变量已停用）的占位符变量名，按出现顺序去重返回。
     */
    public static List<String> findUnresolved(String template, Map<String, String> variables) {
        List<String> missing = new ArrayList<>();
        if (template == null || template.isEmpty()) {
            return missing;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            String key = matcher.group(1);
            if ((variables == null || !variables.containsKey(key)) && !missing.contains(key)) {
                missing.add(key);
            }
        }
        return missing;
    }
}
