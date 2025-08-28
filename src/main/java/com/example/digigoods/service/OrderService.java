package com.example.digigoods.service;

import com.example.digigoods.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class OrderService {
  private final OrderRepository orderRepository;

  public OrderService(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  public BigDecimal sumOfFinalPricesByDate(LocalDateTime startDate, LocalDateTime endDate) {
    if (startDate == null || endDate == null) {
      throw new IllegalArgumentException("Start and end dates cannot be null");
    }
    if (startDate.isAfter(endDate)) {
      throw new IllegalArgumentException("Start date cannot be after end date");
    }
    if (startDate.isEqual(endDate)) {
      throw new IllegalArgumentException("Start date cannot be equal to end date");
    }
    if (endDate.isAfter(LocalDateTime.now())) {
      throw new IllegalArgumentException("End date cannot be in the future");
    }
    return orderRepository.sumOfFinalPricesByDate(startDate, endDate);
  }
}
