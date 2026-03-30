package webbanhang.webbanhang.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import webbanhang.webbanhang.service.CartService;
import webbanhang.webbanhang.service.OrderService;

@Controller
@RequestMapping("/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @GetMapping
    public String orderHistory(HttpSession session, Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        model.addAttribute("orders", orderService.getOrdersByUserId(userId));
        model.addAttribute("cartCount", cartService.countItems(userId));
        return "orders/list";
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
