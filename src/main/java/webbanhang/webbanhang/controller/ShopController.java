package webbanhang.webbanhang.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import webbanhang.webbanhang.entity.Category;
import webbanhang.webbanhang.entity.Product;
import webbanhang.webbanhang.service.CategoryService;
import webbanhang.webbanhang.service.CartService;
import webbanhang.webbanhang.service.ProductService;
import webbanhang.webbanhang.service.WishlistService;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/shop")
public class ShopController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CartService cartService;

    @Autowired
    private WishlistService wishlistService;

    @GetMapping
    public String shopHome(@RequestParam(value = "keyword", required = false) String keyword,
                           @RequestParam(value = "categoryId", required = false) Long categoryId,
                           @RequestParam(value = "minPrice", required = false) BigDecimal minPrice,
                           @RequestParam(value = "maxPrice", required = false) BigDecimal maxPrice,
                           @RequestParam(value = "sort", defaultValue = "popular") String sort,
                           @RequestParam(value = "page", defaultValue = "1") int page,
                           @RequestParam(value = "size", defaultValue = "8") int size,
                           HttpSession session,
                           Model model) {
        List<Product> products = productService.getAllProducts();
        List<Category> categories = categoryService.getAllCategories();

        BigDecimal defaultFloor = BigDecimal.ZERO;
        BigDecimal defaultCeil = products.stream()
            .map(Product::getPrice)
            .filter(price -> price != null)
            .max(BigDecimal::compareTo)
            .orElse(BigDecimal.valueOf(10_000_000));

        BigDecimal normalizedMinPrice = minPrice;
        BigDecimal normalizedMaxPrice = maxPrice;
        if (normalizedMinPrice != null && normalizedMaxPrice != null && normalizedMinPrice.compareTo(normalizedMaxPrice) > 0) {
            BigDecimal temp = normalizedMinPrice;
            normalizedMinPrice = normalizedMaxPrice;
            normalizedMaxPrice = temp;
        }

        BigDecimal effectiveMinPrice = normalizedMinPrice != null ? normalizedMinPrice : defaultFloor;
        BigDecimal effectiveMaxPrice = normalizedMaxPrice != null ? normalizedMaxPrice : defaultCeil;

        if (keyword != null && !keyword.isBlank()) {
            String normalizedKeyword = keyword.trim().toLowerCase(Locale.ROOT);
            products = products.stream()
                    .filter(product -> product.getName() != null && product.getName().toLowerCase(Locale.ROOT).contains(normalizedKeyword))
                    .collect(Collectors.toList());
        }

        if (categoryId != null) {
            products = products.stream()
                    .filter(product -> product.getCategory() != null && categoryId.equals(product.getCategory().getId()))
                    .collect(Collectors.toList());
        }

        if (normalizedMinPrice != null) {
            BigDecimal finalNormalizedMinPrice = normalizedMinPrice;
            products = products.stream()
                .filter(product -> product.getPrice() != null && product.getPrice().compareTo(finalNormalizedMinPrice) >= 0)
                .collect(Collectors.toList());
        }

        if (normalizedMaxPrice != null) {
            BigDecimal finalNormalizedMaxPrice = normalizedMaxPrice;
            products = products.stream()
                .filter(product -> product.getPrice() != null && product.getPrice().compareTo(finalNormalizedMaxPrice) <= 0)
                .collect(Collectors.toList());
        }

        Comparator<Product> comparator;
        switch (sort) {
            case "priceAsc":
                comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.naturalOrder()));
                break;
            case "priceDesc":
                comparator = Comparator.comparing(Product::getPrice, Comparator.nullsLast(Comparator.reverseOrder()));
                break;
            case "name":
                comparator = Comparator.comparing(Product::getName, Comparator.nullsLast(String::compareToIgnoreCase));
                break;
            default:
                comparator = Comparator.comparing(Product::getId, Comparator.nullsLast(Comparator.reverseOrder()));
                break;
        }
        products = products.stream().sorted(comparator).collect(Collectors.toList());

        int pageSize = Math.min(8, Math.max(1, size));
        int resultCount = products.size();
        int totalPages = resultCount == 0 ? 1 : (int) Math.ceil((double) resultCount / pageSize);
        int currentPage = Math.min(Math.max(1, page), totalPages);
        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, resultCount);
        List<Product> pageProducts = fromIndex >= resultCount ? List.of() : products.subList(fromIndex, toIndex);
        List<Integer> pageNumbers = IntStream.rangeClosed(1, totalPages).boxed().collect(Collectors.toList());

        model.addAttribute("products", pageProducts);
        model.addAttribute("categories", categories);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("minPrice", normalizedMinPrice);
        model.addAttribute("maxPrice", normalizedMaxPrice);
        model.addAttribute("sort", sort);
        model.addAttribute("resultCount", resultCount);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("pageSize", pageSize);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageNumbers", pageNumbers);
        model.addAttribute("hasPrevious", currentPage > 1);
        model.addAttribute("hasNext", currentPage < totalPages);
        model.addAttribute("priceFloor", defaultFloor);
        model.addAttribute("priceCeil", defaultCeil);
        model.addAttribute("effectiveMinPrice", effectiveMinPrice);
        model.addAttribute("effectiveMaxPrice", effectiveMaxPrice);
        Long currentUserId = getCurrentUserId(session);
        model.addAttribute("cartCount", cartService.countItems(currentUserId));
        model.addAttribute("wishlistedProductIds", wishlistService.getWishlistedProductIds(currentUserId));
        return "shop/list";
    }

    @GetMapping("/products/{id}")
    public String shopProductDetail(@PathVariable Long id, HttpSession session, Model model) {
        Product product = productService.getProductById(id).orElse(null);
        if (product == null) {
            return "redirect:/shop";
        }

        List<Product> relatedProducts = productService.getAllProducts().stream()
                .filter(item -> !item.getId().equals(product.getId()))
                .sorted(Comparator
                        .comparing((Product item) -> item.getCategory() != null && product.getCategory() != null
                                && item.getCategory().getId().equals(product.getCategory().getId()))
                        .reversed()
                        .thenComparing(Product::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(4)
                .collect(Collectors.toList());

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", relatedProducts);
        Long currentUserId = getCurrentUserId(session);
        model.addAttribute("cartCount", cartService.countItems(currentUserId));
        model.addAttribute("isWishlisted", wishlistService.isWishlisted(currentUserId, id));
        return "shop/detail";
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
