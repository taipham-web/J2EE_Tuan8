package webbanhang.webbanhang.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import webbanhang.webbanhang.entity.Product;
import webbanhang.webbanhang.service.ProductService;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductApiController {

    @Autowired
    private ProductService productService;

    @GetMapping("/cart-preview")
    public List<Map<String, Object>> cartPreview(@RequestParam(value = "ids", required = false) List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }

        List<Product> products = productService.getProductsByIds(ids);
        return products.stream().map(product -> Map.<String, Object>of(
                "id", product.getId(),
                "name", product.getName() == null ? "San pham" : product.getName(),
                "price", product.getPrice() == null ? BigDecimal.ZERO : product.getPrice(),
                "image", product.getImage() == null ? "" : product.getImage()
        )).collect(Collectors.toList());
    }
}
