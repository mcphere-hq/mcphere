package ru.mcphere.web;

import java.io.IOException;
import java.util.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class Headers extends OncePerRequestFilter {
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                               FilterChain chain) throws IOException, ServletException {
        response.setHeader("Content-Security-Policy","default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'");
        response.setHeader("X-Content-Type-Options","nosniff");
        response.setHeader("Referrer-Policy","no-referrer");
        response.setHeader("Cache-Control","no-store");
        var host = request.getHeader("Host");
        // Local pilot. Deployments behind a trusted reverse proxy need their own explicit host policy.
        if (host == null || !host.matches("(127\\.0\\.0\\.1|localhost)(:[0-9]{1,5})?")
                || Collections.list(request.getHeaders("Origin")).stream().anyMatch(origin -> !origin.equals("http://" + host))) {
            response.sendError(403);
            return;
        }
        chain.doFilter(request,response);
    }
}
