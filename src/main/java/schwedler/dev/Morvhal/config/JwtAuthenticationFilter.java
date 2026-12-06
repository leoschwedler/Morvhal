package schwedler.dev.Morvhal.config;

// ERRO 1 (corrigido): você tinha importado ch.qos.logback.core.util.StringUtil.
// Era o autocomplete da IDE pegando a classe errada (é do logback, biblioteca de log) e nem era usada.
// Foi removido. A classe certa é a StringUtils do Spring, que você já importou abaixo.
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro que roda UMA vez a cada requisição HTTP (OncePerRequestFilter garante isso)
 * ANTES de o request chegar no controller.
 *
 * Objetivo: olhar o header "Authorization: Bearer <token>", validar o token e,
 * se estiver tudo certo, dizer ao Spring Security "este request é do usuário X".
 *
 * IMPORTANTE: este filtro NÃO bloqueia ninguém. Se não tiver token ou for inválido,
 * ele só deixa o request passar SEM autenticação. Quem barra (401/403) é a
 * SecurityConfiguration, com as regras anyRequest().authenticated() etc.
 */
@Component
@RequiredArgsConstructor // o Lombok gera o construtor com os campos final => injeção de dependência
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // Seu TokenProvider: valida o token e extrai o username dele.
    private final TokenProvider tokenProvider;

    // Interface do Spring. A implementação é a sua UserDetailServiceImpl (busca no banco).
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // 1) Lê o header. O cliente manda assim:  Authorization: Bearer eyJhbGciOi...
        String authorizationHeader = request.getHeader("Authorization");

        // 2) Só tenta autenticar se o header existe e tem o formato Bearer.
        //
        // ERRO 2 (corrigido): você tinha startsWith("Bearer") SEM espaço, mas depois fazia
        // substring(7). "Bearer " tem 7 caracteres (6 letras + 1 espaço). Com "Bearer" sem espaço,
        // um header tipo "BearerXYZ" passaria no if e o token seria cortado errado.
        // O correto é testar com o espaço, para o if e o substring(7) combinarem.
        if (StringUtils.hasText(authorizationHeader) && authorizationHeader.startsWith("Bearer ")) {

            // 3) Pega só o token, descartando o prefixo "Bearer " (7 caracteres).
            String token = authorizationHeader.substring(7);

            // 4) Seu TokenProvider confere assinatura + expiração.
            //    Se for inválido, isTokenValid devolve false (não lança exceção) e o
            //    request segue sem autenticação => o Spring responde 401/403 depois.
            if (tokenProvider.isTokenValid(token)) {

                // 5) Extrai o username (subject) que você gravou ao gerar o token.
                String username = tokenProvider.getUsername(token);

                // 6) Busca o usuário no banco (UserDetailServiceImpl). Isso garante que o
                //    usuário ainda existe e traz as roles ATUAIS dele, não as de quando o token foi emitido.
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // 7) Cria o objeto de autenticação do Spring Security:
                //    - principal: o usuário
                //    - credentials: null, pois a senha não é necessária (o token já provou quem é)
                //    - authorities: roles/permissões (usadas em hasRole(...), @PreAuthorize etc.)
                //    Usar o construtor de 3 argumentos marca o objeto como "autenticado".
                UsernamePasswordAuthenticationToken authenticationToken =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

                // 8) Coloca no SecurityContext. A partir daqui, para o resto do request,
                //    o Spring sabe quem é o usuário logado (SecurityContextHolder / @AuthenticationPrincipal).
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }

        // 9) SEMPRE continua a cadeia de filtros, com ou sem autenticação.
        //    Se esquecer essa linha, o request nunca chega ao controller.
        filterChain.doFilter(request, response);
    }
}
