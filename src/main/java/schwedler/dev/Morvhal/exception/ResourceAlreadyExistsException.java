package schwedler.dev.Morvhal.exception;

/**
 * Lançada quando um valor que deve ser único já está em uso. Vira HTTP 409.
 *
 * Uso:
 *   if (usuarioRepository.existsByUsername(dto.username())) {
 *       throw new ResourceAlreadyExistsException("Usuario", "username", dto.username());
 *   }
 */
public class ResourceAlreadyExistsException extends RuntimeException {

    public ResourceAlreadyExistsException(String message) {
        super(message);
    }

    public ResourceAlreadyExistsException(String resource, String field, Object value) {
        super("%s com %s '%s' já existe".formatted(resource, field, value));
    }
}
