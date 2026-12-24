package com.software.dev.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.software.dev.entity.ApiTask;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CurlParserTest {

    @Test
    void parsesSimpleGetWithHeaders() {
        ApiTask task = CurlParser.parse("curl 'https://api.example.com/v1/users?page=2' -H 'Authorization: Bearer abc' -H 'X-Trace: 1'");
        assertEquals("GET", task.getMethod());
        assertEquals("https://api.example.com/v1/users?page=2", task.getUrl());
        JSONObject headers = JSON.parseObject(task.getHeaders());
        assertEquals("Bearer abc", headers.getString("Authorization"));
        assertEquals("1", headers.getString("X-Trace"));
        assertNull(task.getParameters());
        assertEquals(30000, task.getTimeout());
        assertEquals("CRON", task.getTriggerType());
        assertTrue(task.getStatus().equals("PAUSED"));
    }

    @Test
    void parsesPostJsonBodyAndTimeout() {
        ApiTask task = CurlParser.parse("curl -X POST https://api.example.com/v1/users -H \"Content-Type: application/json\" -d '{\"name\":\"Alice\",\"age\":30}' -m 15");
        assertEquals("POST", task.getMethod());
        assertEquals("https://api.example.com/v1/users", task.getUrl());
        assertEquals(15000, task.getTimeout());
        assertEquals("{\"name\":\"Alice\",\"age\":30}", task.getParameters());
        JSONObject headers = JSON.parseObject(task.getHeaders());
        assertEquals("application/json", headers.getString("Content-Type"));
    }

    @Test
    void defaultsToPostWhenDataProvidedAndAddsContentType() {
        ApiTask task = CurlParser.parse("curl https://api.example.com/form -d 'a=1&b=2'");
        assertEquals("POST", task.getMethod());
        assertEquals("a=1&b=2", task.getParameters());
        assertEquals("application/x-www-form-urlencoded", JSON.parseObject(task.getHeaders()).getString("Content-Type"));
    }

    @Test
    void getFlagAppendsDataToQueryString() {
        ApiTask task = CurlParser.parse("curl -G 'https://api.example.com/search?lang=zh' --data-urlencode 'q=hello world' -d 'page=2'");
        assertEquals("GET", task.getMethod());
        assertEquals("https://api.example.com/search?lang=zh&q=hello+world&page=2", task.getUrl());
        assertNull(task.getParameters());
    }

    @Test
    void supportsBasicAuthAndUserAgentAndCookie() {
        ApiTask task = CurlParser.parse("curl 'https://api.example.com/me' -u 'user:pass' -A 'demo-agent' -b 'sid=123; theme=dark'");
        JSONObject headers = JSON.parseObject(task.getHeaders());
        assertTrue(headers.getString("Authorization").startsWith("Basic "));
        String decoded = new String(java.util.Base64.getDecoder().decode(headers.getString("Authorization").substring(6)));
        assertEquals("user:pass", decoded);
        assertEquals("demo-agent", headers.getString("User-Agent"));
        assertEquals("sid=123; theme=dark", headers.getString("Cookie"));
    }

    @Test
    void supportsLineContinuationsAndLongOptionsWithEquals() {
        String command = "curl.exe --request=PUT \\\n  --url=https://api.example.com/item/1 \\\n  --header='X-Api-Key: k:1,2' \\\n  --data-raw '{\"ok\":true}' \\\n  --max-time=2.5";
        ApiTask task = CurlParser.parse(command);
        assertEquals("PUT", task.getMethod());
        assertEquals("https://api.example.com/item/1", task.getUrl());
        assertEquals(2500, task.getTimeout());
        assertEquals("{\"ok\":true}", task.getParameters());
        assertEquals("k:1,2", JSON.parseObject(task.getHeaders()).getString("X-Api-Key"));
    }

    @Test
    void supportsShortOptionsWithAttachedValuesAndJsonFlag() {
        ApiTask task = CurlParser.parse("curl -XPOST -H'Content-Type: application/json' \"https://api.example.com/x\" -d'{\"a\":1}' -sS -k");
        assertEquals("POST", task.getMethod());
        assertEquals("{\"a\":1}", task.getParameters());
        assertEquals("application/json", JSON.parseObject(task.getHeaders()).getString("Content-Type"));

        ApiTask jsonTask = CurlParser.parse("curl --json '{\"hello\":\"world\"}' https://api.example.com/json");
        assertEquals("POST", jsonTask.getMethod());
        assertEquals("{\"hello\":\"world\"}", jsonTask.getParameters());
        JSONObject h = JSON.parseObject(jsonTask.getHeaders());
        assertEquals("application/json", h.getString("Content-Type"));
        assertEquals("application/json", h.getString("Accept"));
    }

    @Test
    void preservesUrlWithEnvPlaceholderAndAddsHttpsWhenMissing() {
        ApiTask task = CurlParser.parse("curl -H 'X-Token: ${API_TOKEN}' 'api.example.com/${PATH_VAR}?q=1'");
        assertTrue(task.getUrl().startsWith("https://api.example.com/"));
        assertTrue(JSON.parseObject(task.getHeaders()).getString("X-Token").equals("${API_TOKEN}"));
    }

    @Test
    void rejectsEmptyCommandUnclosedQuoteAndUnsupportedForm() {
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("curl 'https://a.com -H 'x: y'"));
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("curl https://a.com -F 'file=@a.txt'"));
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("curl -X TRACE https://a.com"));
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("curl -d @payload.json https://a.com"));
        assertThrows(IllegalArgumentException.class, () -> CurlParser.parse("curl -H 'InvalidHeader' https://a.com"));
    }
}
