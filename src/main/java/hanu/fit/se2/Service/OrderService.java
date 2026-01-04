package hanu.fit.se2.Service;

import hanu.fit.se2.model.Order;
import hanu.fit.se2.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    @Autowired
    private OrderRepository orderRepository;

    public Page<Order> getPaginatedOrders(Pageable pageable) {
        return orderRepository.findAll(pageable);
    }

    public Page<Order> searchOrders(String orderQuery, int page, int size, Sort sort) {
        Pageable pageable = PageRequest.of(page, size, sort);

        try {
            Long searchId = Long.parseLong(orderQuery);
            return orderRepository.findByIdOrUserId(searchId, pageable);
        } catch (NumberFormatException e) {
            return Page.empty(pageable);
        }
    }

    // Add this overloaded method to maintain backward compatibility
    public Page<Order> searchOrders(String orderQuery, int page, int size) {
        return searchOrders(orderQuery, page, size, Sort.by("orderDate").descending());
    }
}