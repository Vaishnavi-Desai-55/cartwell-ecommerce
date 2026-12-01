package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.AddressRequest;
import com.example.ecommerce_backend.dto.AddressResponse;

import java.util.List;

public interface AddressService {

    List<AddressResponse> getMyAddresses();

    AddressResponse getAddressById(Long id);

    AddressResponse createAddress(AddressRequest request);

    AddressResponse updateAddress(
            Long id,
            AddressRequest request);

    void deleteAddress(Long id);

    AddressResponse setDefaultAddress(Long id);
}