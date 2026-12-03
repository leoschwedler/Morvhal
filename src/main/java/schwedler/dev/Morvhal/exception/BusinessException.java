package schwedler.dev.Morvhal.exception;

/**
 * Lançada quando uma regra do jogo é violada. Vira HTTP 400.
 *
 * Uso:
 *   if (personagem.getOuro() < item.getPreco()) {
 *       throw new BusinessException("Ouro insuficiente para comprar este item");
 *   }
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
