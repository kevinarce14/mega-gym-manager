package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class PhotoFormatTest {

    /** ISO_8859_1 convierte cada carácter en un byte: "\u00FF" es el byte 0xFF. */
    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    void reconoceLosFormatosAceptados() {
        assertThat(PhotoFormat.detect(bytes("\u00FF\u00D8\u00FF\u00E0..."))).contains(PhotoFormat.JPEG);
        assertThat(PhotoFormat.detect(bytes("\u0089PNG\r\n\u001A\n..."))).contains(PhotoFormat.PNG);
        assertThat(PhotoFormat.detect(bytes("RIFF1234WEBPVP8 "))).contains(PhotoFormat.WEBP);
    }

    @Test
    void rechazaTodoLoDemas() {
        assertThat(PhotoFormat.detect(new byte[0])).isEmpty();
        assertThat(PhotoFormat.detect(bytes("\u00FF\u00D8"))).isEmpty(); // cortado
        assertThat(PhotoFormat.detect(bytes("GIF89a..."))).isEmpty();
        assertThat(PhotoFormat.detect(bytes("RIFF1234WAVEfmt "))).isEmpty(); // un audio también empieza con RIFF
        assertThat(PhotoFormat.detect(bytes("<svg onload=\"alert(1)\">"))).isEmpty();
    }
}
