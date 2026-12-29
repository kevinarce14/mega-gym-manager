package com.megagym.member;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** El aviso vigente, para que el dueño lo lea o se lo muestre al socio. */
@RestController
@RequestMapping("/api/photo-notice")
@Tag(name = "Consentimiento de fotos")
public class PhotoNoticeController {

    private final PhotoNotice notice;

    public PhotoNoticeController(PhotoNotice notice) {
        this.notice = notice;
    }

    public record NoticeResponse(int version, String text) {
    }

    @GetMapping
    @Operation(summary = "Aviso de privacidad vigente", description = "Los párrafos están separados por una línea vacía.")
    public NoticeResponse get() {
        return new NoticeResponse(PhotoConsent.NOTICE_VERSION, notice.text());
    }
}
