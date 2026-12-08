package schwedler.dev.Morvhal.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuração central do Spring Security.
 * Aqui definimos QUEM pode acessar O QUÊ e COMO a autenticação acontece (via JWT).
 *
 * @Configuration     -> a classe declara beans (@Bean) para o Spring gerenciar.
 * @EnableWebSecurity -> liga a configuração web do Spring Security.
 *                       (No Spring Boot ela já vem ativa, mas deixar explícito não faz mal.)
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor // injeta o filtro JWT pelo construtor (campo final)
public class SecurityConfiguration {

    // O filtro que você criou: lê o "Authorization: Bearer <token>" e autentica o usuário.
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * A "cadeia de filtros" de segurança: toda requisição HTTP passa por ela antes do controller.
     *
     * Obs.: no Spring Security 6 este método precisava de "throws Exception".
     * No Spring Security 7 (Spring Boot 4, que é o seu caso) não precisa mais.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                // CSRF protege apps que usam COOKIE de sessão (o navegador manda o cookie sozinho).
                // Com JWT no header Authorization o navegador não envia nada automaticamente,
                // então o CSRF não se aplica e pode ser desligado.
                .csrf(AbstractHttpConfigurer::disable)

                // STATELESS: o servidor NÃO cria sessão (HttpSession / JSESSIONID).
                // Cada request precisa trazer o token; quem prova a identidade é o JWT.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // O que responder quando a segurança barra o request:
                .exceptionHandling(ex -> ex
                        // 401 Unauthorized: o usuário NÃO está autenticado
                        // (sem token, token inválido ou token expirado).
                        // Sem isso, o Spring tentaria redirecionar para uma página de login.
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))

                        // 403 Forbidden: o usuário ESTÁ autenticado, mas não tem permissão
                        // (ex.: rota exige ROLE_ADMIN e ele só tem ROLE_USER).
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                response.setStatus(HttpStatus.FORBIDDEN.value()))
                )

                // Regras de autorização. A ordem importa: a primeira regra que casar vence,
                // então as mais específicas vêm primeiro e o anyRequest() fica sempre por último.
                .authorizeHttpRequests(auth -> auth
                        // CORRIGIDO: você tinha "v1/auth/**" sem a barra inicial.
                        // O path do request sempre começa com "/" (ex.: /v1/auth/login),
                        // então o padrão também precisa começar com "/". Sem a barra, a rota
                        // de login não seria liberada e ninguém conseguiria pegar um token.
                        .requestMatchers("/v1/auth/**").permitAll()

                        // Qualquer outra rota exige usuário autenticado (token válido).
                        .anyRequest().authenticated()
                )

                // Coloca o seu filtro JWT na cadeia.
                // CORRIGIDO: você usou addFilterAfter. Funcionava, mas o padrão para JWT é
                // addFilterBefore: o usuário é autenticado pelo token ANTES dos filtros
                // de autenticação padrão do Spring, que então já encontram o SecurityContext
                // preenchido.
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)

                .build();
    }

    /**
     * Como as senhas são criptografadas.
     * BCrypt gera um hash com "salt" aleatório: a mesma senha gera hashes diferentes,
     * e não é possível reverter o hash para a senha original.
     * Use passwordEncoder.encode(senha) ao CADASTRAR o usuário.
     * No login, o Spring usa passwordEncoder.matches(...) sozinho.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Expõe o AuthenticationManager como bean para você injetar no controller/service de login.
     * Fluxo do login:
     *   authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, senha))
     *     -> o Spring chama o seu UserDetailServiceImpl.loadUserByUsername(username)
     *     -> compara a senha digitada com o hash do banco usando o PasswordEncoder acima
     *     -> se bater, devolve um Authentication; se não, lança BadCredentialsException
     *   Aí você chama tokenProvider.gerarToken(authentication) e devolve o JWT para o cliente.
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
