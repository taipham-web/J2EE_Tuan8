package webbanhang.webbanhang.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import webbanhang.webbanhang.service.CartService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    @Autowired
    private CartService cartService;

    @PostMapping("/items")
    public ResponseEntity<?> addItem(@RequestBody CartItemPayload payload, HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return unauthorized();
        }

        if (payload == null || payload.productId == null) {
            return badRequest("productId khong hop le");
        }

        int quantity = payload.quantity == null ? 1 : payload.quantity;
        cartService.addToCart(userId, payload.productId, quantity);
        return okResponse("Da them vao gio hang", userId);
    }

    @PutMapping("/items/{productId}")
    public ResponseEntity<?> updateItem(@PathVariable Long productId,
                                        @RequestBody CartItemPayload payload,
                                        HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return unauthorized();
        }

        int quantity = payload == null || payload.quantity == null ? 1 : payload.quantity;
        cartService.updateQuantity(userId, productId, quantity);
        return okResponse("Da cap nhat gio hang", userId);
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<?> removeItem(@PathVariable Long productId, HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return unauthorized();
        }

        cartService.removeItem(userId, productId);
        return okResponse("Da xoa san pham", userId);
    }

    @PostMapping("/sync")
    public ResponseEntity<?> syncGuestCart(@RequestBody CartSyncRequest request, HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return unauthorized();
        }

        int mergedItems = 0;
        List<CartItemPayload> items = request == null ? null : request.items;
        if (items != null) {
            for (CartItemPayload item : items) {
                if (item == null || item.productId == null) {
                    continue;
                }
                int quantity = item.quantity == null ? 1 : item.quantity;
                if (quantity <= 0) {
                    continue;
                }
                cartService.addToCart(userId, item.productId, quantity);
                mergedItems++;
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Dong bo gio hang thanh cong");
        response.put("mergedItems", mergedItems);
        response.put("cartCount", cartService.countItems(userId));
        response.put("cartTotal", cartService.getCartTotal(userId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/summary")
    public ResponseEntity<?> summary(HttpSession session) {
        Long userId = getCurrentUserId(session);
        if (userId == null) {
            return unauthorized();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("cartCount", cartService.countItems(userId));
        response.put("cartTotal", cartService.getCartTotal(userId));
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, Object>> okResponse(String message, Long userId) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", message);
        response.put("cartCount", cartService.countItems(userId));
        BigDecimal cartTotal = cartService.getCartTotal(userId);
        response.put("cartTotal", cartTotal);
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", message);
        return ResponseEntity.badRequest().body(response);
    }

    private ResponseEntity<Map<String, Object>> unauthorized() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Chua dang nhap");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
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

    public static class CartItemPayload {
        public Long productId;
        public Integer quantity;
    }

    public static class CartSyncRequest {
        public List<CartItemPayload> items;
    }
}
