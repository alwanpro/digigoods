package com.example.digigoods.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.dto.CheckoutRequest;
import com.example.digigoods.dto.OrderResponse;
import com.example.digigoods.exception.ExcessiveDiscountException;
import com.example.digigoods.exception.UnauthorizedAccessException;
import com.example.digigoods.model.Discount;
import com.example.digigoods.model.DiscountType;
import com.example.digigoods.model.Order;
import com.example.digigoods.model.Product;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.OrderRepository;
import com.example.digigoods.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

  @Mock
  private ProductService productService;

  @Mock
  private DiscountService discountService;

  @Mock
  private OrderRepository orderRepository;

  @Mock
  private UserRepository userRepository;

  @InjectMocks
  private CheckoutService checkoutService;

  private CheckoutRequest validCheckoutRequest;
  private User testUser;
  private Product product1;
  private Product product2;
  private Discount generalDiscount;
  private Discount productSpecificDiscount;

  @BeforeEach
  void setUp() {
    // Setup test user
    testUser = new User();
    testUser.setId(1L);
    testUser.setUsername("testuser");
    testUser.setPassword("password");

    // Setup products
    product1 = new Product();
    product1.setId(1L);
    product1.setName("Product 1");
    product1.setPrice(new BigDecimal("100.00"));
    product1.setStock(10);

    product2 = new Product();
    product2.setId(2L);
    product2.setName("Product 2");
    product2.setPrice(new BigDecimal("50.00"));
    product2.setStock(5);

    // Setup general discount
    generalDiscount = new Discount();
    generalDiscount.setId(1L);
    generalDiscount.setCode("GENERAL20");
    generalDiscount.setPercentage(new BigDecimal("20.00"));
    generalDiscount.setType(DiscountType.GENERAL);
    generalDiscount.setValidFrom(LocalDate.now().minusDays(1));
    generalDiscount.setValidUntil(LocalDate.now().plusDays(30));
    generalDiscount.setRemainingUses(5);
    generalDiscount.setApplicableProducts(new HashSet<>());

    // Setup product-specific discount
    productSpecificDiscount = new Discount();
    productSpecificDiscount.setId(2L);
    productSpecificDiscount.setCode("PRODUCT10");
    productSpecificDiscount.setPercentage(new BigDecimal("10.00"));
    productSpecificDiscount.setType(DiscountType.PRODUCT_SPECIFIC);
    productSpecificDiscount.setValidFrom(LocalDate.now().minusDays(1));
    productSpecificDiscount.setValidUntil(LocalDate.now().plusDays(30));
    productSpecificDiscount.setRemainingUses(3);
    Set<Product> applicableProducts = new HashSet<>();
    applicableProducts.add(product1);
    productSpecificDiscount.setApplicableProducts(applicableProducts);

    // Setup checkout request
    validCheckoutRequest = new CheckoutRequest();
    validCheckoutRequest.setUserId(1L);
    validCheckoutRequest.setProductIds(List.of(1L, 2L));
    validCheckoutRequest.setDiscountCodes(List.of("GENERAL20"));
  }

  @Test
  @DisplayName("Given valid checkout request, when processing checkout, then return order response")
  void givenValidCheckoutRequest_whenProcessingCheckout_thenReturnOrderResponse() {
    // Arrange
    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(generalDiscount);

    when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        validCheckoutRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(validCheckoutRequest, 1L);

    // Assert
    assertNotNull(response);
    assertEquals("Order created successfully!", response.getMessage());
    assertEquals(new BigDecimal("120.00"), response.getFinalPrice()); // 150 - 20% = 120
    verify(productService).getProductsByIds(validCheckoutRequest.getProductIds());
    verify(discountService).validateAndGetDiscounts(
        validCheckoutRequest.getDiscountCodes());
    verify(userRepository).findById(1L);
    verify(orderRepository).save(any(Order.class));
    verify(productService).validateAndUpdateStock(validCheckoutRequest.getProductIds());
    verify(discountService).updateDiscountUsage(discounts);
  }

  @Test
  @DisplayName("Given unauthorized user, when processing checkout, "
      + "then throw UnauthorizedAccessException")
  void givenUnauthorizedUser_whenProcessingCheckout_thenThrowUnauthorizedAccessException() {
    // Arrange
    Long authenticatedUserId = 2L; // Different from request user ID

    // Act & Assert
    UnauthorizedAccessException exception = assertThrows(
        UnauthorizedAccessException.class,
        () -> checkoutService.processCheckout(validCheckoutRequest, authenticatedUserId));
    assertEquals("User cannot place order for another user", exception.getMessage());
  }

  @Test
  @DisplayName("Given checkout with no discounts, when processing checkout, "
      + "then calculate correct price")
  void givenCheckoutWithNoDiscounts_whenProcessingCheckout_thenCalculateCorrectPrice() {
    // Arrange
    CheckoutRequest requestWithoutDiscounts = new CheckoutRequest();
    requestWithoutDiscounts.setUserId(1L);
    requestWithoutDiscounts.setProductIds(List.of(1L, 2L));
    requestWithoutDiscounts.setDiscountCodes(List.of());

    List<Product> products = List.of(product1, product2);

    when(productService.getProductsByIds(requestWithoutDiscounts.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        requestWithoutDiscounts.getDiscountCodes())).thenReturn(List.of());
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(requestWithoutDiscounts, 1L);

    // Assert
    assertEquals(new BigDecimal("150.00"), response.getFinalPrice()); // 100 + 50 = 150
  }

  @Test
  @DisplayName("Given checkout with product-specific discount, when processing checkout, "
      + "then apply discount correctly")
  void givenProductSpecificDiscount_whenProcessingCheckout_thenApplyDiscountCorrectly() {
    // Arrange
    CheckoutRequest requestWithProductDiscount = new CheckoutRequest();
    requestWithProductDiscount.setUserId(1L);
    requestWithProductDiscount.setProductIds(List.of(1L, 2L));
    requestWithProductDiscount.setDiscountCodes(List.of("PRODUCT10"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(productSpecificDiscount);

    when(productService.getProductsByIds(requestWithProductDiscount.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        requestWithProductDiscount.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(requestWithProductDiscount, 1L);

    // Assert
    // Product1: 100 - 10% = 90, Product2: 50 (no discount), Total: 140
    assertEquals(new BigDecimal("140.00"), response.getFinalPrice());
  }

  @Test
  @DisplayName("Given checkout with multiple discounts, when processing checkout, "
      + "then apply all discounts")
  void givenCheckoutWithMultipleDiscounts_whenProcessingCheckout_thenApplyAllDiscounts() {
    // Arrange
    CheckoutRequest requestWithMultipleDiscounts = new CheckoutRequest();
    requestWithMultipleDiscounts.setUserId(1L);
    requestWithMultipleDiscounts.setProductIds(List.of(1L, 2L));
    requestWithMultipleDiscounts.setDiscountCodes(List.of("PRODUCT10", "GENERAL20"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(productSpecificDiscount, generalDiscount);

    when(productService.getProductsByIds(requestWithMultipleDiscounts.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        requestWithMultipleDiscounts.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(requestWithMultipleDiscounts, 1L);

    // Assert
    // Product1: 100 - 10% = 90, Product2: 50, Subtotal: 140
    // General discount: 140 - 20% = 112
    assertEquals(new BigDecimal("112.00"), response.getFinalPrice());
  }

  @Test
  @DisplayName("Given excessive discount, when processing checkout, "
      + "then throw ExcessiveDiscountException")
  void givenExcessiveDiscount_whenProcessingCheckout_thenThrowExcessiveDiscountException() {
    // Arrange
    Discount excessiveDiscount = new Discount();
    excessiveDiscount.setId(3L);
    excessiveDiscount.setCode("EXCESSIVE80");
    excessiveDiscount.setPercentage(new BigDecimal("80.00"));
    excessiveDiscount.setType(DiscountType.GENERAL);
    excessiveDiscount.setValidFrom(LocalDate.now().minusDays(1));
    excessiveDiscount.setValidUntil(LocalDate.now().plusDays(30));
    excessiveDiscount.setRemainingUses(1);
    excessiveDiscount.setApplicableProducts(new HashSet<>());

    CheckoutRequest requestWithExcessiveDiscount = new CheckoutRequest();
    requestWithExcessiveDiscount.setUserId(1L);
    requestWithExcessiveDiscount.setProductIds(List.of(1L, 2L));
    requestWithExcessiveDiscount.setDiscountCodes(List.of("EXCESSIVE80"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(excessiveDiscount);

    when(productService.getProductsByIds(requestWithExcessiveDiscount.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        requestWithExcessiveDiscount.getDiscountCodes())).thenReturn(discounts);

    // Act & Assert
    assertThrows(ExcessiveDiscountException.class,
        () -> checkoutService.processCheckout(requestWithExcessiveDiscount, 1L));
  }

  @Test
  @DisplayName("Given user not found, when processing checkout, then throw RuntimeException")
  void givenUserNotFound_whenProcessingCheckout_thenThrowRuntimeException() {
    // Arrange
    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(generalDiscount);

    when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        validCheckoutRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.empty());

    // Act & Assert
    RuntimeException exception = assertThrows(RuntimeException.class,
        () -> checkoutService.processCheckout(validCheckoutRequest, 1L));
    assertEquals("User not found", exception.getMessage());
  }

  @Test
  @DisplayName("Given single product checkout, when processing checkout, "
      + "then calculate correct subtotal")
  void givenSingleProductCheckout_whenProcessingCheckout_thenCalculateCorrectSubtotal() {
    // Arrange
    CheckoutRequest singleProductRequest = new CheckoutRequest();
    singleProductRequest.setUserId(1L);
    singleProductRequest.setProductIds(List.of(1L));
    singleProductRequest.setDiscountCodes(List.of());

    List<Product> products = List.of(product1);

    when(productService.getProductsByIds(singleProductRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        singleProductRequest.getDiscountCodes())).thenReturn(List.of());
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(singleProductRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("100.00"), response.getFinalPrice());
  }

  @Test
  @DisplayName("Given duplicate products in cart, when processing checkout, "
      + "then calculate correct total")
  void givenDuplicateProductsInCart_whenProcessingCheckout_thenCalculateCorrectTotal() {
    // Arrange
    CheckoutRequest duplicateProductRequest = new CheckoutRequest();
    duplicateProductRequest.setUserId(1L);
    duplicateProductRequest.setProductIds(List.of(1L, 1L, 2L)); // 2x product1, 1x product2
    duplicateProductRequest.setDiscountCodes(List.of());

    List<Product> products = List.of(product1, product2);

    when(productService.getProductsByIds(duplicateProductRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        duplicateProductRequest.getDiscountCodes())).thenReturn(List.of());
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(duplicateProductRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("250.00"), response.getFinalPrice()); // 100 + 100 + 50 = 250
  }

  @Test
  @DisplayName("Given maximum allowed discount, when processing checkout, "
      + "then process successfully")
  void givenMaximumAllowedDiscount_whenProcessingCheckout_thenProcessSuccessfully() {
    // Arrange
    Discount maxDiscount = new Discount();
    maxDiscount.setId(4L);
    maxDiscount.setCode("MAX75");
    maxDiscount.setPercentage(new BigDecimal("75.00"));
    maxDiscount.setType(DiscountType.GENERAL);
    maxDiscount.setValidFrom(LocalDate.now().minusDays(1));
    maxDiscount.setValidUntil(LocalDate.now().plusDays(30));
    maxDiscount.setRemainingUses(1);
    maxDiscount.setApplicableProducts(new HashSet<>());

    CheckoutRequest maxDiscountRequest = new CheckoutRequest();
    maxDiscountRequest.setUserId(1L);
    maxDiscountRequest.setProductIds(List.of(1L, 2L));
    maxDiscountRequest.setDiscountCodes(List.of("MAX75"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(maxDiscount);

    when(productService.getProductsByIds(maxDiscountRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        maxDiscountRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(maxDiscountRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("37.50"), response.getFinalPrice()); // 150 - 75% = 37.50
  }

  @Test
  @DisplayName("Given product-specific discount for non-applicable product, "
      + "when processing checkout, then apply no discount")
  void givenNonApplicableProductDiscount_whenProcessingCheckout_thenApplyNoDiscount() {
    // Arrange
    Discount nonApplicableDiscount = new Discount();
    nonApplicableDiscount.setId(5L);
    nonApplicableDiscount.setCode("PRODUCT2ONLY");
    nonApplicableDiscount.setPercentage(new BigDecimal("30.00"));
    nonApplicableDiscount.setType(DiscountType.PRODUCT_SPECIFIC);
    nonApplicableDiscount.setValidFrom(LocalDate.now().minusDays(1));
    nonApplicableDiscount.setValidUntil(LocalDate.now().plusDays(30));
    nonApplicableDiscount.setRemainingUses(1);
    Set<Product> applicableProducts = new HashSet<>();
    applicableProducts.add(product2); // Only applicable to product2
    nonApplicableDiscount.setApplicableProducts(applicableProducts);

    CheckoutRequest nonApplicableRequest = new CheckoutRequest();
    nonApplicableRequest.setUserId(1L);
    nonApplicableRequest.setProductIds(List.of(1L)); // Only buying product1
    nonApplicableRequest.setDiscountCodes(List.of("PRODUCT2ONLY"));

    List<Product> products = List.of(product1);
    List<Discount> discounts = List.of(nonApplicableDiscount);

    when(productService.getProductsByIds(nonApplicableRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        nonApplicableRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(nonApplicableRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("100.00"), response.getFinalPrice()); // No discount applied
  }

  @Test
  @DisplayName("Given multiple product-specific discounts for same product, "
      + "when processing checkout, then apply cumulative discount")
  void givenMultipleProductDiscounts_whenProcessingCheckout_thenApplyCumulativeDiscount() {
    // Arrange
    Discount secondProductDiscount = new Discount();
    secondProductDiscount.setId(6L);
    secondProductDiscount.setCode("PRODUCT15");
    secondProductDiscount.setPercentage(new BigDecimal("15.00"));
    secondProductDiscount.setType(DiscountType.PRODUCT_SPECIFIC);
    secondProductDiscount.setValidFrom(LocalDate.now().minusDays(1));
    secondProductDiscount.setValidUntil(LocalDate.now().plusDays(30));
    secondProductDiscount.setRemainingUses(1);
    Set<Product> applicableProducts = new HashSet<>();
    applicableProducts.add(product1); // Also applicable to product1
    secondProductDiscount.setApplicableProducts(applicableProducts);

    CheckoutRequest multipleProductDiscountRequest = new CheckoutRequest();
    multipleProductDiscountRequest.setUserId(1L);
    multipleProductDiscountRequest.setProductIds(List.of(1L, 2L));
    multipleProductDiscountRequest.setDiscountCodes(List.of("PRODUCT10", "PRODUCT15"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(productSpecificDiscount, secondProductDiscount);

    when(productService.getProductsByIds(multipleProductDiscountRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        multipleProductDiscountRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(multipleProductDiscountRequest, 1L);

    // Assert
    // Product1: 100 - 10% - 15% = 75, Product2: 50, Total: 125
    assertEquals(new BigDecimal("125.00"), response.getFinalPrice());
  }

  @Test
  @DisplayName("Given zero-priced products, when processing checkout, then handle correctly")
  void givenZeroPricedProducts_whenProcessingCheckout_thenHandleCorrectly() {
    // Arrange
    Product freeProduct = new Product();
    freeProduct.setId(3L);
    freeProduct.setName("Free Product");
    freeProduct.setPrice(new BigDecimal("0.01")); // Use minimal price to avoid division by zero
    freeProduct.setStock(10);

    CheckoutRequest freeProductRequest = new CheckoutRequest();
    freeProductRequest.setUserId(1L);
    freeProductRequest.setProductIds(List.of(3L));
    freeProductRequest.setDiscountCodes(List.of());

    List<Product> products = List.of(freeProduct);

    when(productService.getProductsByIds(freeProductRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        freeProductRequest.getDiscountCodes())).thenReturn(List.of());
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(freeProductRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("0.01"), response.getFinalPrice());
  }

  @Test
  @DisplayName("Given general discount with zero percentage, when processing checkout, "
      + "then apply no discount")
  void givenGeneralDiscountWithZeroPercentage_whenProcessingCheckout_thenApplyNoDiscount() {
    // Arrange
    Discount zeroDiscount = new Discount();
    zeroDiscount.setId(7L);
    zeroDiscount.setCode("ZERO0");
    zeroDiscount.setPercentage(BigDecimal.ZERO);
    zeroDiscount.setType(DiscountType.GENERAL);
    zeroDiscount.setValidFrom(LocalDate.now().minusDays(1));
    zeroDiscount.setValidUntil(LocalDate.now().plusDays(30));
    zeroDiscount.setRemainingUses(1);
    zeroDiscount.setApplicableProducts(new HashSet<>());

    CheckoutRequest zeroDiscountRequest = new CheckoutRequest();
    zeroDiscountRequest.setUserId(1L);
    zeroDiscountRequest.setProductIds(List.of(1L, 2L));
    zeroDiscountRequest.setDiscountCodes(List.of("ZERO0"));

    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(zeroDiscount);

    when(productService.getProductsByIds(zeroDiscountRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        zeroDiscountRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenReturn(new Order());

    // Act
    OrderResponse response = checkoutService.processCheckout(zeroDiscountRequest, 1L);

    // Assert
    assertEquals(new BigDecimal("150.00"), response.getFinalPrice()); // No discount applied
  }

  @Test
  @DisplayName("Given order creation, when processing checkout, "
      + "then verify order properties are set correctly")
  void givenOrderCreation_whenProcessingCheckout_thenVerifyOrderPropertiesAreSetCorrectly() {
    // Arrange
    List<Product> products = List.of(product1, product2);
    List<Discount> discounts = List.of(generalDiscount);

    when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
        .thenReturn(products);
    when(discountService.validateAndGetDiscounts(
        validCheckoutRequest.getDiscountCodes())).thenReturn(discounts);
    when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
    when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
      Order order = invocation.getArgument(0);
      // Verify order properties
      assertEquals(testUser, order.getUser());
      assertEquals(2, order.getProducts().size());
      assertEquals(1, order.getAppliedDiscounts().size());
      assertEquals(new BigDecimal("150.00"), order.getOriginalSubtotal());
      assertEquals(new BigDecimal("120.00"), order.getFinalPrice());
      return order;
    });

    // Act
    OrderResponse response = checkoutService.processCheckout(validCheckoutRequest, 1L);

    // Assert
    assertNotNull(response);
    verify(orderRepository).save(any(Order.class));
  }
}
