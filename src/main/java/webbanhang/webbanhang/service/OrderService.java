package webbanhang.webbanhang.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import webbanhang.webbanhang.dto.CheckoutForm;
import webbanhang.webbanhang.entity.CartItem;
import webbanhang.webbanhang.entity.Order;
import webbanhang.webbanhang.entity.OrderItem;
import webbanhang.webbanhang.entity.User;
import webbanhang.webbanhang.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private CartService cartService;

    @Transactional
    public Order placeOrder(Long userId, CheckoutForm form) {
        if (userId == null) {
            throw new IllegalArgumentException("User khong hop le");
        }

        User user = userService.getUserById(userId).orElse(null);
        if (user == null) {
            throw new IllegalArgumentException("Khong tim thay nguoi dung");
        }

        List<CartItem> cartItems = cartService.getCartItems(userId);
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("Gio hang trong");
        }

        BigDecimal totalAmount = cartItems.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order();
        order.setUser(user);
        order.setReceiverName(form.getReceiverName());
        order.setReceiverPhone(form.getReceiverPhone());
        order.setReceiverEmail(form.getReceiverEmail());
        order.setShippingAddress(form.getShippingAddress());
        order.setNote(form.getNote());
        order.setPaymentMethod(form.getPaymentMethod());
        order.setOrderStatus("PENDING_CONFIRMATION");
        order.setPaymentStatus("PENDING");
        order.setTotalAmount(totalAmount);

        for (CartItem cartItem : cartItems) {
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(cartItem.getProduct());
            orderItem.setProductName(cartItem.getProduct() == null ? "San pham" : cartItem.getProduct().getName());
            orderItem.setUnitPrice(cartItem.getProduct() == null || cartItem.getProduct().getPrice() == null
                    ? BigDecimal.ZERO
                    : cartItem.getProduct().getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setLineTotal(cartItem.getLineTotal());
            order.getItems().add(orderItem);
        }

        Order savedOrder = orderRepository.save(order);
        cartService.clearCart(userId);
        return savedOrder;
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return orderRepository.findWithItemsByUserIdOrderByCreatedAtDesc(userId);
    }
}
