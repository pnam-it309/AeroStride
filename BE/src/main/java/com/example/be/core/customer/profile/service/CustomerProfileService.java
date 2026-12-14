package com.example.be.core.customer.profile.service;

import com.example.be.core.customer.profile.model.request.CustomerAddressRequest;
import com.example.be.core.customer.profile.model.request.CustomerChangePasswordRequest;
import com.example.be.core.customer.profile.model.request.CustomerUpdateProfileRequest;
import com.example.be.core.customer.profile.model.response.CustomerProfileResponse;
import com.example.be.entity.DiaChi;

import java.util.List;

public interface CustomerProfileService {
    CustomerProfileResponse getMyProfile(String username);
    void updateProfile(String username, CustomerUpdateProfileRequest request);
    void changePassword(String username, CustomerChangePasswordRequest request);
    List<DiaChi> getMyAddresses(String username);
    DiaChi addAddress(String username, CustomerAddressRequest request);
    DiaChi updateAddress(String username, String id, CustomerAddressRequest request);
    void deleteAddress(String username, String id);
    DiaChi setDefaultAddress(String username, String id);
}
