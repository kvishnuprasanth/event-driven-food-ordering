package com.foodorder.store.service;

import com.foodorder.store.dto.StoreRequest;
import com.foodorder.store.dto.StoreResponse;
import com.foodorder.store.entity.Store;
import com.foodorder.store.repository.StoreRepository;
import com.foodorder.vendor.entity.Vendor;
import com.foodorder.vendor.repository.VendorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;
    private final VendorRepository vendorRepository;

    @Transactional
    public StoreResponse create(StoreRequest request) {
        Vendor vendor = vendorRepository.findById(request.vendorId())
                .orElseThrow(() -> new IllegalArgumentException("Vendor not found: " + request.vendorId()));
        Store store = storeRepository.save(Store.builder()
                .name(request.name())
                .address(request.address())
                .phone(request.phone())
                .vendor(vendor)
                .build());
        return toResponse(store);
    }

    public List<StoreResponse> getAll() {
        return storeRepository.findAll().stream().map(this::toResponse).toList();
    }

    public List<StoreResponse> getByVendor(String vendorId) {
        return storeRepository.findByVendorId(vendorId).stream().map(this::toResponse).toList();
    }

    public StoreResponse getById(String id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public StoreResponse update(String id, StoreRequest request) {
        Store store = findOrThrow(id);
        if (request.name() != null)    store.setName(request.name());
        if (request.address() != null) store.setAddress(request.address());
        if (request.phone() != null)   store.setPhone(request.phone());
        return toResponse(storeRepository.save(store));
    }

    public void delete(String id) {
        storeRepository.deleteById(id);
    }

    private Store findOrThrow(String id) {
        return storeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Store not found: " + id));
    }

    private StoreResponse toResponse(Store s) {
        return new StoreResponse(s.getId(), s.getName(), s.getAddress(), s.getPhone(),
                s.getVendor().getId(), s.getVendor().getBusinessName());
    }
}
