package hanu.fit.se2.repository;

import hanu.fit.se2.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // Tìm kiếm theo order ID hoặc user ID
    @Query("SELECT o FROM Order o WHERE o.id = :id OR o.user.id = :id")
    Page<Order> findByIdOrUserId(@Param("id") Long id, Pageable pageable);

    // Thống kê số đơn hàng theo tháng
    @Query("SELECT MONTH(o.orderDate), COUNT(o) FROM Order o GROUP BY MONTH(o.orderDate)")
    List<Object[]> countOrdersGroupedByMonth();
}