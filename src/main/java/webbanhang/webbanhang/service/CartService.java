package webbanhang.webbanhang.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import webbanhang.webbanhang.entity.CartItem;
import webbanhang.webbanhang.entity.Product;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.repository.CartItemRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ProductService productService;

    public List<CartItem> getCartItems(Long userId) {
        return cartItemRepository.findByUserIdOrderByIdDesc(userId);
    }

    public long countItems(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return cartItemRepository.countByUserId(userId);
    }

    public BigDecimal getCartTotal(Long userId) {
        return getCartItems(userId).stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void addToCart(Long userId, Long productId, int quantity) {
        if (userId == null || productId == null || quantity <= 0) {
            return;
        }

        User user = userService.getUserById(userId).orElse(null);
        Product product = productService.getProductById(productId).orElse(null);
        if (user == null || product == null) {
            return;
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId).orElse(null);
        if (item == null) {
            item = new CartItem();
            item.setUser(user);
            item.setProduct(product);
            item.setQuantity(quantity);
        } else {
            item.setQuantity(item.getQuantity() + quantity);
        }

        cartItemRepository.save(item);
    }

    @Transactional
    public void updateQuantity(Long userId, Long productId, int quantity) {
        if (userId == null || productId == null) {
            return;
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId).orElse(null);
        if (item == null) {
            return;
        }

        if (quantity <= 0) {
            cartItemRepository.delete(item);
            return;
        }

        item.setQuantity(quantity);
        cartItemRepository.save(item);
    }

    @Transactional
    public void removeItem(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return;
        }
        cartItemRepository.deleteByUserIdAndProductId(userId, productId);
    }

    @Transactional
    public void clearCart(Long userId) {
        if (userId == null) {
            return;
        }
        cartItemRepository.deleteByUserId(userId);
    }
}
