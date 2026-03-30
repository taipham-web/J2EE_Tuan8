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

@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @GetMapping
    public String cartPage(HttpSession session, Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            model.addAttribute("cartItems", java.util.List.of());
            model.addAttribute("cartTotal", java.math.BigDecimal.ZERO);
            model.addAttribute("cartCount", 0L);
            return "cart/list";
        }

        model.addAttribute("cartItems", cartService.getCartItems(userId));
        model.addAttribute("cartTotal", cartService.getCartTotal(userId));
        model.addAttribute("cartCount", cartService.countItems(userId));
        return "cart/list";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam("productId") Long productId,
                            @RequestParam(value = "quantity", defaultValue = "1") Integer quantity,
                            @RequestParam(value = "redirect", required = false) String redirect,
                            HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        cartService.addToCart(userId, productId, quantity == null ? 1 : quantity);
        if (redirect != null && !redirect.isBlank()) {
            return "redirect:" + redirect;
        }
        return "redirect:/cart";
    }

    @PostMapping("/update")
    public String updateQuantity(@RequestParam("productId") Long productId,
                                 @RequestParam("quantity") Integer quantity,
                                 HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        cartService.updateQuantity(userId, productId, quantity == null ? 1 : quantity);
        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String removeItem(@RequestParam("productId") Long productId,
                             HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        cartService.removeItem(userId, productId);
        return "redirect:/cart";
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
