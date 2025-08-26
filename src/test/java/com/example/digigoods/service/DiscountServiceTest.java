package com.example.digigoods.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
// import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
// import static org.mockito.ArgumentMatchers.any;
// import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.exception.InvalidDiscountException;
import com.example.digigoods.model.Discount;
import com.example.digigoods.model.DiscountType;
import com.example.digigoods.repository.DiscountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
// import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DiscountServiceTest {

  @Mock
  private DiscountRepository discountRepository;

  @InjectMocks
  private DiscountService discountService;

  private Discount validDiscount;
  private Discount expiredDiscount;
  private Discount futureDiscount;
  private Discount noUsesDiscount;

  @BeforeEach
  void setUp() {
    validDiscount = new Discount();
    validDiscount.setId(1L);
    validDiscount.setCode("VALID20");
    validDiscount.setPercentage(new BigDecimal("20.00"));
    validDiscount.setType(DiscountType.GENERAL);
    validDiscount.setValidFrom(LocalDate.now().minusDays(1));
    validDiscount.setValidUntil(LocalDate.now().plusDays(30));
    validDiscount.setRemainingUses(5);

    expiredDiscount = new Discount();
    expiredDiscount.setId(2L);
    expiredDiscount.setCode("EXPIRED20");
    expiredDiscount.setPercentage(new BigDecimal("20.00"));
    expiredDiscount.setType(DiscountType.GENERAL);
    expiredDiscount.setValidFrom(LocalDate.now().minusDays(30));
    expiredDiscount.setValidUntil(LocalDate.now().minusDays(1));
    expiredDiscount.setRemainingUses(5);

    futureDiscount = new Discount();
    futureDiscount.setId(3L);
    futureDiscount.setCode("FUTURE20");
    futureDiscount.setPercentage(new BigDecimal("20.00"));
    futureDiscount.setType(DiscountType.GENERAL);
    futureDiscount.setValidFrom(LocalDate.now().plusDays(1));
    futureDiscount.setValidUntil(LocalDate.now().plusDays(30));
    futureDiscount.setRemainingUses(5);

    noUsesDiscount = new Discount();
    noUsesDiscount.setId(4L);
    noUsesDiscount.setCode("NOUSES20");
    noUsesDiscount.setPercentage(new BigDecimal("20.00"));
    noUsesDiscount.setType(DiscountType.GENERAL);
    noUsesDiscount.setValidFrom(LocalDate.now().minusDays(1));
    noUsesDiscount.setValidUntil(LocalDate.now().plusDays(30));
    noUsesDiscount.setRemainingUses(0);
  }

  @Test
  @DisplayName("Given valid discount codes, when finding discounts by codes, then return discounts")
  void givenValidDiscountCodes_whenFindingDiscountsByCodes_thenReturnDiscounts() {
    // Arrange
    List<String> discountCodes = List.of("VALID20");
    List<Discount> expectedDiscounts = List.of(validDiscount);
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(expectedDiscounts);

    // Act
    List<Discount> actualDiscounts = discountService.validateAndGetDiscounts(discountCodes);

    // Assert
    assertEquals(expectedDiscounts, actualDiscounts);
    verify(discountRepository).findAllByCodeIn(discountCodes);
  }

  @Test
  @DisplayName("Given multiple valid discount codes, when finding discounts by codes, then return all discounts")
  void givenMultipleValidDiscountCodes_whenFindingDiscountsByCodes_thenReturnAllDiscounts() {
    // Arrange
    List<String> discountCodes = List.of("VALID20", "VALID30");
    Discount secondDiscount = new Discount();
    secondDiscount.setCode("VALID30");
    secondDiscount.setPercentage(new BigDecimal("30.00"));
    secondDiscount.setValidFrom(LocalDate.now().minusDays(1));
    secondDiscount.setValidUntil(LocalDate.now().plusDays(30));
    secondDiscount.setRemainingUses(3);
    
    List<Discount> expectedDiscounts = List.of(validDiscount, secondDiscount);
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(expectedDiscounts);

    // Act
    List<Discount> actualDiscounts = discountService.validateAndGetDiscounts(discountCodes);

    // Assert
    assertEquals(2, actualDiscounts.size());
    assertEquals(expectedDiscounts, actualDiscounts);
  }

  @Test
  @DisplayName("Given non-existent discount code, when finding discounts by codes, then throw InvalidDiscountException")
  void givenNonExistentDiscountCode_whenFindingDiscountsByCodes_thenThrowInvalidDiscountException() {
    // Arrange
    List<String> discountCodes = List.of("NONEXISTENT");
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of());

    // Act & Assert
    InvalidDiscountException exception = assertThrows(InvalidDiscountException.class,
        () -> discountService.validateAndGetDiscounts(discountCodes));
    
    assertEquals("Invalid discount code 'NONEXISTENT': discount code not found", exception.getMessage());
  }

  @Test
  @DisplayName("Given partially missing discount codes, when finding discounts by codes, then throw InvalidDiscountException")
  void givenPartiallyMissingDiscountCodes_whenFindingDiscountsByCodes_thenThrowInvalidDiscountException() {
    // Arrange
    List<String> discountCodes = List.of("VALID20", "MISSING");
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of(validDiscount));

    // Act & Assert
    InvalidDiscountException exception = assertThrows(InvalidDiscountException.class,
        () -> discountService.validateAndGetDiscounts(discountCodes));
    
    assertEquals("Invalid discount code 'MISSING': discount code not found", exception.getMessage());
  }

  @Test
  @DisplayName("Given expired discount code, when finding discounts by codes, then throw InvalidDiscountException")
  void givenExpiredDiscountCode_whenFindingDiscountsByCodes_thenThrowInvalidDiscountException() {
    // Arrange
    List<String> discountCodes = List.of("EXPIRED20");
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of(expiredDiscount));

    // Act & Assert
    InvalidDiscountException exception = assertThrows(InvalidDiscountException.class,
        () -> discountService.validateAndGetDiscounts(discountCodes));
    
    assertEquals("Invalid discount code 'EXPIRED20': discount has expired", exception.getMessage());
  }

  @Test
  @DisplayName("Given future discount code, when finding discounts by codes, then throw InvalidDiscountException")
  void givenFutureDiscountCode_whenFindingDiscountsByCodes_thenThrowInvalidDiscountException() {
    // Arrange
    List<String> discountCodes = List.of("FUTURE20");
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of(futureDiscount));

    // Act & Assert
    InvalidDiscountException exception = assertThrows(InvalidDiscountException.class,
        () -> discountService.validateAndGetDiscounts(discountCodes));
    
    assertEquals("Invalid discount code 'FUTURE20': discount is not yet valid", exception.getMessage());
  }

  @Test
  @DisplayName("Given discount with no remaining uses, when finding discounts by codes, then throw InvalidDiscountException")
  void givenDiscountWithNoRemainingUses_whenFindingDiscountsByCodes_thenThrowInvalidDiscountException() {
    // Arrange
    List<String> discountCodes = List.of("NOUSES20");
    when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of(noUsesDiscount));

    // Act & Assert
    InvalidDiscountException exception = assertThrows(InvalidDiscountException.class,
        () -> discountService.validateAndGetDiscounts(discountCodes));
    
    assertEquals("Invalid discount code 'NOUSES20': discount has no remaining uses", exception.getMessage());
  }

  @Test
  @DisplayName("Given empty discount codes list, when finding discounts by codes, then return empty list")
  void givenEmptyDiscountCodesList_whenFindingDiscountsByCodes_thenReturnEmptyList() {
    // Arrange
    List<String> discountCodes = List.of();
    // when(discountRepository.findAllByCodeIn(discountCodes)).thenReturn(List.of());

    // Act
    List<Discount> actualDiscounts = discountService.validateAndGetDiscounts(discountCodes);

    // Assert
    assertEquals(0, actualDiscounts.size());
    // verify(discountRepository).findAllByCodeIn(discountCodes);
  }
}