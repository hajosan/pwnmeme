package de.hsa.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/*
 * Zentrale Spring-Security-Konfiguration (Folie 86: "Frameworks (Spring Security)").
 *
 * - Broken Access Control / Deny-by-default (Folie 86): der AuthInterceptor erzwingt fuer
 *   geschuetzte Pfade eine gueltige Session (die Authentifizierung laeuft session-basiert).
 * - Content-Security-Policy (Folie 130) als Security-Header.
 *
 * Bewusst NICHT enthalten (kein Folien-Thema): explizite CSRF-Token. Die gelehrte cookie-seitige
 * CSRF-Gegenmassnahme ist SameSite=Strict (Folie 131, in application.properties gesetzt); deshalb
 * wird Spring Securitys CSRF hier deaktiviert (sonst muessten alle Formulare Token mitsenden).
 */
@Configuration
public class SecurityConfig implements WebMvcConfigurer {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Autorisierung uebernimmt der AuthInterceptor (session-basiert) -> Spring Security blockt nichts.
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            // CSRF: siehe Klassen-Kommentar (SameSite=Strict statt Token).
            .csrf(AbstractHttpConfigurer::disable)
            // Eigene Login-/Logout-Mechanik der App -> Spring-Security-Varianten deaktivieren.
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            // FIX (CSP, Folie 130): Content-Security-Policy als Security-Header. frame-ancestors 'none'
            // verhindert Einbetten in fremde Frames. script-src OHNE 'unsafe-inline' (das Inline-Skript
            // wurde nach /js/create.js ausgelagert) -> injizierte Inline-Skripte werden vom Browser
            // blockiert. style-src behaelt 'unsafe-inline' fuer die vorhandenen Inline-Styles; https:
            // laesst die CDN-Ressourcen (Bootstrap/jQuery) zu.
            .headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; " +
                        "script-src 'self' https:; " +
                        "style-src 'self' 'unsafe-inline' https:; " +
                        "img-src 'self' data: https:; " +
                        "font-src 'self' https: data:; " +
                        "frame-ancestors 'none'; " +
                        "object-src 'none'")));

        return http.build();
    }

    // FIX (Broken Access Control / Deny-by-default, Folie 86): Interceptor fuer die geschuetzten Pfade
    // registrieren. (WebConfig wurde hier integriert, um eine zusaetzliche Datei zu sparen.)
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AuthInterceptor())
                .addPathPatterns("/create/**", "/dashboard", "/user/**", "/memes/*/delete");
    }
}
