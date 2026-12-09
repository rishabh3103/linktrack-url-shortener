package com.linktrack.linktrack.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserAgentParserTest {

    private final UserAgentParser parser = new UserAgentParser();

    @Test
    void shouldDetectBrowserOsAndDevice() {
        UserAgentParser.ClientInfo desktopChrome = parser.parse(
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
        );
        assertThat(desktopChrome.browser()).isEqualTo("Chrome");
        assertThat(desktopChrome.operatingSystem()).isEqualTo("macOS");
        assertThat(desktopChrome.deviceType()).isEqualTo("Desktop");

        UserAgentParser.ClientInfo mobileSafari = parser.parse(
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
        );
        assertThat(mobileSafari.browser()).isEqualTo("Safari");
        assertThat(mobileSafari.operatingSystem()).isEqualTo("iOS");
        assertThat(mobileSafari.deviceType()).isEqualTo("Mobile");

        UserAgentParser.ClientInfo unknown = parser.parse(null);
        assertThat(unknown.browser()).isEqualTo("Unknown");
        assertThat(unknown.deviceType()).isEqualTo("Unknown");
    }
}
