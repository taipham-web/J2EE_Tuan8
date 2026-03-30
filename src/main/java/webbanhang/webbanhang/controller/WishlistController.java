package webbanhang.webbanhang.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import webbanhang.webbanhang.service.CartService;
import webbanhang.webbanhang.service.WishlistService;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    @Autowired
    private WishlistService wishlistService;

    @Autowired
    private CartService cartService;

    @GetMapping
    public String wishlistPage(HttpSession session, Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        model.addAttribute("wishlistItems", wishlistService.getWishlistItems(userId));
        model.addAttribute("wishlistCount", wishlistService.countItems(userId));
        model.addAttribute("cartCount", cartService.countItems(userId));
        return "wishlist/list";
    }

    @PostMapping("/add")
    public String addToWishlist(@RequestParam("productId") Long productId,
                                @RequestParam(value = "redirect", required = false) String redirect,
                                HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        wishlistService.addToWishlist(userId, productId);
        if (redirect != null && !redirect.isBlank()) {
            return "redirect:" + redirect;
        }
        return "redirect:/wishlist";
    }

    @PostMapping("/remove")
    public String removeFromWishlist(@RequestParam("productId") Long productId,
                                     @RequestParam(value = "redirect", required = false) String redirect,
                                     HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        wishlistService.removeFromWishlist(userId, productId);
        if (redirect != null && !redirect.isBlank()) {
            return "redirect:" + redirect;
        }
        return "redirect:/wishlist";
    }

    private Long getCurrentUserId(HttpSession session) {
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
