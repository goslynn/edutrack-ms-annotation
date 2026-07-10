package cl.duocuc.edutrack.ms.annotation.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.UUID;

/**
 * DTO <b>tolerant-reader</b> del consumidor: la porcion de la respuesta de
 * {@code GET /student/students/{id}/guardians} que Annotation necesita para avisar al
 * apoderado ({@code id} como destinatario, {@code email} como direccion). Ignora el
 * resto de campos del apoderado (nombre, telefono, relacion, …) para no acoplarse a la
 * forma completa del DTO de Student.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GuardianView(UUID id, String email) {
}
