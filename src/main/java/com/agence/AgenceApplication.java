package com.agence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Point d'entree de l'application de gestion d'agence immobiliere.
 *
 * <p>Deux modes d'execution :</p>
 * <ul>
 *   <li><b>Tomcat 10 externe (IntelliJ)</b> : le projet est empaquete en WAR
 *       et deploye sur le serveur configure dans l'IDE — c'est le mode
 *       de reference du projet (cf. cahier des charges §4.2) ;</li>
 *   <li><b>Execution embarquee</b> : {@code mvn spring-boot:run} demarre un
 *       Tomcat embarque pour les tests rapides.</li>
 * </ul>
 */
@SpringBootApplication
public class AgenceApplication extends SpringBootServletInitializer {

    /** Obligatoire pour le deployement sur Tomcat externe (racine du WAR). */
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(AgenceApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(AgenceApplication.class, args);
    }
}
