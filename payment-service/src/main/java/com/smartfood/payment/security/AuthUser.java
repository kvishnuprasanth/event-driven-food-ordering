package com.smartfood.payment.security;

/** Caller identity taken from the backend-issued JWT. */
public record AuthUser(String id, String email, String role) {
}
