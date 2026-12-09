package com.linktrack.linktrack.service;

import com.linktrack.linktrack.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QrCodeServiceTest {

    private final QrCodeService qrCodeService = new QrCodeService();

    @Test
    void shouldGenerateValidPngBytesAndRejectBlankUrl() {
        byte[] png = qrCodeService.generatePng("http://localhost:8080/abc123", 300);

        assertThat(png.length).isGreaterThan(100);
        // PNG magic header: 89 50 4E 47
        assertThat(png[0]).isEqualTo((byte) 0x89);
        assertThat(png[1]).isEqualTo((byte) 0x50);
        assertThat(png[2]).isEqualTo((byte) 0x4E);
        assertThat(png[3]).isEqualTo((byte) 0x47);

        assertThatThrownBy(() -> qrCodeService.generatePng(" ", 300))
                .isInstanceOf(BadRequestException.class);
    }
}
