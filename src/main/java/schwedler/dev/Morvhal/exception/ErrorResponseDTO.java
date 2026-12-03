package schwedler.dev.Morvhal.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Corpo padrão de todas as respostas de erro da API.
 *
 * Exemplo:
 * {
 *   "timestamp": "2026-12-03T08:40:00",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Personagem com id 5 não existe",
 *   "path": "/personagens/5"
 * }
 *
 * O campo "fields" só aparece em erros de validação (@Valid).
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponseDTO(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldErrorDTO> fields
) {

    // Com lista de campos (usado na validação)
    public ErrorResponseDTO(HttpStatus status, String message, String path, List<FieldErrorDTO> fields) {
        this(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, path, fields);
    }

    // Sem lista de campos (usado em todos os outros erros)
    public ErrorResponseDTO(HttpStatus status, String message, String path) {
        this(status, message, path, List.of());
    }
}