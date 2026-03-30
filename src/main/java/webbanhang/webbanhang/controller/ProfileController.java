package webbanhang.webbanhang.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.service.CartService;
import webbanhang.webbanhang.service.UserService;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    @Autowired
    private UserService userService;

    @Autowired
    private CartService cartService;

    @GetMapping
    public String profile(HttpSession session, Model model) {
        Long currentUserId = getCurrentUserId(session);
        if (currentUserId == null) {
            return "redirect:/auth/login?accessDenied=1";
        }

        User user = userService.getUserById(currentUserId).orElse(null);
        if (user == null) {
            session.invalidate();
            return "redirect:/auth/login?error=1";
        }

        model.addAttribute("user", user);
        model.addAttribute("cartCount", cartService.countItems(currentUserId));
        return "profile/view";
    }

    private Long getCurrentUserId(HttpSession session) {
        if (session == null) {
            return null;
        }

        Object userId = session.getAttribute(AuthController.SESSION_USER_ID);
        if (userId instanceof Long) {
            return (Long) userId;
        }
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        }
        return null;
    }
}