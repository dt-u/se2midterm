package hanu.fit.se2.controller;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import hanu.fit.se2.constant.RoleName;
import hanu.fit.se2.model.User.User;
import org.hashids.Hashids;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import hanu.fit.se2.model.Order;
import hanu.fit.se2.repository.BookRepository;
import hanu.fit.se2.repository.CategoryRepository;
import hanu.fit.se2.repository.OrderRepository;
import hanu.fit.se2.repository.UserRepository;

@Controller
public class HomeController {

    @Autowired
    private OrderRepository orderRepo;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private Hashids hashids;

    @GetMapping("/home")
    @PreAuthorize("hasRole('ROLE_ADMIN') or hasRole('ROLE_PROVIDER')")
    public String homePage(Model model, Principal principal) {
        User userIden = userRepository.findByUsername(principal.getName()).orElse(null);
        if (userIden == null) {
            return "redirect:/login";
        }
        boolean isProvider = userIden.getRole().getName() == RoleName.ROLE_PROVIDER;

        // Redirect providers to their book list page
        if (isProvider) {
            String encodedId = hashids.encode(userIden.getId());
            return "redirect:/book/list/" + encodedId;
        }



        // Tổng số liệu
        long totalOrders = orderRepo.count();
        long totalBooks = bookRepository.count();
        long totalUsers = userRepository.count(); // Đổi tên biến thành totalUsers để đồng bộ
        long totalCategories = categoryRepository.count();

        model.addAttribute("totalOrders", totalOrders);
        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalUsers", totalUsers); // Khớp tên biến và attribute
        model.addAttribute("totalCategories", totalCategories);

        List<Order> orders = orderRepo.findAll();

        // Tính doanh thu theo tháng
        Map<Integer, BigDecimal> revenueByMonth = orders.stream()
                .filter(order -> order.getOrderDate() != null)
                .collect(Collectors.groupingBy(
                        order -> order.getOrderDate().getMonthValue(),
                        Collectors.mapping(
                                order -> order.getOrderItems().stream()
                                        .map(item -> BigDecimal
                                                .valueOf(item.getOrderItemPrice() * item.getOrderItemQuantity()))
                                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));

        List<Integer> months = new ArrayList<>();
        List<BigDecimal> revenues = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            months.add(month);
            revenues.add(revenueByMonth.getOrDefault(month, BigDecimal.ZERO));
        }
        model.addAttribute("months", months);
        model.addAttribute("revenues", revenues);

        // Danh sách đơn hàng gần đây
        LocalDateTime oneMonthAgo = LocalDateTime.now().minusMonths(1);
        List<Order> recentOrders = orders.stream()
                .filter(order -> order.getOrderDate() != null && order.getOrderDate().isAfter(oneMonthAgo))
                .collect(Collectors.toList());
        model.addAttribute("recentOrders", recentOrders);

        // Danh sách người dùng gần đây
        List<User> recentUsers = userRepository.findAll().stream()
                .filter(user -> user.getCreatedAt() != null)
                .sorted(Comparator.comparing(User::getCreatedAt).reversed())
                .limit(5)
                .collect(Collectors.toList());
        model.addAttribute("recentUsers", recentUsers);

        return "Home/home";
    }

    @GetMapping("/")
    public String index() {
        return "redirect:/home";
    }
}