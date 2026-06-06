package com.re.ex;

import java.util.ArrayList;
import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public Cart addProductToCart(Long userId, Long productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        if (product.getStock() < quantity) {
            throw new IllegalStateException("Not enough stock for product: " + product.getName());
        }

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> new Cart(null, userId, new ArrayList<>()));

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + quantity);
            item.setPrice(product.getPrice());
        } else {
            CartItem cartItem = new CartItem(null, cart, productId, product.getName(), quantity, product.getPrice());
            cart.getItems().add(cartItem);
        }

        product.setStock(product.getStock() - quantity);
        productRepository.save(product);

        return cartRepository.save(cart);
    }

    public Cart updateProductQuantity(Long cartId, Long productId, int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        int oldQuantity = item.getQuantity();
        int diff = newQuantity - oldQuantity;

        if (diff > 0) {
            if (product.getStock() < diff) {
                throw new IllegalStateException("Not enough stock for product: " + product.getName());
            }
            product.setStock(product.getStock() - diff);
        } else {
            product.setStock(product.getStock() - diff);
        }

        item.setQuantity(newQuantity);
        item.setPrice(product.getPrice());

        productRepository.save(product);
        return cartRepository.save(cart);
    }

    public Cart removeProductFromCart(Long cartId, Long productId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));

        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not found in cart: " + productId));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found in system: " + productId));

        int removedQuantity = item.getQuantity();
        product.setStock(product.getStock() + removedQuantity);
        productRepository.save(product);

        cart.getItems().remove(item);
        return cartRepository.save(cart);
    }
}
