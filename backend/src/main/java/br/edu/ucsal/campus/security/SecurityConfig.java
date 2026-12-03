package br.edu.ucsal.campus.security;

import br.edu.ucsal.campus.security.moderacao.RotaPorPoder;
import br.edu.ucsal.campus.security.moderacao.Poder;
import br.edu.ucsal.campus.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtService jwtService,
            UsuarioRepository usuarioRepository,
            RotaPorPoder poder) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(s ->
                    s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) ->
                        escrever(res, 401,
                                "Autenticação necessária ou token inválido"))
                .accessDeniedHandler((req, res, ex) ->
                        escrever(res, 403,
                                "Você não tem permissão para esta ação")))
            // O filtro barra o grosso: papel global para o que é do perfil (ex.: ALUNO se inscreve)
            // e poder de moderação para o que é moderação (security/moderacao decide quem tem cada um).
            // O alvo exato (entidade, evento, curso) é conferido nos serviços.
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/error").permitAll()

                // ---------- Rotas públicas ----------
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/cursos").permitAll()
                .requestMatchers(HttpMethod.GET, "/categorias", "/categorias/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/entidades/publicas").permitAll()
                .requestMatchers(HttpMethod.POST, "/eventos/presencas/confirmar/externo").permitAll()

                // ---------- Alunos ----------
                .requestMatchers("/alunos/me", "/alunos/me/**").hasRole("ALUNO")
                .requestMatchers(HttpMethod.POST, "/alunos").access(poder.exige(Poder.GERIR_ALUNOS))
                .requestMatchers(HttpMethod.GET, "/alunos", "/alunos/*", "/alunos/*/inscricoes")
                    .access(poder.exige(Poder.GERIR_ALUNOS))
                .requestMatchers(HttpMethod.PATCH, "/alunos/*/situacao-academica").access(poder.exige(Poder.GERIR_ALUNOS))

                // ---------- Eventos ----------
                // RF27/RF29 - acompanhamento e análise (antes de "/eventos/*", que é público)
                .requestMatchers(HttpMethod.GET, "/eventos/meus").authenticated()
                .requestMatchers(HttpMethod.GET, "/eventos/analise").access(poder.exige(Poder.ANALISAR_EVENTOS))
                .requestMatchers(HttpMethod.GET, "/eventos/*/analise").authenticated()

                // Consulta pública de eventos aprovados
                .requestMatchers(HttpMethod.GET,
                        "/eventos/publicos", "/eventos/*", "/eventos/categoria/*",
                        "/eventos/data", "/eventos/periodo").permitAll()

                // Consultas administrativas
                .requestMatchers(HttpMethod.GET, "/eventos", "/eventos/status/**").access(poder.exige(Poder.ANALISAR_EVENTOS))

                // Decisão sobre a proposta
                .requestMatchers(HttpMethod.PUT, "/eventos/*/status").access(poder.exige(Poder.ANALISAR_EVENTOS))

                // Inscrição do aluno; a lista de inscritos é validada no serviço (VER_INSCRITOS)
                .requestMatchers(HttpMethod.POST, "/eventos/*/inscricoes").hasRole("ALUNO")
                .requestMatchers(HttpMethod.DELETE, "/eventos/*/inscricoes").hasRole("ALUNO")
                .requestMatchers(HttpMethod.POST, "/eventos/presencas/confirmar").hasRole("ALUNO")

                // ---------- Categorias ----------
                .requestMatchers(HttpMethod.POST, "/categorias").access(poder.exige(Poder.GERIR_CATEGORIAS))

                // ---------- Entidades ----------
                // Orientador e mudança de liderança só exigem login: o alcance é validado no serviço.
                .requestMatchers(HttpMethod.POST, "/entidades").access(poder.exige(Poder.GERIR_ENTIDADES))
                .requestMatchers(HttpMethod.GET, "/entidades/pendentes").access(poder.exige(Poder.GERIR_ENTIDADES))
                .requestMatchers(HttpMethod.PUT, "/entidades/*/aprovar", "/entidades/*/rejeitar")
                    .access(poder.exige(Poder.GERIR_ENTIDADES))
                .requestMatchers(HttpMethod.POST, "/entidades/*/solicitar-participacao").hasRole("ALUNO")

                // RF46 - Solicitações de ajustes das entidades
                .requestMatchers(HttpMethod.POST, "/solicitacoes-ajustes-entidade/entidade/*")
                    .access(poder.exige(Poder.SOLICITAR_AJUSTES_ENTIDADE))
                .requestMatchers(HttpMethod.PUT, "/solicitacoes-ajustes-entidade/*/concluir")
                    .access(poder.exige(Poder.SOLICITAR_AJUSTES_ENTIDADE))
                .requestMatchers(HttpMethod.GET, "/solicitacoes-ajustes-entidade/aguardando-analise")
                    .access(poder.exige(Poder.SOLICITAR_AJUSTES_ENTIDADE))

                // Membros e cargos das entidades: exigem login; o cargo é validado no serviço
                // (GERENCIAR_MEMBROS / GERENCIAR_CARGOS, sem escalada de privilégio)

                // ---------- Todo o restante exige login ----------
                .anyRequest().authenticated())
            .addFilterBefore(
                    new JwtAuthFilter(jwtService, usuarioRepository),
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

        @Bean
        public CorsConfigurationSource corsConfigurationSource(
                        @Value("${app.cors.allowed-origins}") String[] origens) {

                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(List.of(origens));
                config.setAllowedMethods(
                                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(
                                List.of("Authorization", "Content-Type"));
                config.setAllowCredentials(false);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

                source.registerCorsConfiguration("/**", config);

                return source;
        }

        private void escrever(
                        HttpServletResponse res,
                        int status,
                        String mensagem) throws IOException {

                res.setStatus(status);
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"mensagem\":\"" + mensagem + "\"}");
        }
}
