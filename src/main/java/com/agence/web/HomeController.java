package com.agence.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Page d'accueil (maquette §4.5 : bandeau, cartes d'acces aux espaces).
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String accueil() {
        return "home";
    }

    /** Ecran de connexion (filtre Spring Security). */
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
