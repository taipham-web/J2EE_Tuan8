package webbanhang.webbanhang.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import webbanhang.webbanhang.entity.Product;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.entity.WishlistItem;
import webbanhang.webbanhang.repository.WishlistItemRepository;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class WishlistService {

    @Autowired
    private WishlistItemRepository wishlistItemRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ProductService productService;

    public List<WishlistItem> getWishlistItems(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        return wishlistItemRepository.findByUserIdOrderByIdDesc(userId);
    }

    public long countItems(Long userId) {
        if (userId == null) {
            return 0L;
        }
        return wishlistItemRepository.countByUserId(userId);
    }

    public Set<Long> getWishlistedProductIds(Long userId) {
        return getWishlistItems(userId)
                .stream()
                .map(item -> item.getProduct() != null ? item.getProduct().getId() : null)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
    }

    public boolean isWishlisted(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return false;
        }
        return wishlistItemRepository.findByUserIdAndProductId(userId, productId).isPresent();
    }

    @Transactional
    public void addToWishlist(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return;
        }

        if (wishlistItemRepository.findByUserIdAndProductId(userId, productId).isPresent()) {
            return;
        }

        User user = userService.getUserById(userId).orElse(null);
        Product product = productService.getProductById(productId).orElse(null);
        if (user == null || product == null) {
            return;
        }

        WishlistItem item = new WishlistItem();
        item.setUser(user);
        item.setProduct(product);
        wishlistItemRepository.save(item);
    }

    @Transactional
    public void removeFromWishlist(Long userId, Long productId) {
        if (userId == null || productId == null) {
            return;
        }
        wishlistItemRepository.deleteByUserIdAndProductId(userId, productId);
    }
}
