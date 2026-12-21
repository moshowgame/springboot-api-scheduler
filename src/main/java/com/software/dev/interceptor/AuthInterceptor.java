package com.software.dev.interceptor;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 登录拦截器
 * <p>
 * 对未登录请求的处理策略：
 * 1. HTMX 请求（携带 HX-Request 头）返回 401 并通过 HX-Redirect 让浏览器跳转登录页；
 * 2. 浏览器页面请求（Accept 含 text/html）直接重定向到 /login；
 * 3. 其余（REST API）返回 401 JSON。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 去掉 context-path，仅保留应用内路径，确保 server.servlet.context-path 配置后鉴权仍然生效
        String requestURI = request.getRequestURI();
        String contextPath = request.getContextPath();
        String path = contextPath != null && !contextPath.isEmpty() && requestURI.startsWith(contextPath)
                ? requestURI.substring(contextPath.length())
                : requestURI;

        // 允许匿名访问的路径
        if (isPublicPath(path)) {
            return true;
        }

        // 已登录直接放行
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("user") != null) {
            return true;
        }

        // 跳转地址必须带 context-path，否则部署到子路径时会跳到域名根目录
        String loginUrl = contextPath + "/login";

        // 未登录：HTMX 请求
        if ("true".equals(request.getHeader("HX-Request"))) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader("HX-Redirect", loginUrl);
            return false;
        }

        // 未登录：浏览器页面请求 -> 跳转登录页
        String accept = request.getHeader("Accept");
        if (accept != null && accept.contains("text/html")) {
            response.sendRedirect(loginUrl);
            return false;
        }

        // 未登录：接口请求 -> 401 JSON
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\": false, \"message\": \"请先登录\"}");
        return false;
    }

    private boolean isPublicPath(String uri) {
        return uri.startsWith("/demo/")
                || uri.startsWith("/api/auth/")
                || uri.startsWith("/web/auth/")
                || uri.equals("/login")
                || uri.startsWith("/css/")
                || uri.startsWith("/js/")
                || uri.startsWith("/images/")
                || uri.equals("/favicon.ico");
    }
}
