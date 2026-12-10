package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UrlValidatorTest {

    private final UrlValidator validator = new UrlValidator(new AppProperties());

    @Test
    void shouldAcceptValidHttpAndHttpsUrls() {
        assertThat(validator.validateAndNormalizeDestination("  https://example.com/products/phone?id=1  "))
                .isEqualTo("https://example.com/products/phone?id=1");
        assertThat(validator.validateAndNormalizeDestination("http://localhost:3000/callback"))
                .isEqualTo("http://localhost:3000/callback");
    }

    @Test
    void shouldRejectDangerousSchemesAndMalformedUrls() {
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("javascript:alert(1)"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("data:text/html,<script>alert(1)</script>"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("vbscript:msgbox(1)"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("file:///etc/passwd"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("https://user:pass@example.com"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("http://localhost:8080/abc123"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateAndNormalizeDestination("not a url"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void shouldValidateCustomAliasesAndRejectReservedRoutes() {
        assertThat(validator.validateCustomAlias("  my-store_2026  ")).isEqualTo("my-store_2026");
        assertThat(validator.validateCustomAlias("   ")).isNull();

        assertThatThrownBy(() -> validator.validateCustomAlias("api"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateCustomAlias("dashboard"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateCustomAlias("ab"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validateCustomAlias("bad/alias"))
                .isInstanceOf(BadRequestException.class);
    }
}
