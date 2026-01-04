package hanu.fit.se2.controller;

import hanu.fit.se2.Service.OrderService;
import hanu.fit.se2.constant.OrderStatus;
import hanu.fit.se2.dto.OrderDTO;
import hanu.fit.se2.model.Order;
import hanu.fit.se2.repository.OrderRepository;
import org.hashids.Hashids;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;


@Controller
@RequestMapping(value = "/order")
public class OrderController {
    @Autowired
    OrderRepository orderRepo;
    @Autowired
    OrderService orderService;
    @Autowired
    private Hashids hashids;

    @GetMapping(value = "/list")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String getOrderList(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "5") int size,
                               @RequestParam(required = false) List<String> attribute,
                               @RequestParam(required = false) List<String> order,
                               Model model){

        // Create sort object based on attributes and orders
        Sort sort = Sort.by("orderDate").descending(); // Default sort

        // Check if we need to sort by totalPrice
        boolean sortByTotalPrice = false;
        String totalPriceOrder = "asc";

        if (attribute != null && !attribute.isEmpty()) {
            List<Sort.Order> orders = new ArrayList<>();
            for (int i = 0; i < attribute.size(); i++) {
                String sortAttribute = attribute.get(i);
                String sortOrder = (i < order.size()) ? order.get(i) : "asc";

                // Check if sorting by totalPrice
                if (sortAttribute.equals("totalPrice")) {
                    sortByTotalPrice = true;
                    totalPriceOrder = sortOrder;
                    continue; // Skip adding to orders list
                }

                Sort.Direction direction = sortOrder.equalsIgnoreCase("desc") ?
                        Sort.Direction.DESC : Sort.Direction.ASC;

                orders.add(new Sort.Order(direction, sortAttribute));
            }

            if (!orders.isEmpty()) {
                sort = Sort.by(orders);
            }
        }

        // Get orders from database
        Page<Order> orderPage = orderService.getPaginatedOrders(PageRequest.of(page, size, sort));
        List<OrderDTO> encodedOrders = orderPage.getContent().stream().map(orderItem -> {
            OrderDTO dto = new OrderDTO();
            dto.setEncodedId(hashids.encode(orderItem.getId()));
            dto.setOrderDate(orderItem.getOrderDate());
            dto.setStatus(orderItem.getStatus());
            dto.setOrderItems(orderItem.getOrderItems());
            dto.setUser(orderItem.getUser());
            dto.setTotalPrice(orderItem.getTotalPrice());
            return dto;
        }).collect(Collectors.toList());

        // Sort by totalPrice if needed (in-memory sort)
        if (sortByTotalPrice) {
            if (totalPriceOrder.equalsIgnoreCase("desc")) {
                encodedOrders.sort((a, b) -> Double.compare(b.getTotalPrice(), a.getTotalPrice()));
            } else {
                encodedOrders.sort(Comparator.comparingDouble(OrderDTO::getTotalPrice));
            }
        }

        // Create a new PageImpl with the sorted list
        model.addAttribute("orderPage", new PageImpl<>(encodedOrders, orderPage.getPageable(), orderPage.getTotalElements()));
        return "Order/orderList";
    }

    @GetMapping(value = "/detail/{encodedId}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String getOrderDetail(@PathVariable("encodedId") String encodedId, Model model) {
        long[] decodedId = hashids.decode(encodedId);
        if (decodedId.length == 0) {
            model.addAttribute("error", "Invalid order ID");
            return "Order/orderDetail";
        }

        Long orderId = decodedId[0];
        Order order = orderRepo.findById(orderId).orElse(null);
        if (order == null) {
            model.addAttribute("error", "Order not found");
            return "Order/orderDetail";
        }

        // Convert Order entity to OrderDTO
        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setEncodedId(encodedId);
        orderDTO.setOrderDate(order.getOrderDate());
        orderDTO.setStatus(order.getStatus());
        orderDTO.setOrderItems(order.getOrderItems());
        orderDTO.setUser(order.getUser());
        orderDTO.setTotalPrice(order.getTotalPrice());

        // Calculate total price from order items
        BigDecimal totalPrice = order.getOrderItems().stream()
                .map(item -> BigDecimal.valueOf(item.getOrderItemPrice() * item.getOrderItemQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("order", orderDTO);
        model.addAttribute("totalPrice", totalPrice);

        return "Order/orderDetail";
    }


    @PostMapping("/save")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String saveOrderStatus(@RequestParam("encodedId") String encodedId,
                                  @RequestParam("status") OrderStatus status,
                                  Model model) {
        long[] decodedId = hashids.decode(encodedId);
        if (decodedId.length == 0) {
            return "redirect:/order/list";
        }

        Long orderId = decodedId[0];
        Order existingOrder = orderRepo.findById(orderId).orElse(null);
        if (existingOrder == null) {
            return "redirect:/order/list";
        }

        existingOrder.setStatus(status);
        orderRepo.save(existingOrder);

        return "redirect:/order/list";
    }


    @GetMapping("/search")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public String searchOrders(@RequestParam(name = "orderQuery", required = false) String orderQuery,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "5") int size,
                               @RequestParam(required = false) List<String> attribute,
                               @RequestParam(required = false) List<String> order,
                               Model model) {

        // Create sort object based on attributes and orders
        Sort sort = Sort.by("orderDate").descending(); // Default sort

        // Check if we need to sort by totalPrice
        boolean sortByTotalPrice = false;
        String totalPriceOrder = "asc";

        if (attribute != null && !attribute.isEmpty()) {
            List<Sort.Order> orders = new ArrayList<>();
            for (int i = 0; i < attribute.size(); i++) {
                String sortAttribute = attribute.get(i);
                String sortOrder = (i < order.size()) ? order.get(i) : "asc";

                // Check if sorting by totalPrice
                if (sortAttribute.equals("totalPrice")) {
                    sortByTotalPrice = true;
                    totalPriceOrder = sortOrder;
                    continue; // Skip adding to orders list
                }

                Sort.Direction direction = sortOrder.equalsIgnoreCase("desc") ?
                        Sort.Direction.DESC : Sort.Direction.ASC;

                orders.add(new Sort.Order(direction, sortAttribute));
            }

            if (!orders.isEmpty()) {
                sort = Sort.by(orders);
            }
        }

        // Get orders from database
        Page<Order> orderPage = orderService.searchOrders(orderQuery, page, size, sort);

        // Convert to DTOs
        List<OrderDTO> encodedOrders = orderPage.getContent().stream().map(orderItem -> {
            OrderDTO dto = new OrderDTO();
            dto.setEncodedId(hashids.encode(orderItem.getId()));
            dto.setOrderDate(orderItem.getOrderDate());
            dto.setStatus(orderItem.getStatus());
            dto.setOrderItems(orderItem.getOrderItems());
            dto.setUser(orderItem.getUser());
            dto.setTotalPrice(orderItem.getTotalPrice());
            return dto;
        }).collect(Collectors.toList());

        // Sort by totalPrice if needed (in-memory sort)
        if (sortByTotalPrice) {
            if (totalPriceOrder.equalsIgnoreCase("desc")) {
                encodedOrders.sort((a, b) -> Double.compare(b.getTotalPrice(), a.getTotalPrice()));
            } else {
                encodedOrders.sort(Comparator.comparingDouble(OrderDTO::getTotalPrice));
            }
        }

        // Create a new PageImpl with the sorted list
        model.addAttribute("orderPage", new PageImpl<>(encodedOrders, orderPage.getPageable(), orderPage.getTotalElements()));
        model.addAttribute("orderQuery", orderQuery);
        return "Order/orderList";
    }
}
