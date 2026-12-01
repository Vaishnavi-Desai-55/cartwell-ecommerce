package com.example.ecommerce_backend.security;

import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        if (email == null
                || email.isBlank()) {
            throw new UsernameNotFoundException(
                    "Username cannot be empty");
        }

        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "User not found"));

        if (user.getEmail() == null
                || user.getEmail().isBlank()) {
            throw new UsernameNotFoundException(
                    "User account has invalid email");
        }

        if (user.getPassword() == null
                || user.getPassword().isBlank()) {
            throw new UsernameNotFoundException(
                    "User account has invalid credentials");
        }

        if (user.getRole() == null) {
            throw new UsernameNotFoundException(
                    "User account has no assigned role");
        }

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPassword())
                .authorities(
                        new SimpleGrantedAuthority(
                                "ROLE_"
                                        + user.getRole().name()))
                .disabled(!user.getEnabled())
                .build();
    }
}