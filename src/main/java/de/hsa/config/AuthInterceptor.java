package de.hsa.config;

import de.hsa.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

/*
 * FIX (Broken Access Control / "Deny by default", Folie 86):
 * Erzwingt fuer geschuetzte Pfade eine gueltige Session, statt sich auf vereinzelte Controller-Checks
 * zu verlassen. Admin-Pfade (/user/**) erfordern zusaetzlich die Rolle ADMIN.
 *
 * Registriert in SecurityConfig fuer: Meme-Erstellung, Dashboard, Admin-Aktionen, Meme-Loeschen.
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        String role = session != null ? (String) session.getAttribute("role") : null;

        // Nicht eingeloggt -> zum Login.
        if (user == null) {
            response.sendRedirect("/login");
            return false;
        }

        // Admin-geschuetzte Pfade erfordern die Rolle ADMIN (verhindert Privilege Escalation).
        String path = request.getRequestURI();
        if (path.startsWith("/user/") && !"ADMIN".equals(role)) {
            response.sendRedirect("/dashboard?error=unauthorized");
            return false;
        }

        return true;
    }
}
