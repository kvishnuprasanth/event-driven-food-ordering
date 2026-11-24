package com.foodorder.product.controller;

import com.foodorder.product.dto.ProductRequest;
import com.foodorder.product.dto.ProductResponse;
import com.foodorder.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping("/stores/{storeId}/products")
    public ResponseEntity<ProductResponse> create(@PathVariable String storeId,
                                                  @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(storeId, request));
    }

    @GetMapping("/stores/{storeId}/products")
    public ResponseEntity<List<ProductResponse>> getByStore(@PathVariable String storeId,
                                                            @RequestParam(defaultValue = "false") boolean availableOnly) {
        List<ProductResponse> products = availableOnly
                ? productService.getAvailableByStore(storeId)
                : productService.getByStore(storeId);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(productService.getById(id));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ProductResponse> update(@PathVariable String id,
                                                  @RequestBody ProductRequest request) {
        return ResponseEntity.ok(productService.update(id, request));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
