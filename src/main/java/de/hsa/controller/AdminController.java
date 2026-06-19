package de.hsa.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import de.hsa.model.Meme;
import de.hsa.model.User;
import de.hsa.service.MemeService;
import de.hsa.service.UserService;
import jakarta.servlet.http.HttpSession;

/**
 * Controller that provides endpoints for all admin actions
 */
@Controller
public class AdminController {

    private final UserService userService;
    private final MemeService memeService;

    public AdminController(UserService userService, MemeService memeService) {
        this.userService = userService;
        this.memeService = memeService;
    }

    /*
     * Deletes user with given id
     *
     * Redirects to dashboard
     */
    @PostMapping("/user/{userId}/delete")
    public String deleteUser(@PathVariable Long userId, HttpSession session) {
        User currentUser = (User) session.getAttribute("user");
        if (isAdmin(currentUser)) {
            userService.deleteUser(userId);
        }
        return "redirect:/dashboard";
    }

    /*
     * Deletes meme with given id
     *
     * Redirects to dashboard
     */
    @PostMapping("/memes/{memeId}/delete")
    public String deleteMeme(@PathVariable Long memeId, HttpSession session) {
        User currentUser = (User) session.getAttribute("user");
        Meme meme = memeService.getMeme(memeId);

        // FIX (Broken Access Control, Folie 86/87): Null-sichere Autorisierung. Nur Admins oder
        // der Ersteller duerfen loeschen.
        if (currentUser != null && meme != null && (isAdmin(currentUser) || isCurrentUser(currentUser, meme))) {
            memeService.deleteMeme(memeId);
        }

        return "redirect:/dashboard";
    }

    /*
     * Makes user with given id an admin
     */
    @PostMapping("/user/{userId}/make-admin")
    public String makeAdmin(@PathVariable Long userId , HttpSession session ) {
        User currentUser = (User) session.getAttribute("user");

        if(isAdmin(currentUser)){
            userService.makeAdmin(userId);
        }
        else {
            return "redirect:/dashboard?error=unauthorized";
        }

        return "redirect:/dashboard";
    }

    /*
     * Helper method to check if user is an admin
     */
    private boolean isAdmin(User user) {
        // FIX (Broken Access Control, Folie 86): Null-Check zuerst (vorher wurde user.getRole()
        // vor dem Null-Check dereferenziert -> NPE/500 statt sauberer Ablehnung).
        return user != null && "ADMIN".equals(user.getRole());
    }


    private boolean isCurrentUser(User user, Meme meme) {
        // FIX (Broken Access Control): Null-sicher (Meme kann einen null-Creator haben).
        if (user == null || meme == null || meme.getCreator() == null) {
            return false;
        }
        return meme.getCreator().getId().equals(user.getId());
    }

}
