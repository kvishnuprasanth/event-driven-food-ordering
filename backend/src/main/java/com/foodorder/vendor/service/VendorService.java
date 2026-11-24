package com.foodorder.vendor.service;

import com.foodorder.vendor.dto.VendorResponse;
import com.foodorder.vendor.dto.VendorUpdateRequest;
import com.foodorder.vendor.entity.Vendor;
import com.foodorder.vendor.repository.VendorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VendorService {

    private final VendorRepository vendorRepository;

    public List<VendorResponse> getAll() {
        return vendorRepository.findAll().stream().map(this::toResponse).toList();
    }

    public VendorResponse getById(String id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public VendorResponse update(String id, VendorUpdateRequest request) {
        Vendor vendor = findOrThrow(id);
        if (request.businessName() != null) vendor.setBusinessName(request.businessName());
        if (request.phone() != null)        vendor.setPhone(request.phone());
        if (request.address() != null)      vendor.setAddress(request.address());
        return toResponse(vendorRepository.save(vendor));
    }

    public void delete(String id) {
        vendorRepository.deleteById(id);
    }

    private Vendor findOrThrow(String id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found: " + id));
    }

    public VendorResponse toResponse(Vendor v) {
        return new VendorResponse(v.getId(), v.getUser().getEmail(), v.getBusinessName(), v.getPhone(), v.getAddress());
    }
}
