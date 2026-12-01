package com.example.ecommerce_backend.service.impl;

import com.example.ecommerce_backend.dto.AddressRequest;
import com.example.ecommerce_backend.dto.AddressResponse;
import com.example.ecommerce_backend.entity.Address;
import com.example.ecommerce_backend.entity.User;
import com.example.ecommerce_backend.exception.ResourceNotFoundException;
import com.example.ecommerce_backend.exception.UnauthorizedException;
import com.example.ecommerce_backend.repository.AddressRepository;
import com.example.ecommerce_backend.repository.UserRepository;
import com.example.ecommerce_backend.service.AddressService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> getMyAddresses() {

        User user = getCurrentUser();

        return addressRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AddressResponse getAddressById(Long id) {

        validateId(id);

        User user = getCurrentUser();

        Address address = getUserAddress(id, user.getId());

        return mapToResponse(address);
    }

    @Override
    @Transactional
    public AddressResponse createAddress(AddressRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Address request cannot be null");
        }

        User user = getCurrentUser();

        boolean makeDefault =
                Boolean.TRUE.equals(request.getIsDefault());

        if (makeDefault) {
            removeExistingDefault(user.getId());
        }

        Address address = Address.builder()
                .user(user)
                .fullName(request.getFullName())
                .contactNumber(request.getContactNumber())
                .addressLine1(request.getAddressLine1())
                .addressLine2(request.getAddressLine2())
                .city(request.getCity())
                .state(request.getState())
                .postalCode(request.getPostalCode())
                .landmark(request.getLandmark())
                .isDefault(makeDefault)
                .build();

        Address savedAddress =
                addressRepository.save(address);

        return mapToResponse(savedAddress);
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(
            Long id,
            AddressRequest request) {

        validateId(id);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Address request cannot be null");
        }

        User user = getCurrentUser();

        Address address =
                getUserAddress(id, user.getId());

        boolean makeDefault =
                Boolean.TRUE.equals(request.getIsDefault());

        if (makeDefault
                && !Boolean.TRUE.equals(address.getIsDefault())) {

            removeExistingDefault(user.getId());
        }

        address.setFullName(request.getFullName());
        address.setContactNumber(request.getContactNumber());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setLandmark(request.getLandmark());
        address.setIsDefault(makeDefault);

        Address updatedAddress =
                addressRepository.save(address);

        return mapToResponse(updatedAddress);
    }

    @Override
    @Transactional
    public void deleteAddress(Long id) {

        validateId(id);

        User user = getCurrentUser();

        Address address =
                getUserAddress(id, user.getId());

        addressRepository.delete(address);
    }

    @Override
    @Transactional
    public AddressResponse setDefaultAddress(Long id) {

        validateId(id);

        User user = getCurrentUser();

        Address address =
                getUserAddress(id, user.getId());

        if (!Boolean.TRUE.equals(address.getIsDefault())) {

            removeExistingDefault(user.getId());

            address.setIsDefault(true);

            address = addressRepository.save(address);
        }

        return mapToResponse(address);
    }

    private void validateId(Long id) {

        if (id == null || id < 1) {
            throw new IllegalArgumentException(
                    "Address id must be a positive number");
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new UnauthorizedException(
                    "User is not authenticated");
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user not found"));
    }

    private Address getUserAddress(
            Long addressId,
            Long userId) {

        return addressRepository
                .findByIdAndUserId(
                        addressId,
                        userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Address not found"));
    }

    private void removeExistingDefault(Long userId) {

        addressRepository
                .findByUserIdAndIsDefaultTrue(userId)
                .ifPresent(address -> {

                    address.setIsDefault(false);

                    addressRepository.save(address);
                });
    }

    private AddressResponse mapToResponse(
            Address address) {

        return AddressResponse.builder()
                .id(address.getId())
                .userId(address.getUser().getId())
                .fullName(address.getFullName())
                .contactNumber(address.getContactNumber())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .city(address.getCity())
                .state(address.getState())
                .postalCode(address.getPostalCode())
                .landmark(address.getLandmark())
                .isDefault(address.getIsDefault())
                .build();
    }
}