package schwedler.dev.Morvhal.handler;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import schwedler.dev.Morvhal.exception.*;

import java.util.List;
import java.util.Map;

/**
 * Captura as exceptions lançadas nos controllers/services e transforma
 * todas no mesmo formato de resposta: {@link ErrorResponseDTO}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Nome da constraint no banco (definido na migration V1) -> mensagem para o cliente.
     * Se aparecer uma constraint que não está aqui, cai na mensagem genérica.
     */
    private static final Map<String, String> CONSTRAINT_MESSAGES = Map.of(
            "uk_usuario_username", "Este username já está em uso",
            "uk_role_nome", "Já existe uma role com este nome",
            "uk_classe_nome", "Já existe uma classe com este nome",
            "fk_personagem_classe", "Classe inválida ou ainda usada por algum personagem"
    );


    // =====================================================================
    // Exceptions da aplicação
    // =====================================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(ResourceNotFoundException ex,
                                                           HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<ErrorResponseDTO> handleAlreadyExists(ResourceAlreadyExistsException ex,
                                                                HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusiness(BusinessException ex,
                                                           HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }


    // =====================================================================
    // Erros na requisição
    // =====================================================================

    /** @Valid no @RequestBody falhou (ex.: @NotBlank, @Size, @Min). */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(MethodArgumentNotValidException ex,
                                                             HttpServletRequest request) {
        List<FieldErrorDTO> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDTO(error.getField(), error.getDefaultMessage()))
                .toList();

        HttpStatus status = HttpStatus.BAD_REQUEST;
        ErrorResponseDTO body = new ErrorResponseDTO(
                status, "Um ou mais campos estão inválidos", request.getRequestURI(), fields);
        return ResponseEntity.status(status).body(body);
    }

    /** JSON mal formatado ou com tipo errado (ex.: texto onde era número). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnreadableBody(HttpMessageNotReadableException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido ou mal formatado", request);
    }

    /** Parâmetro de URL com tipo errado (ex.: /personagens/abc quando o id é Long). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        String message = "O parâmetro '%s' recebeu um valor inválido: '%s'"
                .formatted(ex.getName(), ex.getValue());
        return build(HttpStatus.BAD_REQUEST, message, request);
    }


    // =====================================================================
    // Banco de dados
    // =====================================================================

    /**
     * O banco recusou a operação por causa de uma constraint (UNIQUE, FOREIGN KEY...).
     * Serve de rede de segurança caso o service não tenha checado antes.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrity(DataIntegrityViolationException ex,
                                                                HttpServletRequest request) {
        String detail = String.valueOf(ex.getMostSpecificCause().getMessage());
        String detailLower = detail.toLowerCase();

        String message = CONSTRAINT_MESSAGES.entrySet().stream()
                .filter(entry -> detailLower.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("A operação viola uma regra do banco de dados (registro duplicado ou em uso)");

        log.warn("Violação de integridade em {}: {}", request.getRequestURI(), detail);
        return build(HttpStatus.CONFLICT, message, request);
    }


    // =====================================================================
    // Spring Security
    // (só chegam aqui as exceptions lançadas DENTRO dos controllers/services,
    //  como no login ou em @PreAuthorize)
    // =====================================================================

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(BadCredentialsException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Username ou senha inválidos", request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuthentication(AuthenticationException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Falha na autenticação", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "Você não tem permissão para acessar este recurso", request);
    }


    // =====================================================================
    // Qualquer outra coisa
    // =====================================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGeneric(Exception ex, HttpServletRequest request) {
        // Erros do próprio Spring MVC (rota inexistente, método HTTP não suportado,
        // parâmetro obrigatório faltando...) já carregam o status certo: só repassamos.
        if (ex instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            String detail = springError.getBody().getDetail();
            return build(status, detail != null ? detail : status.getReasonPhrase(), request);
        }

        // Erro inesperado: registra o stack trace no log, mas não expõe detalhes ao cliente
        log.error("Erro inesperado em {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno no servidor. Tente novamente mais tarde.", request);
    }


    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String message,
                                                   HttpServletRequest request) {
        ErrorResponseDTO body = new ErrorResponseDTO(status, message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}