package de.hsa.controller;

import de.hsa.model.User;
import de.hsa.service.MemeService;
import de.hsa.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;

/*
 * Controller that provides the dashboard page
 */
@Controller
public class DashboardController {

    private final UserService userService;
    private final MemeService memeService;

    public DashboardController(UserService userService, MemeService memeService) {
        this.userService = userService;
        this.memeService = memeService;
    }

    /*
     * Show dashboard
     *
     * If user is not logged in, redirect to login page
     * If user is an admin, show all users and memes
     * If user is not an admin, show only their memes
     */
    @GetMapping("/dashboard")
    public String showDashboard(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("user");

        // If user is not logged in, redirect to login page
        if (currentUser == null) {
            return "redirect:/login";
        }

        if (isAdmin(session)) {
            model.addAttribute("users", userService.getAllUsers());
            model.addAttribute("memes", memeService.getAllMemes());
            return "dashboard-admin";
        } else {
            // Regular users only see their own memes
            model.addAttribute("memes", memeService.getMemesByCreator(currentUser));
            return "dashboard-user";
        }
    }

    /*
     * Helper method to check if user is an admin
     */
    private boolean isAdmin(HttpSession session) {
        String role = (String) session.getAttribute("role");
        return "ADMIN".equals(role);
    }

}
