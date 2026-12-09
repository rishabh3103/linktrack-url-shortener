package com.linktrack.linktrack.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.linktrack.linktrack.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Generates PNG QR codes for shortened URLs using ZXing.
 */
@Service
public class QrCodeService {

    private static final int MIN_SIZE = 128;
    private static final int MAX_SIZE = 1024;

    public byte[] generatePng(String url, int size) {
        if (url == null || url.isBlank()) {
            throw new BadRequestException("URL content for QR code must not be blank");
        }
        int boundedSize = Math.max(MIN_SIZE, Math.min(size, MAX_SIZE));

        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = Map.of(
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN, 2
        );

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            BitMatrix bitMatrix = writer.encode(url, BarcodeFormat.QR_CODE, boundedSize, boundedSize, hints);
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);
            return outputStream.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Failed to generate QR code image", ex);
        }
    }
}
