package hanu.fit.se2.controller;

import hanu.fit.se2.Service.FileStorageService;
import hanu.fit.se2.Service.UserService;
import hanu.fit.se2.model.Book;
import hanu.fit.se2.model.User.Role;
import hanu.fit.se2.model.User.User;
import hanu.fit.se2.repository.RoleRepository;
import hanu.fit.se2.repository.UserRepository;
import org.hashids.Hashids;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.validation.FieldError;
import java.util.ArrayList;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private Hashids hashids;

    @Autowired
    private UserService userService;

    @GetMapping(value = "list")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String userPage(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "5") int size,
                           @RequestParam(required = false) List<String> attribute,
                           @RequestParam(required = false) List<String> order,
                           Model model) {

        // Create sort object based on attributes and orders
        Sort sort = Sort.unsorted();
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

        Page<User> userPage = userService.getPaginatedUser(PageRequest.of(page, size, sort));

        model.addAttribute("userPage", userPage);
        model.addAttribute("hashids", hashids);

        // Add sort parameters to model for pagination links
        model.addAttribute("sortParams", getSortQueryString(attribute, order));

        return "User/userList";
    }

    // Helper method to create sort query string
    private String getSortQueryString(List<String> attributes, List<String> orders) {
        if (attributes == null || attributes.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < attributes.size(); i++) {
            if (i > 0) sb.append("&");
            sb.append("attribute=").append(attributes.get(i));
            if (i < orders.size()) {
                sb.append("&order=").append(orders.get(i));
            } else {
                sb.append("&order=asc");
            }
        }
        return sb.toString();
    }

    @GetMapping(value = "detail/{encodedId}")
    public String userDetail(@PathVariable("encodedId") String encodedId, Model model) {
        long[] decodedId = hashids.decode(encodedId);
        if (decodedId.length == 0) {
            model.addAttribute("errorMessage", "Invalid user ID");
            return "User/userList";
        }

        Long userId = decodedId[0];
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isProvider = auth.getAuthorities().stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_PROVIDER"));

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            model.addAttribute("errorMessage", "User not found");
            return "User/userList";
        }

        if (isProvider && !auth.getName().equals(user.getUsername())) {
            model.addAttribute("errorMessage", "You are not authorized to view this page.");
            return "redirect:/book/list";
        }

        model.addAttribute("user", user);
        model.addAttribute("encodedId", encodedId);

        return "User/userDetail";
    }

    @GetMapping("/add")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String addUser(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("roles", roleRepository.findAll());

        return "User/userAdd";
    }

    @GetMapping(value = "update/{encodedId}")
    public String userUpdate(@PathVariable("encodedId") String encodedId, Model model) {
        long[] decodedId = hashids.decode(encodedId);
        if (decodedId.length == 0) {
            model.addAttribute("errorMessage", "Invalid user ID");
            return "User/userList";
        }

        Long userId = decodedId[0];

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isProvider = auth.getAuthorities().stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_PROVIDER"));

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            model.addAttribute("errorMessage", "User not found");
            return "User/userList";
        }

        if (isProvider && !auth.getName().equals(user.getUsername())) {
            model.addAttribute("errorMessage", "You are not authorized to view this page.");
            return "redirect:/book/list";
        }

        List<Book> books = user.getBooks();
        if (books != null && !books.isEmpty()) {
            model.addAttribute("books", books);
        }

        model.addAttribute("user", user);
        model.addAttribute("encodedId", encodedId);
        model.addAttribute("roles", roleRepository.findAll());

        return "User/userUpdate";
    }

    @PostMapping("/save")
    public String saveUser(@Validated(User.CreateValidation.class) @ModelAttribute("user") User user, BindingResult result,
                           @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
                           @RequestParam(value = "roleId", required = false) Long roleId,
                           Model model) {

        if (result.hasErrors()) {
            result.getAllErrors().forEach(error -> {
                System.out.println("Field: " + ((FieldError) error).getField());
                System.out.println("Message: " + error.getDefaultMessage());
            });
            model.addAttribute("user", user);
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userAdd";
        }

        if (roleId == null) {
            result.rejectValue("role", "error.role", "Role is required");
            model.addAttribute("user", user);
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userAdd";
        }

        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            result.rejectValue("username", "error.username", "Username already exists");
            result.getAllErrors().forEach(error -> {
                System.out.println("Field: " + ((FieldError) error).getField());
                System.out.println("Message: " + error.getDefaultMessage());
            });
            model.addAttribute("user", user);
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userAdd";
        }

        if (user.getEmail() != null && !user.getEmail().isEmpty() && userRepository.findByEmail(user.getEmail()).isPresent()) {
            result.rejectValue("email", "error.email", "Email already exists");
            result.getAllErrors().forEach(error -> {
                System.out.println("Field: " + ((FieldError) error).getField());
                System.out.println("Message: " + error.getDefaultMessage());
            });
            model.addAttribute("user", user);
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userAdd";
        }

        if (profileImage != null && !profileImage.isEmpty()) {
            try {
                Path uploadPath = fileStorageService.getFileStorageLocation();
                String fileName = System.currentTimeMillis() + "_" + profileImage.getOriginalFilename();
                try (InputStream inputStream = profileImage.getInputStream()) {
                    Path filePath = uploadPath.resolve(fileName);
                    Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
                user.setAvatar(fileName);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        Role role = roleRepository.findById(roleId).orElse(null);
        if (role == null) {
            result.rejectValue("role", "error.role", "Invalid role selected");
            model.addAttribute("roles", roleRepository.findAll());
            model.addAttribute("user", user);
            return "User/userAdd";
        }
        user.setCreatedAt(LocalDateTime.now());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole(role);
        userRepository.save(user);

        model.addAttribute("user", new User());
        model.addAttribute("roles", roleRepository.findAll());
        model.addAttribute("success", true);
        return "redirect:/user/list";
    }

    @PostMapping("/update")
    public String updateUser(@Validated(User.UpdateValidation.class) @ModelAttribute("user") User user, BindingResult result,
                             @RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
                             @RequestParam(value = "roleId", required = false) Long roleId,
                             @RequestParam(value = "changePassword", required = false) Boolean changePassword,
                             @RequestParam(value = "currentPassword", required = false) String currentPassword,
                             @RequestParam(value = "confirmPassword", required = false) String confirmPassword,
                             Model model) {

        // Remove password validation errors if not changing password
        if (changePassword == null || !changePassword) {
            List<FieldError> passwordErrors = new ArrayList<>();
            for (FieldError error : result.getFieldErrors()) {
                if (error.getField().equals("password")) {
                    passwordErrors.add(error);
                }
            }
            for (FieldError error : passwordErrors) {
                result.getFieldErrors().remove(error);
            }
        }

        if (result.hasErrors()) {
            result.getAllErrors().forEach(error -> {
                System.out.println("Field: " + (error instanceof FieldError ? ((FieldError) error).getField() : "Global"));
                System.out.println("Message: " + error.getDefaultMessage());
            });
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        if (user.getId() == null) {
            result.reject("error.user", "User id is missing");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        Optional<User> existingUserOpt = userRepository.findById(user.getId());
        if (!existingUserOpt.isPresent()) {
            result.reject("error.user", "User not found");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }
        User existingUser = existingUserOpt.get();

        Optional<User> userByUsername = userRepository.findByUsername(user.getUsername());
        if (userByUsername.isPresent() && !userByUsername.get().getId().equals(user.getId())) {
            result.rejectValue("username", "error.username", "Username already exists");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        Optional<User> userByEmail = userRepository.findByEmail(user.getEmail());
        if (user.getEmail() != null && !user.getEmail().isEmpty() &&
                userByEmail.isPresent() && !userByEmail.get().getId().equals(user.getId())) {
            result.rejectValue("email", "error.email", "Email already exists");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        // Handle password change
        if (Boolean.TRUE.equals(changePassword) && user.getPassword() != null && !user.getPassword().isEmpty()) {
            // Verify current password
            if (currentPassword == null || currentPassword.isEmpty()) {
                model.addAttribute("error", "Current password is required");
                model.addAttribute("roles", roleRepository.findAll());
                model.addAttribute("user", user);
                return "User/userUpdate";
            }

            // Check if current password matches
            if (!passwordEncoder.matches(currentPassword, existingUser.getPassword())) {
                model.addAttribute("error", "Current password is incorrect");
                model.addAttribute("roles", roleRepository.findAll());
                model.addAttribute("user", user);
                return "User/userUpdate";
            }

            // Validate new password format
            if (!user.getPassword().matches("^(?=.*\\d)(?=.*[A-Z]).{6,60}$")) {
                model.addAttribute("error", "Password must be 6-60 characters and contain at least 1 digit and 1 uppercase letter");
                model.addAttribute("roles", roleRepository.findAll());
                model.addAttribute("user", user);
                return "User/userUpdate";
            }

            // Validate password confirmation
            if (!user.getPassword().equals(confirmPassword)) {
                model.addAttribute("error", "Passwords do not match");
                model.addAttribute("roles", roleRepository.findAll());
                model.addAttribute("user", user);
                return "User/userUpdate";
            }

            // Encode the new password
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            // Keep existing password
            user.setPassword(existingUser.getPassword());
        }

        if (profileImage != null && !profileImage.isEmpty()) {
            try {
                Path uploadPath = fileStorageService.getFileStorageLocation();
                String fileName = System.currentTimeMillis() + "_" + profileImage.getOriginalFilename();
                try (InputStream inputStream = profileImage.getInputStream()) {
                    Path filePath = uploadPath.resolve(fileName);
                    Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
                user.setAvatar(fileName);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            // Keep the existing avatar if no new image is uploaded
            user.setAvatar(existingUser.getAvatar());
        }

        if (roleId == null) {
            result.rejectValue("role", "error.role", "Role is required");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        Role role = roleRepository.findById(roleId).orElse(null);
        if (role == null) {
            result.rejectValue("role", "error.role", "Invalid role selected");
            model.addAttribute("roles", roleRepository.findAll());
            return "User/userUpdate";
        }

        user.setRole(role);
        user.setUpdatedAt(LocalDateTime.now());

        // Preserve existing data that shouldn't be changed
        user.setCreatedAt(existingUser.getCreatedAt());
        user.setBooks(existingUser.getBooks());

        userRepository.save(user);

        model.addAttribute("success", true);
        model.addAttribute("roles", roleRepository.findAll());
        model.addAttribute("user", user);
        return "redirect:/user/list";
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String searchUsers(@RequestParam("userQuery") String query,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "5") int size,
                              @RequestParam(required = false) List<String> attribute,
                              @RequestParam(required = false) List<String> order,
                              Model model) {

        // Create sort object based on attributes and orders
        Sort sort = Sort.unsorted();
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

        Page<User> userPage = userService.searchUsers(query, page, size, sort);
        model.addAttribute("userPage", userPage);
        model.addAttribute("hashids", hashids);
        model.addAttribute("query", query);

        // Add sort parameters to model for pagination links
        model.addAttribute("sortParams", getSortQueryString(attribute, order));

        return "User/userList";
    }
}