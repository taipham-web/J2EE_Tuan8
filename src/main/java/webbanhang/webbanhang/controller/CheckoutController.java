package webbanhang.webbanhang.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import webbanhang.webbanhang.dto.CheckoutForm;
import webbanhang.webbanhang.entity.Order;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.service.CartService;
import webbanhang.webbanhang.service.OrderService;
import webbanhang.webbanhang.service.UserService;

@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserService userService;

    @GetMapping
    public String checkoutPage(HttpSession session, Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        if (cartService.getCartItems(userId).isEmpty()) {
            return "redirect:/cart";
        }

        if (!model.containsAttribute("checkoutForm")) {
            CheckoutForm form = new CheckoutForm();
            User user = userService.getUserById(userId).orElse(null);
            if (user != null) {
                form.setReceiverName(user.getFullName());
                form.setReceiverEmail(user.getEmail());
            }
            form.setPaymentMethod("COD");
            model.addAttribute("checkoutForm", form);
        }

        model.addAttribute("cartItems", cartService.getCartItems(userId));
        model.addAttribute("cartTotal", cartService.getCartTotal(userId));
        model.addAttribute("cartCount", cartService.countItems(userId));
        return "checkout/index";
    }

    @PostMapping("/place-order")
    public String placeOrder(@Valid @ModelAttribute("checkoutForm") CheckoutForm checkoutForm,
                             BindingResult bindingResult,
                             HttpSession session,
                             Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        if (cartService.getCartItems(userId).isEmpty()) {
            return "redirect:/cart";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("cartItems", cartService.getCartItems(userId));
            model.addAttribute("cartTotal", cartService.getCartTotal(userId));
            model.addAttribute("cartCount", cartService.countItems(userId));
            return "checkout/index";
        }

        try {
            Order order = orderService.placeOrder(userId, checkoutForm);
            return "redirect:/checkout/success?orderId=" + order.getId();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            model.addAttribute("cartItems", cartService.getCartItems(userId));
            model.addAttribute("cartTotal", cartService.getCartTotal(userId));
            model.addAttribute("cartCount", cartService.countItems(userId));
            model.addAttribute("checkoutError", ex.getMessage());
            return "checkout/index";
        }
    }

    @GetMapping("/success")
    public String checkoutSuccess(@RequestParam("orderId") Long orderId,
                                  HttpSession session,
                                  Model model) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return "redirect:/auth/login?error=1";
        }

        model.addAttribute("orderId", orderId);
        model.addAttribute("cartCount", cartService.countItems(userId));
        return "checkout/success";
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
