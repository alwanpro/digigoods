package com.example.digigoods.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  @Mock
  private OrderRepository orderRepository;

  private OrderService orderService;

  private LocalDateTime validStartDate;
  private LocalDateTime validEndDate;

  @BeforeEach
  void setUp() {
    orderService = new OrderService(orderRepository);
    validStartDate = LocalDateTime.of(2024, 1, 1, 0, 0);
    validEndDate = LocalDateTime.of(2024, 1, 31, 23, 59);
  }

  @Test
  @DisplayName("Given valid date range, when summing final prices by date, then return correct sum")
  void givenValidDateRange_whenSummingFinalPricesByDate_thenReturnCorrectSum() {
    // Arrange
    BigDecimal expectedSum = new BigDecimal("1500.00");
    when(orderRepository.sumOfFinalPricesByDate(validStartDate, validEndDate))
        .thenReturn(expectedSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(validStartDate, validEndDate);

    // Assert
    assertEquals(expectedSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(validStartDate, validEndDate);
  }

  @Test
  @DisplayName("Given null start date, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenNullStartDate_whenSummingFinalPricesByDate_thenThrowIllegalArgumentException() {
    // Arrange
    LocalDateTime nullStartDate = null;

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(nullStartDate, validEndDate));
    assertEquals("Start and end dates cannot be null", exception.getMessage());
  }

  @Test
  @DisplayName("Given null end date, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenNullEndDate_whenSummingFinalPricesByDate_thenThrowIllegalArgumentException() {
    // Arrange
    LocalDateTime nullEndDate = null;

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(validStartDate, nullEndDate));
    assertEquals("Start and end dates cannot be null", exception.getMessage());
  }

  @Test
  @DisplayName("Given both dates null, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenBothDatesNull_whenSummingFinalPricesByDate_thenThrowIllegalArgumentException() {
    // Arrange
    LocalDateTime nullStartDate = null;
    LocalDateTime nullEndDate = null;

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(nullStartDate, nullEndDate));
    assertEquals("Start and end dates cannot be null", exception.getMessage());
  }

  @Test
  @DisplayName("Given start date after end date, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenStartDateAfterEndDate_whenSummingFinalPricesByDate_thenThrowIllegalArgumentException() {
    // Arrange
    LocalDateTime startAfterEnd = validEndDate.plusDays(1);

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(startAfterEnd, validEndDate));
    assertEquals("Start date cannot be after end date", exception.getMessage());
  }

  @Test
  @DisplayName("Given start date equal to end date, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenStartDateEqualToEndDate_whenSummingFinalPricesByDate_thenThrowException() {
    // Arrange
    LocalDateTime sameDate = validStartDate;

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(sameDate, sameDate));
    assertEquals("Start date cannot be equal to end date", exception.getMessage());
  }

  @Test
  @DisplayName("Given end date in future, when summing final prices by date, "
      + "then throw IllegalArgumentException")
  void givenEndDateInFuture_whenSummingFinalPricesByDate_thenThrowIllegalArgumentException() {
    // Arrange
    LocalDateTime futureEndDate = LocalDateTime.now().plusDays(1);
    LocalDateTime pastStartDate = LocalDateTime.now().minusDays(7);

    // Act & Assert
    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> orderService.sumOfFinalPricesByDate(pastStartDate, futureEndDate));
    assertEquals("End date cannot be in the future", exception.getMessage());
  }

  @Test
  @DisplayName("Given zero sum from repository, when summing final prices by date, "
      + " then return zero")
  void givenZeroSumFromRepository_whenSummingFinalPricesByDate_thenReturnZero() {
    // Arrange
    BigDecimal zeroSum = BigDecimal.ZERO;
    when(orderRepository.sumOfFinalPricesByDate(validStartDate, validEndDate))
        .thenReturn(zeroSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(validStartDate, validEndDate);

    // Assert
    assertEquals(zeroSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(validStartDate, validEndDate);
  }

  @Test
  @DisplayName("Given same day range with different times, when summing final prices by date, "
      + "then handle correctly")
  void givenSameDayRangeWithDifferentTimes_whenSummingFinalPricesByDate_thenHandleCorrectly() {
    // Arrange
    LocalDateTime startOfDay = LocalDateTime.of(2024, 1, 15, 0, 0);
    LocalDateTime endOfDay = LocalDateTime.of(2024, 1, 15, 23, 59);
    BigDecimal expectedSum = new BigDecimal("250.00");
    when(orderRepository.sumOfFinalPricesByDate(startOfDay, endOfDay))
        .thenReturn(expectedSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(startOfDay, endOfDay);

    // Assert
    assertEquals(expectedSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(startOfDay, endOfDay);
  }

  @Test
  @DisplayName("Given large sum from repository, when summing final prices by date, "
      + "then return correct large value")
  void givenLargeSumFromRepository_whenSummingFinalPricesByDate_thenReturnCorrectLargeValue() {
    // Arrange
    BigDecimal largeSum = new BigDecimal("999999.99");
    when(orderRepository.sumOfFinalPricesByDate(validStartDate, validEndDate))
        .thenReturn(largeSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(validStartDate, validEndDate);

    // Assert
    assertEquals(largeSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(validStartDate, validEndDate);
  }

  @Test
  @DisplayName("Given null sum from repository, when summing final prices by date, "
      + "then return null")
  void givenNullSumFromRepository_whenSummingFinalPricesByDate_thenReturnNull() {
    // Arrange
    when(orderRepository.sumOfFinalPricesByDate(validStartDate, validEndDate))
        .thenReturn(null);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(validStartDate, validEndDate);

    // Assert
    assertEquals(null, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(validStartDate, validEndDate);
  }

  @Test
  @DisplayName("Given one minute date range, when summing final prices by date, "
      + "then handle correctly")
  void givenOneMinuteDateRange_whenSummingFinalPricesByDate_thenHandleCorrectly() {
    // Arrange
    LocalDateTime start = LocalDateTime.of(2024, 1, 15, 10, 0);
    LocalDateTime end = LocalDateTime.of(2024, 1, 15, 10, 1);
    BigDecimal expectedSum = new BigDecimal("100.00");
    when(orderRepository.sumOfFinalPricesByDate(start, end)).thenReturn(expectedSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(start, end);

    // Assert
    assertEquals(expectedSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(start, end);
  }

  @Test
  @DisplayName("Given end date exactly now, when summing final prices by date, "
      + "then process successfully")
  void givenEndDateExactlyNow_whenSummingFinalPricesByDate_thenProcessSuccessfully() {
    // Arrange
    LocalDateTime now = LocalDateTime.now();
    LocalDateTime pastStart = now.minusDays(1);
    BigDecimal expectedSum = new BigDecimal("500.00");
    when(orderRepository.sumOfFinalPricesByDate(pastStart, now)).thenReturn(expectedSum);

    // Act
    BigDecimal actualSum = orderService.sumOfFinalPricesByDate(pastStart, now);

    // Assert
    assertEquals(expectedSum, actualSum);
    verify(orderRepository).sumOfFinalPricesByDate(pastStart, now);
  }
}