package ar.edu.utn.frc.tup.lc.iii.exceptions;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(RecursoNoEncontradoException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso no encontrado", exception.getMessage());
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ProblemDetail> handleConflict(ConflictoException exception) {
        ResponseEntity<ProblemDetail> response = problem(HttpStatus.CONFLICT, "Conflicto", exception.getMessage());
        if (exception.getCampo() != null) {
            response.getBody().setProperty("errores", Map.of(exception.getCampo(), exception.getMessage()));
        }
        return response;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errores = exception.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage(),
                        (primero, duplicado) -> primero,
                        LinkedHashMap::new
                ));

        ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Uno o más campos no cumplen las validaciones.");
        detail.setTitle("Datos inválidos");
        detail.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(detail);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody() {
        return problem(HttpStatus.BAD_REQUEST, "Solicitud inválida",
                "El cuerpo de la solicitud tiene un formato inválido o contiene un valor no permitido.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrityViolation() {
        return problem(HttpStatus.CONFLICT, "Conflicto de datos",
                "La operación entra en conflicto con datos existentes o con referencias del historial.");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String titulo, String mensaje) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, mensaje);
        detail.setTitle(titulo);
        return ResponseEntity.status(status).body(detail);
    }
}
