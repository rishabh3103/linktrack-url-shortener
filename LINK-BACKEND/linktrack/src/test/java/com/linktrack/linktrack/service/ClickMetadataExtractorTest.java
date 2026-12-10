package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClickMetadataExtractorTest {

    @Test
    void shouldRequireStrongIpHashSaltOnStartup() {
        AppProperties missing = new AppProperties();
        missing.getSecurity().setIpHashSalt("");
        ClickMetadataExtractor missingExtractor = new ClickMetadataExtractor(missing);
        assertThatThrownBy(missingExtractor::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("IP_HASH_SALT");

        AppProperties weak = new AppProperties();
        weak.getSecurity().setIpHashSalt("short");
        ClickMetadataExtractor weakExtractor = new ClickMetadataExtractor(weak);
        assertThatThrownBy(weakExtractor::init)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("16");
    }

    @Test
    void shouldRespectTrustProxyGeoHeadersAndIsoCountryValidation() {
        AppProperties untrusted = new AppProperties();
        untrusted.getSecurity().setIpHashSalt("strong-salt-at-least-16-chars");
        untrusted.getSecurity().setTrustProxyGeoHeaders(false);
        ClickMetadataExtractor untrustedExtractor = new ClickMetadataExtractor(untrusted);
        untrustedExtractor.init();

        assertThat(untrustedExtractor.extractTrustedCountry("US")).isNull();

        AppProperties trusted = new AppProperties();
        trusted.getSecurity().setIpHashSalt("strong-salt-at-least-16-chars");
        trusted.getSecurity().setTrustProxyGeoHeaders(true);
        ClickMetadataExtractor trustedExtractor = new ClickMetadataExtractor(trusted);
        trustedExtractor.init();

        assertThat(trustedExtractor.extractTrustedCountry("in")).isEqualTo("IN");
        assertThat(trustedExtractor.extractTrustedCountry("XX")).isNull();
        assertThat(trustedExtractor.extractTrustedCountry("HACKERLAND")).isNull();
    }
}
