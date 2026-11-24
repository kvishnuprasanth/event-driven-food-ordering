package com.foodorder.store.controller;

import com.foodorder.store.dto.StoreRequest;
import com.foodorder.store.dto.StoreResponse;
import com.foodorder.store.service.StoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @PostMapping
    public ResponseEntity<StoreResponse> create(@Valid @RequestBody StoreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(storeService.create(request));
    }

    @GetMapping
    public ResponseEntity<List<StoreResponse>> getAll() {
        return ResponseEntity.ok(storeService.getAll());
    }

    @GetMapping("/vendor/{vendorId}")
    public ResponseEntity<List<StoreResponse>> getByVendor(@PathVariable String vendorId) {
        return ResponseEntity.ok(storeService.getByVendor(vendorId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(storeService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StoreResponse> update(@PathVariable String id,
                                                @RequestBody StoreRequest request) {
        return ResponseEntity.ok(storeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        storeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
