package com.megagym.member;

import java.io.IOException;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Foto de cada socio. Como el resto de la API, solo se accede con sesión iniciada. */
@RestController
@RequestMapping("/api/members/{id}/photo")
@Tag(name = "Fotos", description = "Foto tipo carnet de los socios")
public class MemberPhotoController {

    private final MemberPhotoService photoService;

    public MemberPhotoController(MemberPhotoService photoService) {
        this.photoService = photoService;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Cargar o reemplazar la foto de un socio",
            description = "Imagen JPEG, PNG o WebP de hasta 300 KB. El socio tiene que haber aceptado (ver photo-consents).")
    @ApiResponse(responseCode = "204", description = "Foto guardada")
    @ApiResponse(responseCode = "400", description = "Falta el archivo, no es una imagen válida, pesa demasiado o el socio no aceptó")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public ResponseEntity<Void> save(@PathVariable Long id, @RequestPart("file") MultipartFile file) throws IOException {
        photoService.save(id, file.getBytes());
        return ResponseEntity.noContent().build();
    }

    /**
     * El ETag identifica la versión de la foto. El navegador guarda la imagen y la próxima vez pregunta
     * "¿sigue siendo esta?" (header If-None-Match). Si no cambió, se responde 304 sin cuerpo y ni
     * siquiera se lee la imagen de la base.
     */
    @GetMapping
    @Operation(summary = "Ver la foto de un socio")
    @ApiResponse(responseCode = "200", description = "La imagen")
    @ApiResponse(responseCode = "304", description = "No cambió desde la última vez")
    @ApiResponse(responseCode = "404", description = "El socio no tiene foto")
    public ResponseEntity<byte[]> get(@PathVariable Long id, WebRequest request) {
        String version = String.valueOf(photoService.getUpdatedAt(id).toEpochMilli());
        if (request.checkNotModified(version)) { // también agrega el header ETag a la respuesta
            return null; // Spring ya dejó armada la respuesta 304
        }
        MemberPhoto photo = photoService.get(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                // private: solo la guarda el navegador, no servidores intermedios.
                // no-cache: puede guardarla, pero tiene que preguntar antes de volver a usarla.
                .cacheControl(CacheControl.noCache().cachePrivate())
                .body(photo.getContent());
    }

    @DeleteMapping
    @Operation(summary = "Borrar la foto de un socio",
            description = "También sirve para socios dados de baja. Si no tenía foto, no cambia nada.")
    @ApiResponse(responseCode = "204", description = "El socio quedó sin foto")
    @ApiResponse(responseCode = "404", description = "El socio no existe")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        photoService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
