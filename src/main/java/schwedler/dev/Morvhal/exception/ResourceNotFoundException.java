package schwedler.dev.Morvhal.exception;

/**
 * Lançada quando um registro buscado não existe. Vira HTTP 404.
 *
 * Uso:
 *   personagemRepository.findById(id)
 *       .orElseThrow(() -> new ResourceNotFoundException("Personagem", id));
 */
public class ResourceNotFoundException extends RuntimeException {

  public ResourceNotFoundException(String message) {
    super(message);
  }

  public ResourceNotFoundException(String resource, Object id) {
    super("%s com id %s não existe".formatted(resource, id));
  }
}
