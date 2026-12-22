package com.integralab.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;
import java.io.IOException;
import java.util.*;
import java.time.Clock;

/** Per-instance protection. Only the actual remote address is trusted. */
@Component
@Order(1)
public class RequestLimitFilter extends OncePerRequestFilter {
    private final boolean enabled;
    private final int authLimit;
    private final int sandboxLimit;
    private final Clock clock;
    private final Map<String, Window> windows = new LinkedHashMap<>(128, .75f, true);
    private record Window(long start, int count) {}
    @org.springframework.beans.factory.annotation.Autowired
    public RequestLimitFilter(@Value("${app.security.rate-limit-enabled:true}") boolean enabled,
                              @Value("${app.security.auth-requests-per-minute:30}") int authLimit,
                              @Value("${app.security.sandbox-requests-per-minute:120}") int sandboxLimit) {
        this(enabled, authLimit, sandboxLimit, Clock.systemUTC());
    }
    RequestLimitFilter(boolean enabled, int authLimit, int sandboxLimit, Clock clock) {
        this.enabled = enabled; this.authLimit = authLimit; this.sandboxLimit = sandboxLimit; this.clock = clock;
    }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        // The raw URI keeps percent-encoding (/api/%61uth/login), while Spring MVC routes by the decoded path.
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        boolean auth = path.startsWith("/api/auth/") || path.startsWith("/api/account/");
        boolean sandbox = path.equals("/api/sandbox/http/request");
        if (!enabled || !request.getMethod().equals("POST") || (!auth && !sandbox)) { chain.doFilter(request, response); return; }
        int retry = acquire(request.getRemoteAddr() + (auth ? ":auth" : ":sandbox"), auth ? authLimit : sandboxLimit);
        if (retry == 0) { chain.doFilter(request, response); return; }
        response.setStatus(429); response.setContentType("application/json");
        response.setHeader("Retry-After", String.valueOf(retry));
        response.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests. Try again later\"}");
    }
    private synchronized int acquire(String key, int limit) {
        long now = clock.millis();
        Window current = windows.get(key);
        if (current == null || now - current.start >= 60_000) current = new Window(now, 0);
        if (current.count >= limit) return Math.max(1, (int) Math.ceil((60_000 - (now - current.start)) / 1000.0));
        windows.put(key, new Window(current.start, current.count + 1));
        if (windows.size() > 10_000) windows.remove(windows.keySet().iterator().next());
        return 0;
    }
}
