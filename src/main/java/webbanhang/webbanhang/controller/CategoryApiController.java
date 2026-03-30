package webbanhang.webbanhang.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import webbanhang.webbanhang.service.CategoryService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/categories")
public class CategoryApiController {

    @Autowired
    private CategoryService categoryService;

    @GetMapping("/menu")
    public List<Map<String, Object>> menuCategories() {
        return categoryService.getAllCategories().stream()
                .map(category -> Map.<String, Object>of(
                        "id", category.getId(),
                        "name", category.getName() == null ? "Category" : category.getName()
                ))
                .collect(Collectors.toList());
    }
}
