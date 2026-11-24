package com.foodorder.vendor.controller;

import com.foodorder.vendor.dto.VendorResponse;
import com.foodorder.vendor.dto.VendorUpdateRequest;
import com.foodorder.vendor.service.VendorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/vendors")
@RequiredArgsConstructor
public class VendorController {

    private final VendorService vendorService;

    @GetMapping
    public ResponseEntity<List<VendorResponse>> getAll() {
        return ResponseEntity.ok(vendorService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VendorResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(vendorService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VendorResponse> update(@PathVariable String id,
                                                 @RequestBody VendorUpdateRequest request) {
        return ResponseEntity.ok(vendorService.update(id, request));
    }

    /** Admin only */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        vendorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
