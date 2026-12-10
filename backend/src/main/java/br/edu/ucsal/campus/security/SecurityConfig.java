package br.edu.ucsal.campus.security;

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
            UsuarioRepository usuarioRepository) throws Exception {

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
            // O filtro barra o grosso por papel global. Regras que dependem do recurso
            // (liga, evento, curso) ficam nos serviços, via AutorizacaoLiga/AutorizacaoEvento.
            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/error").permitAll()

                // ---------- Rotas públicas ----------
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/health", "/cursos").permitAll()
                .requestMatchers(HttpMethod.GET, "/categorias", "/categorias/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/ligas/publicas").permitAll()
                .requestMatchers(HttpMethod.POST, "/eventos/presencas/confirmar/externo").permitAll()

                // ---------- Alunos ----------
                // Cadastro: CAEX/ADMIN em qualquer curso; coordenador só no próprio (validado no serviço)
                .requestMatchers(HttpMethod.POST, "/alunos").hasAnyRole("CAEX", "ADMIN", "COORDENADOR")
                .requestMatchers("/alunos/me", "/alunos/me/**").hasRole("ALUNO")
                .requestMatchers(HttpMethod.GET, "/alunos", "/alunos/*", "/alunos/*/inscricoes")
                    .hasAnyRole("CAEX", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/alunos/*/situacao-academica").hasAnyRole("CAEX", "ADMIN")

                // ---------- Eventos ----------
                // RF27/RF29 - acompanhamento e análise (antes de "/eventos/*", que é público)
                .requestMatchers(HttpMethod.GET, "/eventos/meus").authenticated()
                .requestMatchers(HttpMethod.GET, "/eventos/analise").hasAnyRole("CAEX", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/eventos/*/analise").authenticated()

                // Consulta pública de eventos aprovados
                .requestMatchers(HttpMethod.GET,
                        "/eventos/publicos", "/eventos/*", "/eventos/categoria/*",
                        "/eventos/data", "/eventos/periodo").permitAll()

                // Consultas administrativas
                .requestMatchers(HttpMethod.GET, "/eventos", "/eventos/status/**").hasAnyRole("CAEX", "ADMIN")

                // Decisão do CAEX
                .requestMatchers(HttpMethod.PUT, "/eventos/*/status").hasAnyRole("CAEX", "ADMIN")

                // Inscrição do aluno; a lista de inscritos é validada no serviço (VER_INSCRITOS)
                .requestMatchers(HttpMethod.POST, "/eventos/*/inscricoes").hasRole("ALUNO")
                .requestMatchers(HttpMethod.DELETE, "/eventos/*/inscricoes").hasRole("ALUNO")
                .requestMatchers(HttpMethod.POST, "/eventos/presencas/confirmar").hasRole("ALUNO")

                // ---------- Categorias ----------
                .requestMatchers(HttpMethod.POST, "/categorias").hasAnyRole("CAEX", "ADMIN")

                // ---------- Ligas ----------
                .requestMatchers(HttpMethod.POST, "/ligas").hasRole("COORDENADOR")
                .requestMatchers(HttpMethod.GET, "/ligas/pendentes").hasRole("COORDENADOR")
                .requestMatchers(HttpMethod.PUT, "/ligas/*/aprovar", "/ligas/*/rejeitar").hasRole("COORDENADOR")
                .requestMatchers(HttpMethod.POST, "/ligas/*/solicitar-participacao").hasRole("ALUNO")
                .requestMatchers(HttpMethod.DELETE, "/ligas/*").hasRole("COORDENADOR")

                // RF08 - disponibilidade semanal do próprio aluno
                .requestMatchers("/disponibilidades/me", "/disponibilidades/me/**").hasRole("ALUNO")

                // RF44 - consulta autenticada; elegibilidade validada no serviço
                .requestMatchers(HttpMethod.GET, "/vagas-estagio", "/vagas-estagio/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/vagas-estagio").hasAnyRole("CAEX", "ADMIN", "CEPRO")
                .requestMatchers(HttpMethod.PUT, "/vagas-estagio/*").hasAnyRole("CAEX", "ADMIN", "CEPRO")
                .requestMatchers(HttpMethod.DELETE, "/vagas-estagio/*").hasAnyRole("CAEX", "ADMIN", "CEPRO")

                // RF46 - Solicitações de ajustes das ligas
                .requestMatchers(HttpMethod.POST, "/solicitacoes-ajustes-liga/liga/*").hasAnyRole("CAEX", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/solicitacoes-ajustes-liga/*/concluir").hasAnyRole("CAEX", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/solicitacoes-ajustes-liga/aguardando-analise").hasAnyRole("CAEX", "ADMIN")

                // Membros e cargos das ligas: exigem login; o cargo é validado no serviço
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
