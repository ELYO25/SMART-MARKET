package Smart.Market.securite;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecuriteConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JetonService jetonService) throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session ->
                    session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .exceptionHandling(erreurs -> erreurs.authenticationEntryPoint(
                    (requete, reponse, exception) ->
                            reponse.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
            .authorizeHttpRequests(regles -> regles
                    .requestMatchers(HttpMethod.GET, "/api/etat").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/connexion").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/auth/moi").authenticated()
                    .requestMatchers(HttpMethod.POST, "/api/auth/deconnexion").authenticated()
                    .requestMatchers(HttpMethod.GET, "/api/admin/verification")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/catalogue/**")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/utilisateurs", "/api/utilisateurs/**")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/achats", "/api/achats/**")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/stock", "/api/stock/**")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/ventes", "/api/ventes/**")
                        .hasAuthority("ADMINISTRATION")
                    .requestMatchers("/api/gestion", "/api/gestion/**")
                        .hasAuthority("ADMINISTRATION")
                    .anyRequest().denyAll())
            .addFilterBefore(
                    new FiltreJeton(jetonService),
                    UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static class FiltreJeton extends OncePerRequestFilter {

        private final JetonService jetonService;

        private FiltreJeton(JetonService jetonService) {
            this.jetonService = jetonService;
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest requete,
                HttpServletResponse reponse,
                FilterChain chaine) throws ServletException, IOException {

            String authorization = requete.getHeader("Authorization");

            if (authorization != null && authorization.startsWith("Bearer ")) {
                String jeton = authorization.substring(7);

                jetonService.authentifier(jeton).ifPresent(authentification -> {
                    var contexte = SecurityContextHolder.createEmptyContext();
                    contexte.setAuthentication(authentification);
                    SecurityContextHolder.setContext(contexte);
                });
            }

            chaine.doFilter(requete, reponse);
        }
    }
}