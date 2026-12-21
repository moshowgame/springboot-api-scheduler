package com.software.dev.interceptor;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 校验登录拦截器在配置 server.servlet.context-path 后仍能正确识别公开路径并生成带前缀的跳转地址。
 */
class AuthInterceptorTest {

    private final AuthInterceptor interceptor = new AuthInterceptor();

    @Test
    void redirectsToLoginWithContextPathForBrowserRequests() throws Exception {
        MockHttpServletRequest request = request("GET", "/scheduler/dashboard", "/scheduler");
        request.addHeader("Accept", "text/html");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(302, response.getStatus());
        assertEquals("/scheduler/login", response.getRedirectedUrl());
    }

    @Test
    void redirectsToLoginWithoutContextPathWhenNotConfigured() throws Exception {
        MockHttpServletRequest request = request("GET", "/dashboard", "");
        request.addHeader("Accept", "text/html");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(302, response.getStatus());
        assertEquals("/login", response.getRedirectedUrl());
    }

    @Test
    void htmxRequestsReceiveContextPathAwareHxRedirect() throws Exception {
        MockHttpServletRequest request = request("GET", "/scheduler/web/tasks/list", "/scheduler");
        request.addHeader("HX-Request", "true");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
        assertEquals("/scheduler/login", response.getHeader("HX-Redirect"));
    }

    @Test
    void apiRequestsReceiveJson401() throws Exception {
        MockHttpServletRequest request = request("GET", "/scheduler/api/tasks", "/scheduler");
        request.addHeader("Accept", "application/json");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("请先登录"));
    }

    @Test
    void publicLoginPageIsAllowedUnderContextPath() throws Exception {
        MockHttpServletRequest request = request("GET", "/scheduler/login", "/scheduler");
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void staticAssetsAreAllowedUnderContextPath() throws Exception {
        MockHttpServletRequest request = request("GET", "/scheduler/css/themes.css", "/scheduler");
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    @Test
    void anonymousLoginSubmitIsAllowedUnderContextPath() throws Exception {
        MockHttpServletRequest request = request("POST", "/scheduler/web/auth/login", "/scheduler");
        assertTrue(interceptor.preHandle(request, new MockHttpServletResponse(), new Object()));
    }

    private MockHttpServletRequest request(String method, String requestUri, String contextPath) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, requestUri);
        request.setContextPath(contextPath);
        return request;
    }
}
