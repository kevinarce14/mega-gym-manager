package com.megagym.member;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * Formatos de imagen aceptados. Se reconocen por los primeros bytes del archivo (su "firma") y no por
 * el nombre ni por el Content-Type, que los elige quien lo envía y podrían no ser ciertos.
 */
public enum PhotoFormat {

    JPEG("image/jpeg"),
    PNG("image/png"),
    WEBP("image/webp");

    private static final byte[] JPEG_SIGNATURE = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };
    private static final byte[] PNG_SIGNATURE = { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' };
    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_MARK = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final String contentType;

    PhotoFormat(String contentType) {
        this.contentType = contentType;
    }

    public String contentType() {
        return contentType;
    }

    /** El formato de la imagen, o vacío si no es ninguno de los aceptados. */
    public static Optional<PhotoFormat> detect(byte[] content) {
        if (hasBytesAt(content, 0, JPEG_SIGNATURE)) {
            return Optional.of(JPEG);
        }
        if (hasBytesAt(content, 0, PNG_SIGNATURE)) {
            return Optional.of(PNG);
        }
        // WebP: "RIFF" + 4 bytes con el tamaño + "WEBP"
        if (hasBytesAt(content, 0, RIFF) && hasBytesAt(content, 8, WEBP_MARK)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean hasBytesAt(byte[] content, int offset, byte[] expected) {
        int end = offset + expected.length;
        return content.length >= end && Arrays.equals(content, offset, end, expected, 0, expected.length);
    }
}
