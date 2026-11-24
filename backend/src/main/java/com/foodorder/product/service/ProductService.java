package com.foodorder.product.service;

import com.foodorder.product.dto.ProductRequest;
import com.foodorder.product.dto.ProductResponse;
import com.foodorder.product.entity.Product;
import com.foodorder.product.repository.ProductRepository;
import com.foodorder.store.entity.Store;
import com.foodorder.store.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;

    @Transactional
    public ProductResponse create(String storeId, ProductRequest request) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new IllegalArgumentException("Store not found: " + storeId));
        Product product = productRepository.save(Product.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .available(request.available() != null ? request.available() : true)
                .store(store)
                .build());
        return toResponse(product);
    }

    public List<ProductResponse> getByStore(String storeId) {
        return productRepository.findByStoreId(storeId).stream().map(this::toResponse).toList();
    }

    public List<ProductResponse> getAvailableByStore(String storeId) {
        return productRepository.findByStoreIdAndAvailableTrue(storeId).stream().map(this::toResponse).toList();
    }

    public ProductResponse getById(String id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ProductResponse update(String id, ProductRequest request) {
        Product product = findOrThrow(id);
        if (request.name() != null)        product.setName(request.name());
        if (request.description() != null) product.setDescription(request.description());
        if (request.price() > 0)           product.setPrice(request.price());
        if (request.available() != null)   product.setAvailable(request.available());
        return toResponse(productRepository.save(product));
    }

    public void delete(String id) {
        productRepository.deleteById(id);
    }

    private Product findOrThrow(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(),
                p.isAvailable(), p.getStore().getId(), p.getStore().getName());
    }
}
