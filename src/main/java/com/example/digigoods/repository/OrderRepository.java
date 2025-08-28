package com.example.digigoods.repository;

import com.example.digigoods.model.Order;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for Order entity.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

  @Query(""" 
    SELECT SUM(o.finalPrice)
    FROM Order o
    WHERE o.orderDate >= :startDate AND o.orderDate <= :endDate
      """)
  BigDecimal sumOfFinalPricesByDate(
      @Param("startDate") LocalDateTime startDate,
      @Param("endDate") LocalDateTime endDate
  );
}
