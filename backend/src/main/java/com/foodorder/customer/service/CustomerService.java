package com.foodorder.customer.service;

import com.foodorder.customer.dto.CustomerResponse;
import com.foodorder.customer.dto.CustomerUpdateRequest;
import com.foodorder.customer.entity.Customer;
import com.foodorder.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    public List<CustomerResponse> getAll() {
        return customerRepository.findAll().stream().map(this::toResponse).toList();
    }

    public CustomerResponse getById(String id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public CustomerResponse update(String id, CustomerUpdateRequest request, String currentUserEmail) {
        Customer customer = findOrThrow(id);
        // Only the customer themselves or an admin can update
        if (!customer.getUser().getEmail().equals(currentUserEmail)) {
            throw new AccessDeniedException("You can only update your own profile");
        }
        if (request.fullName() != null)  customer.setFullName(request.fullName());
        if (request.phone() != null)     customer.setPhone(request.phone());
        if (request.address() != null)   customer.setAddress(request.address());
        return toResponse(customerRepository.save(customer));
    }

    public void delete(String id) {
        customerRepository.deleteById(id);
    }

    private Customer findOrThrow(String id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + id));
    }

    private CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(c.getId(), c.getUser().getEmail(), c.getFullName(), c.getPhone(), c.getAddress());
    }
}
