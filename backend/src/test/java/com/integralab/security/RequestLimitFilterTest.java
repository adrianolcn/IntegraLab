package com.integralab.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class RequestLimitFilterTest {
    @Test void limitsAreSeparateBoundedAndResetWithTime() throws Exception {
        var clock = new MutableClock();
        var filter = new RequestLimitFilter(true, 2, 3, clock);
        assertEquals(200, send(filter, "/api/auth/login", "127.0.0.1").getStatus());
        assertEquals(200, send(filter, "/api/auth/register", "127.0.0.1").getStatus());
        var limited = send(filter, "/api/auth/login", "127.0.0.1");
        assertEquals(429, limited.getStatus()); assertEquals("60", limited.getHeader("Retry-After"));
        assertEquals(200, send(filter, "/api/sandbox/http/request", "127.0.0.1").getStatus());
        assertEquals(200, send(filter, "/api/auth/login", "127.0.0.2").getStatus());
        clock.now += 60_000;
        assertEquals(200, send(filter, "/api/auth/login", "127.0.0.1").getStatus());
    }
    private MockHttpServletResponse send(RequestLimitFilter filter, String path, String ip) throws Exception {
        var request = new MockHttpServletRequest("POST", path); request.setRemoteAddr(ip);
        // Forwarded headers supplied by a client must not bypass the actual IP limit.
        request.addHeader("X-Forwarded-For", java.util.UUID.randomUUID().toString());
        var response = new MockHttpServletResponse(); filter.doFilter(request, response, new MockFilterChain()); return response;
    }
    private static class MutableClock extends Clock {
        long now = 1_000;
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return Instant.ofEpochMilli(now); }
    }
}
