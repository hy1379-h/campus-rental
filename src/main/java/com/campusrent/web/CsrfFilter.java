package com.campusrent.web;

import java.io.IOException;
import java.net.URI;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class CsrfFilter implements Filter {

    @Override
    public void init(FilterConfig config) {
    }

    @Override
    public void destroy() {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (!"POST".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String host = req.getHeader("Host");
        String origin = req.getHeader("Origin");
        String referer = req.getHeader("Referer");
        String source = origin != null && !origin.isEmpty() ? origin : referer;

        if (host == null || source == null || !sameHost(source, host)) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.setContentType("text/html;charset=UTF-8");
            resp.getWriter().write("<h1>403 请求来源校验失败</h1>"
                    + "<p>表单必须从站内页面提交，请返回重试。</p>");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean sameHost(String source, String host) {
        try {
            URI uri = URI.create(source);
            String authority = uri.getAuthority();
            return authority != null && authority.equalsIgnoreCase(host);
        } catch (Exception ex) {
            return false;
        }
    }
}