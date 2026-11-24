package com.foodorder.auth.service;

import com.foodorder.auth.dto.AuthResponse;
import com.foodorder.auth.dto.LoginRequest;
import com.foodorder.auth.dto.RegisterRequest;
import com.foodorder.customer.entity.Customer;
import com.foodorder.customer.repository.CustomerRepository;
import com.foodorder.security.JwtUtil;
import com.foodorder.user.entity.Role;
import com.foodorder.user.entity.User;
import com.foodorder.user.repository.UserRepository;
import com.foodorder.vendor.entity.Vendor;
import com.foodorder.vendor.repository.VendorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final VendorRepository vendorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered: " + request.email());
        }

        Role role = request.role() != null ? request.role() : Role.CUSTOMER;

        User user = userRepository.save(User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(role)
                .build());

        // Create profile based on role
        if (role == Role.CUSTOMER) {
            customerRepository.save(Customer.builder()
                    .user(user)
                    .fullName(request.fullName())
                    .phone(request.phone())
                    .build());
        } else if (role == Role.VENDOR) {
            vendorRepository.save(Vendor.builder()
                    .user(user)
                    .businessName(request.fullName())
                    .phone(request.phone())
                    .build());
        }

        return new AuthResponse(jwtUtil.generateToken(user), user.getEmail(), role.name(), user.getId());
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return new AuthResponse(jwtUtil.generateToken(user), user.getEmail(), user.getRole().name(), user.getId());
    }
}
