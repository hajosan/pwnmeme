package de.hsa.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import de.hsa.model.User;
import de.hsa.service.UserService;
import jakarta.servlet.http.HttpSession;

/*
 * Controller that provides endpoints for all authentication actions
 */
@Controller
public class AuthController {

    // FIX (SCA / Log4Shell, Folie 163/168): Statt des selbst konfigurierten, verwundbaren
    // log4j-Loggers wird jetzt SLF4J/Logback verwendet.
    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /*
     * Show login page
     */
    @GetMapping("/login")
    public String showLogin() {
        return "login";
    }

    /*
     * Show registration page
     */
    @GetMapping("/register")
    public String showRegister() {
        return "register";
    }

    /*
     * Handle login request
     *
     * Receives username and password from login form as a POST request
     * If user exists, user attributes are set in session
     * and user is redirected to dashboard
     */
    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session) {
        User user = userService.login(username, password);
        if (user != null) {
            // Vulnerable: storing sensitive info in session
            session.setAttribute("user", user);
            session.setAttribute("userId", user.getId());
            session.setAttribute("role", user.getRole());
            return "redirect:/dashboard";
        }
        return "redirect:/login?error";
    }

    /*
     * Handle logout request
     *
     * Invalidates session and redirects to index page
     */
    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    /*
     * Handle registration request
     *
     * Receives username and password from registration form as a POST request
     * If user does not exist, user is created and redirected to login page
     */
    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password) {

        // FIX (Eingabevalidierung, Folie 127/128): Username gegen Allow-List, Passwortlaenge pruefen.
        // Die Allow-List verwirft zugleich Log-/Injection-Sonderzeichen (z. B. ${jndi:...}).
        if (!isValidUsername(username) || password == null || password.length() < 8 || password.length() > 100) {
            logger.warn("Rejected registration with invalid input");
            return "redirect:/register?error";
        }

        logger.info("Trying to register new user");
        userService.registerUser(username, password);
        return "redirect:/login";
    }

    // FIX (Eingabevalidierung, Folie 127/128): Allow-List statt Deny-List.
    private boolean isValidUsername(String username) {
        return username != null && username.matches("[A-Za-z0-9_.-]{3,32}");
    }

}
