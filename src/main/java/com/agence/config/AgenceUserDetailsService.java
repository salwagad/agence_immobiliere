package com.agence.config;

import com.agence.model.Utilisateur;
import com.agence.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Authentification fondee sur la base de donnees (table {@code utilisateur}).
 *
 * <p>RG14 : le mot de passe est compare sous forme de hash BCrypt,
 * jamais en clair. Le role de l'utilisateur (CLIENT / PROPRIETAIRE /
 * ADMIN) est converti en autorite {@code ROLE_xxx} exploitee par le SGRF
 * ({@code hasRole("PROPRIETAIRE")}...).</p>
 *
 * <p>La definition de ce bean désactive automatiquement le compte
 * « user » genere par Spring Security en developpement.</p>
 */
@Service
public class AgenceUserDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurs;

    public AgenceUserDetailsService(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Utilisateur u = utilisateurs.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Aucun compte avec l'adresse : " + email));

        if (!u.isActif()) {
            throw new UsernameNotFoundException(
                    "Compte desactive : " + email);
        }

        // .roles("AGENT") genere l'autorite ROLE_AGENT (SGRF de SecurityConfig)
        return User.builder()
                .username(u.getEmail())
                .password(u.getMotDePasse())   // hash BCrypt deja en base (RG14)
                .roles(u.getRole().name())
                .disabled(!u.isActif())
                .build();
    }
}
