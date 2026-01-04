package hanu.fit.se2.controller;

import hanu.fit.se2.Service.CategoryService;
import hanu.fit.se2.dto.CategoryDTO;
import hanu.fit.se2.model.Category;
import hanu.fit.se2.repository.CategoryRepository;
import jakarta.validation.Valid;
import org.hashids.Hashids;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/category")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private CategoryRepository categoryRepository;
    @Autowired
    private Hashids hashids;

    @GetMapping("/list")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String listCategories(Model model,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 @RequestParam(required = false) List<String> attribute,
                                 @RequestParam(required = false) List<String> order) {

        // Create sort object based on attributes and orders
        Sort sort = Sort.by("createdAt").descending(); // Default sort

        if (attribute != null && !attribute.isEmpty()) {
            List<Sort.Order> orders = new ArrayList<>();
            for (int i = 0; i < attribute.size(); i++) {
                String sortAttribute = attribute.get(i);
                String sortOrder = (i < order.size()) ? order.get(i) : "asc";

                Sort.Direction direction = sortOrder.equalsIgnoreCase("desc") ?
                        Sort.Direction.DESC : Sort.Direction.ASC;

                orders.add(new Sort.Order(direction, sortAttribute));
            }
            sort = Sort.by(orders);
        }

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Category> categoryPage = categoryService.findAll(pageable);

        List<CategoryDTO> encodedCategories = categoryPage.getContent().stream().map(category -> {
            CategoryDTO dto = new CategoryDTO();
            dto.setEncodedId(hashids.encode(category.getId()));
            dto.setName(category.getName());
            dto.setDescription(category.getDescription());
            dto.setStatus(category.getStatus());
            dto.setCreatedAt(category.getCreatedAt());
            dto.setUpdatedAt(category.getUpdatedAt());
            return dto;
        }).collect(Collectors.toList());

        model.addAttribute("categoryPage", new PageImpl<>(encodedCategories, categoryPage.getPageable(), categoryPage.getTotalElements()));
        return "Category/categoryList";
    }


    @GetMapping(value = "add")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String getAddCategoryForm(Model model) {
        model.addAttribute("category", new Category());
        return "Category/addCategory";
    }

    @GetMapping(value = "update/{encodedId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String getUpdateCategoryForm(@PathVariable("encodedId") String encodedId, Model model) {
        long[] decodedId = hashids.decode(encodedId);
        if (decodedId.length == 0) {
            model.addAttribute("errorMessage", "Invalid category ID");
            return "Category/categoryList";
        }

        Long categoryId = decodedId[0]; // Extract actual ID
        Category category = categoryRepository.findById(categoryId).orElse(null);
        if (category == null) {
            model.addAttribute("errorMessage", "Category not found");
            return "Category/categoryList";
        }

        model.addAttribute("category", category);
        return "Category/updateCategory";
    }


    @PostMapping(value = "save")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String saveCategory(@Valid @ModelAttribute Category category, BindingResult result, Model model) {
        // If there are validation errors (e.g., empty name or invalid size)
        if (result.hasErrors()) {
            model.addAttribute("category", category);
            return "Category/addCategory";
        }

        // Check if the category name is already taken
        Optional<Category> duplicateCategoryOpt = categoryRepository.findByName(category.getName());
        if (duplicateCategoryOpt.isPresent()) {
            model.addAttribute("error", "Category name is already taken");
            model.addAttribute("category", category); // Re-populate the form with the entered data
            return "Category/addCategory"; // Return to the add form with the error
        }

        // If this is a new category, set the createdAt timestamp
        if (category.getId() == null) {
            category.setCreatedAt(LocalDateTime.now());
        }

        // Save the new category
        categoryRepository.save(category);

        // Redirect to the category list after successful save
        return "redirect:/category/list";
    }


    @PostMapping(value = "update")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String updateCategory(@Valid @ModelAttribute Category category, BindingResult result, Model model) {
        // If there are validation errors (e.g., empty name or invalid size)
        if (result.hasErrors()) {
            model.addAttribute("category", category);
            return "Category/updateCategory";
        }

        // Find the existing category by ID
        Optional<Category> existingCategoryOpt = categoryRepository.findById(category.getId());
        if (!existingCategoryOpt.isPresent()) {
            model.addAttribute("error", "Category not found");
            return "Error/error";
        }

        // Check if the category name is already taken by another category
        Optional<Category> duplicateCategoryOpt = categoryRepository.findByName(category.getName());
        if (duplicateCategoryOpt.isPresent() && !duplicateCategoryOpt.get().getId().equals(category.getId())) {
            model.addAttribute("error", "Category name is already taken");
            model.addAttribute("category", category); // Re-populate the form with the entered data
            return "Category/updateCategory"; // Return to the update form with the error
        }

        // Update the existing category details
        Category existingCategory = existingCategoryOpt.get();
        existingCategory.setName(category.getName());
        existingCategory.setDescription(category.getDescription());
        existingCategory.setStatus(category.getStatus());
        existingCategory.setUpdatedAt(LocalDateTime.now());

        // Save the updated category
        categoryRepository.save(existingCategory);

        // Redirect to the category list after successful update
        return "redirect:/category/list";
    }

}