package com.linktrack.linktrack.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientRequestUtilsTest {

    @Test
    void shouldIgnoreSpoofableProxyHeadersAndUseRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.25");
        request.addHeader("X-Forwarded-For", "1.2.3.4");
        request.addHeader("X-Real-IP", "5.6.7.8");

        assertThat(ClientRequestUtils.extractClientIp(request)).isEqualTo("198.51.100.25");
    }
}
