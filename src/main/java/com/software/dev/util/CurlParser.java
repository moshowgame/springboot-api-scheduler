package com.software.dev.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.software.dev.entity.ApiTask;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 将常见 curl 命令解析为任务配置（方法、URL、请求头、请求体/参数、超时）。
 * <p>
 * 支持：单/双引号、$'...'、反斜杠与 Windows cmd 续行、-X/--request、-H/--header、
 * -d/--data 系列、--json、-G/--get、-u/--user、-b/--cookie、-A/--user-agent、-e/--referer、
 * -m/--max-time、--url 等；不支持 -F/--form 与从文件读取请求体。
 */
public final class CurlParser {

    private static final Set<String> SUPPORTED_METHODS = Set.of("GET", "HEAD", "POST", "PUT", "DELETE", "PATCH");

    private static final Set<String> SHORT_ARG_OPTIONS = Set.of("X", "H", "d", "u", "b", "A", "e", "m", "o", "w", "D", "x", "U", "T", "F", "K");

    private static final Set<String> SHORT_FLAGS = Set.of("s", "S", "k", "L", "l", "i", "v", "f", "g", "G", "I", "N", "O", "4", "6");

    private static final Set<String> IGNORED_LONG_OPTIONS = Set.of(
            "location", "insecure", "compressed", "silent", "show-error", "verbose", "include", "fail", "fail-with-body",
            "globoff", "http1.0", "http1.1", "http2", "http2-prior-knowledge", "no-keepalive", "no-buffer", "raw",
            "path-as-is", "post301", "post302", "post303", "remote-name", "create-dirs", "tlsv1.2", "tlsv1.3"
    );

    private static final Set<String> IGNORED_LONG_OPTIONS_WITH_VALUE = Set.of(
            "connect-timeout", "output", "write-out", "dump-header", "proxy", "proxy-user", "resolve", "cacert", "cert",
            "key", "retry", "retry-delay", "retry-max-time", "interface", "limit-rate", "max-redirs"
    );

    private CurlParser() {
    }

    public static ApiTask parse(String command) {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("请粘贴 cURL 命令");
        }
        String normalized = command
                .replace("\\\r\n", " ").replace("\\\n", " ")
                .replace("\\\r", " ").replace("\\\r", " ")
                .replace("^\r\n", " ").replace("^\n", " ")
                .replace("`\r\n", " ").replace("`\n", " ");
        List<String> tokens = tokenize(normalized);
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("请粘贴 cURL 命令");
        }

        int index = 0;
        String first = tokens.get(0);
        String lowerFirst = first.toLowerCase(Locale.ROOT);
        if ("curl".equals(lowerFirst) || lowerFirst.endsWith("curl.exe") || lowerFirst.endsWith("/curl") || lowerFirst.endsWith("\\curl")) {
            index = 1;
        }

        Map<String, String> headers = new LinkedHashMap<>();
        List<String> dataParts = new ArrayList<>();
        List<String> urls = new ArrayList<>();
        String methodOption = null;
        String basicAuth = null;
        boolean getFlag = false;
        boolean headFlag = false;
        boolean jsonFlag = false;
        boolean endOfOptions = false;
        Double maxTimeSeconds = null;

        for (; index < tokens.size(); index++) {
            String token = tokens.get(index);
            if (!endOfOptions && "--".equals(token)) {
                endOfOptions = true;
                continue;
            }
            if (endOfOptions || !token.startsWith("-") || "-".equals(token)) {
                urls.add(token);
                continue;
            }

            String name = token;
            String value = null;
            int equals = token.indexOf('=');
            if (token.startsWith("--") && equals > 0) {
                name = token.substring(0, equals);
                value = token.substring(equals + 1);
            } else if (!token.startsWith("--") && token.length() > 2) {
                char shortName = token.charAt(1);
                if (SHORT_ARG_OPTIONS.contains(String.valueOf(shortName))) {
                    name = token.substring(0, 2);
                    value = token.substring(2);
                } else if (isShortFlagCluster(token)) {
                    // 例如 -sS / -kL：全部为无参短选项，直接忽略
                    continue;
                }
            }

            if (name.startsWith("--")) {
                String longName = name.substring(2);
                if (IGNORED_LONG_OPTIONS.contains(longName)) {
                    continue;
                }
                if (IGNORED_LONG_OPTIONS_WITH_VALUE.contains(longName)) {
                    if (value == null) {
                        index = requireNextIndex(tokens, index, name);
                    }
                    continue;
                }
                switch (longName) {
                    case "url" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        urls.add(value);
                    }
                    case "request" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        methodOption = value;
                    }
                    case "header" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        addHeader(headers, value);
                    }
                    case "data", "data-raw", "data-binary", "data-ascii" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        dataParts.add(value);
                    }
                    case "data-urlencode" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        dataParts.add(urlEncodeDataArg(value));
                    }
                    case "json" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        jsonFlag = true;
                        dataParts.add(value);
                    }
                    case "get" -> getFlag = true;
                    case "head" -> headFlag = true;
                    case "user" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        basicAuth = value;
                    }
                    case "cookie" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        headers.merge("Cookie", value, (oldValue, newValue) -> oldValue + "; " + newValue);
                    }
                    case "user-agent" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        headers.put("User-Agent", value);
                    }
                    case "referer" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        headers.put("Referer", value);
                    }
                    case "max-time" -> {
                        value = requireValue(tokens, index, name, value);
                        index = consumeIndex(index, value, tokens, name, token);
                        maxTimeSeconds = parseMaxTime(value);
                    }
                    case "form", "form-string", "upload-file", "config", "proxy-header" -> throw new IllegalArgumentException(
                            "暂不支持 cURL 参数 --" + longName + "（当前任务仅支持 JSON/文本请求体）");
                    default -> throw new IllegalArgumentException("暂不支持 cURL 参数: " + name);
                }
                continue;
            }

            // 短选项
            if (name.length() != 2) {
                throw new IllegalArgumentException("暂不支持 cURL 参数: " + token);
            }
            switch (name) {
                case "-X" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    methodOption = value;
                }
                case "-H" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    addHeader(headers, value);
                }
                case "-d" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    dataParts.add(value);
                }
                case "-u" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    basicAuth = value;
                }
                case "-b" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    headers.merge("Cookie", value, (oldValue, newValue) -> oldValue + "; " + newValue);
                }
                case "-A" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    headers.put("User-Agent", value);
                }
                case "-e" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    headers.put("Referer", value);
                }
                case "-m" -> {
                    value = requireValue(tokens, index, name, value);
                    index = consumeIndex(index, value, tokens, name, token);
                    maxTimeSeconds = parseMaxTime(value);
                }
                case "-G" -> getFlag = true;
                case "-I" -> headFlag = true;
                case "-o", "-w", "-D", "-x", "-U" -> {
                    if (value == null) {
                        index = requireNextIndex(tokens, index, name);
                    }
                }
                case "-T", "-F", "-K" -> throw new IllegalArgumentException(
                        "暂不支持 cURL 参数 " + name + "（当前任务仅支持 JSON/文本请求体）");
                case "-s", "-S", "-k", "-L", "-l", "-i", "-v", "-f", "-g", "-N", "-O", "-4", "-6" -> {
                    // 无参开关，忽略
                }
                default -> throw new IllegalArgumentException("暂不支持 cURL 参数: " + name);
            }
        }

        if (urls.isEmpty()) {
            throw new IllegalArgumentException("cURL 命令中未找到请求地址");
        }
        if (urls.size() > 1) {
            throw new IllegalArgumentException("一次只能导入一个请求地址");
        }

        String data = dataParts.isEmpty() ? null : String.join("&", dataParts);
        for (String part : dataParts) {
            if (part != null && part.startsWith("@")) {
                throw new IllegalArgumentException("暂不支持从文件读取请求体（@文件路径），请直接粘贴内容");
            }
        }

        String method;
        if (methodOption != null && !methodOption.isBlank()) {
            method = methodOption.trim().toUpperCase(Locale.ROOT);
        } else if (headFlag) {
            method = "HEAD";
        } else if (getFlag) {
            method = "GET";
        } else if (jsonFlag || !dataParts.isEmpty()) {
            method = "POST";
        } else {
            method = "GET";
        }
        if (!SUPPORTED_METHODS.contains(method)) {
            throw new IllegalArgumentException("暂不支持请求方法: " + method + "（仅支持 GET/HEAD/POST/PUT/DELETE/PATCH）");
        }

        // 默认请求头（与 curl 行为保持一致；用户显式 -H 优先）
        if (data != null && !getFlag && !"GET".equals(method) && !"HEAD".equals(method) && !hasHeader(headers, "Content-Type")) {
            headers.put("Content-Type", jsonFlag ? "application/json" : "application/x-www-form-urlencoded");
        }
        if (jsonFlag && !hasHeader(headers, "Accept")) {
            headers.put("Accept", "application/json");
        }
        if (basicAuth != null) {
            String credentials = basicAuth.contains(":") ? basicAuth : basicAuth + ":";
            headers.putIfAbsent("Authorization", "Basic "
                    + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8)));
        }

        String url = urls.get(0).trim();
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        String parameters = null;
        if (data != null) {
            if ("GET".equals(method) || "HEAD".equals(method)) {
                if (getFlag) {
                    url = appendQuery(url, data);
                } else if (data.trim().startsWith("{")) {
                    try {
                        JSONObject object = JSON.parseObject(data);
                        parameters = object == null ? null : JSON.toJSONString(object);
                    } catch (Exception e) {
                        url = appendQuery(url, data);
                    }
                } else {
                    url = appendQuery(url, data);
                }
            } else {
                parameters = data;
            }
        }

        int timeout = 30000;
        if (maxTimeSeconds != null) {
            long millis = Math.round(maxTimeSeconds * 1000);
            timeout = (int) Math.max(1, Math.min(Integer.MAX_VALUE, millis));
        }

        ApiTask task = new ApiTask();
        task.setTaskName(buildTaskName(method, url));
        task.setUrl(url);
        task.setMethod(method);
        task.setTimeout(timeout);
        task.setHeaders(headers.isEmpty() ? null : JSON.toJSONString(headers));
        task.setParameters(parameters);
        task.setDescription("由 cURL 命令导入");
        task.setTriggerType("CRON");
        task.setTriggerCondition("ALWAYS");
        task.setAlertEnabled(false);
        task.setStatus("PAUSED");
        return task;
    }

    private static boolean isShortFlagCluster(String token) {
        for (int i = 1; i < token.length(); i++) {
            if (!SHORT_FLAGS.contains(String.valueOf(token.charAt(i)))) {
                return false;
            }
        }
        return true;
    }

    private static int requireNextIndex(List<String> tokens, int index, String name) {
        if (index + 1 >= tokens.size()) {
            throw new IllegalArgumentException("cURL 参数 " + name + " 缺少取值");
        }
        return index + 1;
    }

    private static String requireValue(List<String> tokens, int index, String name, String attached) {
        if (attached != null) {
            return attached;
        }
        if (index + 1 >= tokens.size()) {
            throw new IllegalArgumentException("cURL 参数 " + name + " 缺少取值");
        }
        return tokens.get(index + 1);
    }

    /** attached 值存在时无需推进 index，否则推进到下一个 token（即取值） */
    private static int consumeIndex(int index, String value, List<String> tokens, String name, String originalToken) {
        if (originalToken.length() > 2 && !originalToken.startsWith("--") && originalToken.charAt(1) != '=') {
            // 短选项紧跟取值，如 -XPOST / -H"..."，token 本身已包含值
            if (index >= 0 && index < tokens.size() && originalToken.length() > 2
                    && SHORT_ARG_OPTIONS.contains(String.valueOf(originalToken.charAt(1)))) {
                return index;
            }
        }
        return originalToken.startsWith("--") && originalToken.contains("=") ? index : index + 1;
    }

    private static void addHeader(Map<String, String> headers, String rawHeader) {
        String header = rawHeader == null ? "" : rawHeader.trim();
        int colon = header.indexOf(':');
        if (colon <= 0) {
            throw new IllegalArgumentException("请求头格式错误（应为 Name: Value）: " + rawHeader);
        }
        String headerName = header.substring(0, colon).trim();
        String headerValue = header.substring(colon + 1).trim();
        // curl 的 -H "Header;" 表示发送空值请求头，这里忽略空值头
        if (!headerValue.isEmpty()) {
            headers.put(headerName, headerValue);
        }
    }

    private static boolean hasHeader(Map<String, String> headers, String name) {
        for (String key : headers.keySet()) {
            if (key.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static String urlEncodeDataArg(String raw) {
        String value = raw == null ? "" : raw;
        int eq = value.indexOf('=');
        try {
            if (eq < 0) {
                return URLEncoder.encode(value, StandardCharsets.UTF_8);
            }
            if (eq == 0) {
                return URLEncoder.encode(value.substring(1), StandardCharsets.UTF_8);
            }
            String name = value.substring(0, eq);
            String content = value.substring(eq + 1);
            return URLEncoder.encode(name, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(content, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return value;
        }
    }

    private static Double parseMaxTime(String value) {
        try {
            double seconds = Double.parseDouble(value.trim());
            if (seconds <= 0) {
                throw new IllegalArgumentException("--max-time 必须大于 0");
            }
            return seconds;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--max-time 取值无效: " + value);
        }
    }

    private static String appendQuery(String url, String data) {
        if (data == null || data.isEmpty()) {
            return url;
        }
        String separator = !url.contains("?") ? "?" : (url.endsWith("?") || url.endsWith("&") ? "" : "&");
        return url + separator + data;
    }

    private static String buildTaskName(String method, String url) {
        String name = "cURL 导入任务";
        try {
            URI uri = URI.create(url.replace(" ", "%20").replace("${", "%24%7B").replace("}", "%7D"));
            String host = uri.getHost();
            String path = uri.getPath() == null ? "" : uri.getPath();
            if (host != null && !host.isBlank()) {
                String candidate = method + " " + host + path;
                name = candidate.length() > 100 ? candidate.substring(0, 100) : candidate;
            }
        } catch (Exception ignored) {
            // 保留默认名称
        }
        return name;
    }

    /**
     * 类似 shell 的简单词法分析：支持单引号、双引号、$'...' 与反斜杠转义。
     */
    private static List<String> tokenize(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inToken = false;
        int i = 0;
        int n = input.length();
        while (i < n) {
            char c = input.charAt(i);
            if (Character.isWhitespace(c)) {
                if (inToken) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    inToken = false;
                }
                i++;
                continue;
            }
            inToken = true;
            if (c == '\'') {
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = input.charAt(i);
                    if (d == '\'') {
                        closed = true;
                        i++;
                        break;
                    }
                    current.append(d);
                    i++;
                }
                if (!closed) {
                    throw new IllegalArgumentException("cURL 命令中的单引号未闭合");
                }
            } else if (c == '"') {
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = input.charAt(i);
                    if (d == '"') {
                        closed = true;
                        i++;
                        break;
                    }
                    if (d == '\\' && i + 1 < n) {
                        char escaped = input.charAt(i + 1);
                        if (escaped == '"' || escaped == '\\' || escaped == '$' || escaped == '`') {
                            current.append(escaped);
                            i += 2;
                        } else if (escaped == '\n') {
                            i += 2;
                        } else {
                            current.append(d);
                            i++;
                        }
                    } else {
                        current.append(d);
                        i++;
                    }
                }
                if (!closed) {
                    throw new IllegalArgumentException("cURL 命令中的双引号未闭合");
                }
            } else if (c == '$' && i + 1 < n && input.charAt(i + 1) == '\'') {
                i += 2;
                boolean closed = false;
                while (i < n) {
                    char d = input.charAt(i);
                    if (d == '\'') {
                        closed = true;
                        i++;
                        break;
                    }
                    if (d == '\\' && i + 1 < n) {
                        char escaped = input.charAt(i + 1);
                        switch (escaped) {
                            case 'n' -> { current.append('\n'); i += 2; }
                            case 't' -> { current.append('\t'); i += 2; }
                            case 'r' -> { current.append('\r'); i += 2; }
                            case '\\' -> { current.append('\\'); i += 2; }
                            case '\'' -> { current.append('\''); i += 2; }
                            case '"' -> { current.append('"'); i += 2; }
                            case 'x' -> {
                                int end = Math.min(n, i + 4);
                                String hex = input.substring(i + 2, end);
                                try {
                                    current.append((char) Integer.parseInt(hex, 16));
                                    i = end;
                                } catch (NumberFormatException e) {
                                    current.append('x');
                                    i += 2;
                                }
                            }
                            default -> { current.append(escaped); i += 2; }
                        }
                    } else {
                        current.append(d);
                        i++;
                    }
                }
                if (!closed) {
                    throw new IllegalArgumentException("cURL 命令中的 $'...' 引号未闭合");
                }
            } else if (c == '\\' && i + 1 < n) {
                current.append(input.charAt(i + 1));
                i += 2;
            } else {
                current.append(c);
                i++;
            }
        }
        if (inToken) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
