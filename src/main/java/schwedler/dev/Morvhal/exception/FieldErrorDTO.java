package schwedler.dev.Morvhal.exception;

/**
 * Um campo que falhou na validação (@NotBlank, @Size, @Min...).
 *
 * Exemplo: { "field": "nome", "message": "não deve estar em branco" }
 */
public record FieldErrorDTO(
        String field,
        String message
) {
}
