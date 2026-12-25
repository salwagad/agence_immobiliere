package com.agence.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Securite de l'application — LOGIQUE SANS INTERMEDIAIRE.
 *
 * <p>Pages publiques : accueil, recherche, fiche annonce, connexion et
 * inscription (consultation anonyme). Ensuite :</p>
 * <ul>
 *   <li>{@code /proprietaire/**} — le proprietaire gere SES annonces ;</li>
 *   <li>{@code /messages/**} — la messagerie, ouverte aux CLIENTS et
 *       PROPRIETAIRES (contact direct) ;</li>
 *   <li>{@code /admin/**} — comptes, moderation, statistiques.</li>
 * </ul>
 *
 * <p>La redirection apres connexion suit le role connecte.</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                        "/", "/recherche", "/biens/**", "/css/**", "/error",
                        "/login", "/inscription", "/uploads/**",
                        "/estimation", "/assistant", "/comparateur",
                        "/presentation/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/proprietaire/**").hasAnyRole("PROPRIETAIRE", "ADMIN")
                .requestMatchers("/messages/**").hasAnyRole("CLIENT", "PROPRIETAIRE")
                .anyRequest().authenticated())
            .formLogin(login -> login
                .loginPage("/login")
                .usernameParameter("email")      // champ du formulaire : name="email"
                .passwordParameter("password")
                // redirection selon le role connecte
                .successHandler((request, response, authentication) -> {
                    boolean admin = authentication.getAuthorities().stream()
                            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
                    boolean proprio = authentication.getAuthorities().stream()
                            .anyMatch(a -> "ROLE_PROPRIETAIRE".equals(a.getAuthority()));
                    String cible = admin ? "/admin"
                            : proprio ? "/proprietaire" : "/recherche";
                    response.sendRedirect(request.getContextPath() + cible);
                })
                .permitAll())
            .logout(logout -> logout
                // les pages utilisent un lien <a href="/logout"> : on accepte
                // GET en plus du POST par defaut (Spring Security 6)
                .logoutRequestMatcher(
                        PathPatternRequestMatcher.withDefaults().matcher("/logout"))
                .logoutSuccessUrl("/login?deconnecte")
                .permitAll());
        return http.build();
    }

    /** Mots de passe haches (BCrypt, irreversible). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
