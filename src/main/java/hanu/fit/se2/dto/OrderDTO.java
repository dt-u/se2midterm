package hanu.fit.se2.dto;

import hanu.fit.se2.constant.OrderStatus;
import hanu.fit.se2.model.OrderItem;
import hanu.fit.se2.model.User.User;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class OrderDTO {
    private Long id;
    private String encodedId;  // Encoded order ID
    private LocalDateTime orderDate;
    private OrderStatus status;
    private List<OrderItem> orderItems;
    private User user;
    private double totalPrice;
}
