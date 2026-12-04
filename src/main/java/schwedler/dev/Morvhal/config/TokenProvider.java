package schwedler.dev.Morvhal.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Responsável por criar e validar os tokens JWT da aplicação.
 * É um bean do Spring, então pode ser injetado no filtro de autenticação e nos controllers.
 */
@Component
public class TokenProvider {

    // Tempo de vida do token em milissegundos (security.jwt.expiration no application.yaml)
    @Value("${security.jwt.expiration}")
    private long expirationTime;

    // Chave secreta em base64 (security.jwt.secret, vem do JWT_SECRET no .env)
    @Value("${security.jwt.secret}")
    private String key;

    /**
     * Gera um token para o usuário que acabou de se autenticar.
     * O principal do Authentication é o UserDetails carregado no login.
     */
    public String gerarToken(Authentication authentication) {
        UserDetails user = (UserDetails) authentication.getPrincipal();
        return buildToken(user.getUsername());
    }

    /**
     * Monta e assina o token: subject (quem é o dono), data de emissão e data de expiração.
     */
    private String buildToken(String username) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationTime);
        return Jwts.builder()
                .subject(username)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Converte o secret (base64) na chave HMAC usada para assinar e verificar.
     * O algoritmo (HS256/384/512) é escolhido pelo JJWT conforme o tamanho da chave.
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(key));
    }

    /**
     * Lê o conteúdo (claims) do token. Lança JwtException se a assinatura for inválida,
     * se o token estiver expirado ou malformado.
     */
    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Retorna o username (subject) gravado no token.
     * Público porque o filtro de autenticação precisa dele para carregar o usuário.
     */
    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }

    /**
     * Indica se o token tem assinatura válida e não está expirado.
     */
    public boolean isTokenValid(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
