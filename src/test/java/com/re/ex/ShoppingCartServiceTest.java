package com.re.ex;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    @Test
    void testAddProductToCart_Success() {
        Long userId = 10L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);
        Cart existingCart = new Cart(1L, userId, new ArrayList<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        Cart result = shoppingCartService.addProductToCart(userId, productId, 3);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(productId, result.getItems().get(0).getProductId());
        assertEquals(3, result.getItems().get(0).getQuantity());
        assertEquals(1500.0, result.getItems().get(0).getPrice(), 0.001);
        assertEquals(7, product.getStock());

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(productRepository).save(any(Product.class));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void testAddProductToCart_NotEnoughStock() {
        Long userId = 10L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 2, 1500.0);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> shoppingCartService.addProductToCart(userId, productId, 5));

        assertEquals("Not enough stock for product: Laptop", ex.getMessage());

        verify(productRepository).findById(productId);
        verify(cartRepository, never()).findByUserId(any());
        verify(productRepository, never()).save(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void testUpdateProductQuantity_Success() {
        Long cartId = 1L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);
        Cart cart = new Cart(cartId, 10L, new ArrayList<>());
        cart.getItems().add(new CartItem(1L, cart, productId, "Laptop", 2, 1500.0));

        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        Cart result = shoppingCartService.updateProductQuantity(cartId, productId, 5);

        assertEquals(5, result.getItems().get(0).getQuantity());
        assertEquals(7, product.getStock());

        verify(cartRepository).findById(cartId);
        verify(productRepository).findById(productId);
        verify(productRepository).save(any(Product.class));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void testUpdateProductQuantity_ExceedsNewStock() {
        Long cartId = 1L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 3, 1500.0);
        Cart cart = new Cart(cartId, 10L, new ArrayList<>());
        cart.getItems().add(new CartItem(1L, cart, productId, "Laptop", 2, 1500.0));

        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> shoppingCartService.updateProductQuantity(cartId, productId, 7));

        assertEquals("Not enough stock for product: Laptop", ex.getMessage());
        assertEquals(3, product.getStock());

        verify(cartRepository).findById(cartId);
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void testUpdateProductQuantity_InvalidQuantity() {
        Long cartId = 1L;
        Long productId = 1L;

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> shoppingCartService.updateProductQuantity(cartId, productId, 0));

        assertEquals("Quantity must be positive", ex.getMessage());

        verify(cartRepository, never()).findById(any());
        verify(productRepository, never()).findById(any());
        verify(productRepository, never()).save(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void testRemoveProductFromCart_Success() {
        Long cartId = 1L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);
        Cart cart = new Cart(cartId, 10L, new ArrayList<>());
        cart.getItems().add(new CartItem(1L, cart, productId, "Laptop", 3, 1500.0));

        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        Cart result = shoppingCartService.removeProductFromCart(cartId, productId);

        assertTrue(result.getItems().isEmpty());
        assertEquals(13, product.getStock());

        verify(cartRepository).findById(cartId);
        verify(productRepository).findById(productId);
        verify(productRepository).save(any(Product.class));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void testRemoveProductFromCart_ProductDeletedFromSystem() {
        Long cartId = 1L;
        Long productId = 1L;
        Cart cart = new Cart(cartId, 10L, new ArrayList<>());
        cart.getItems().add(new CartItem(1L, cart, productId, "Laptop", 2, 1500.0));

        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> shoppingCartService.removeProductFromCart(cartId, productId));

        assertEquals("Product not found in system: " + productId, ex.getMessage());

        verify(cartRepository).findById(cartId);
        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void testAddProductToNewCart() {
        Long userId = 10L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        Cart result = shoppingCartService.addProductToCart(userId, productId, 2);

        assertNotNull(result);
        assertEquals(userId, result.getUserId());
        assertEquals(1, result.getItems().size());
        assertEquals(productId, result.getItems().get(0).getProductId());
        assertEquals(2, result.getItems().get(0).getQuantity());
        assertEquals(8, product.getStock());

        verify(productRepository).findById(productId);
        verify(cartRepository).findByUserId(userId);
        verify(productRepository).save(any(Product.class));
        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void testAddProductToCart_UsesCurrentPrice() {
        Long userId = 10L;
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);
        Cart existingCart = new Cart(1L, userId, new ArrayList<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(userId)).thenReturn(Optional.of(existingCart));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        shoppingCartService.addProductToCart(userId, productId, 2);

        ArgumentCaptor<Cart> cartCaptor = ArgumentCaptor.forClass(Cart.class);
        verify(cartRepository).save(cartCaptor.capture());

        Cart savedCart = cartCaptor.getValue();
        assertEquals(1, savedCart.getItems().size());
        assertEquals(1500.0, savedCart.getItems().get(0).getPrice(), 0.001);
        assertEquals("Laptop", savedCart.getItems().get(0).getProductName());
    }

    @Test
    void testConcurrentUpdateConsistency() {
        Long productId = 1L;
        Product product = new Product(productId, "Laptop", 10, 1500.0);
        Long user1Id = 10L;
        Long user2Id = 20L;

        Cart cart1 = new Cart(1L, user1Id, new ArrayList<>());

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(user1Id)).thenReturn(Optional.of(cart1));
        when(productRepository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));

        Cart result1 = shoppingCartService.addProductToCart(user1Id, productId, 8);

        assertEquals(8, result1.getItems().get(0).getQuantity());
        assertEquals(2, product.getStock());

        when(cartRepository.findByUserId(user2Id)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> shoppingCartService.addProductToCart(user2Id, productId, 5));

        verify(productRepository, times(1)).save(any(Product.class));
        verify(cartRepository, times(1)).save(any(Cart.class));
    }
}
