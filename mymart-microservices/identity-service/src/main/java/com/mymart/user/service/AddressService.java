package com.mymart.user.service;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.user.dto.AddressRequest;
import com.mymart.user.dto.AddressResponse;
import com.mymart.user.entity.Address;
import com.mymart.user.entity.AddressType;
import com.mymart.user.entity.User;
import com.mymart.user.repository.AddressRepository;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public List<AddressResponse> getMyAddresses() {
        Long userId = SecurityUtils.getCurrentUserId();
        return addressRepository.findByUser_IdOrderByIsDefaultDescCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public AddressResponse getAddressById(Long id) {
        Address address = findOwned(id);
        return toResponse(address);
    }

    @Transactional
    public AddressResponse createAddress(AddressRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        boolean makeDefault = Boolean.TRUE.equals(request.getIsDefault())
                || addressRepository.findByUser_IdOrderByIsDefaultDescCreatedAtDesc(user.getId()).isEmpty();

        if (makeDefault) {
            addressRepository.clearDefaultForUser(user.getId());
        }

        Address address = Address.builder()
                .user(user)
                .fullName(request.getFullName().trim())
                .mobile(request.getMobile())
                .addressLine1(request.getAddressLine1().trim())
                .addressLine2(request.getAddressLine2())
                .city(request.getCity().trim())
                .state(request.getState().trim())
                .postalCode(request.getPostalCode())
                .country(request.getCountry() != null && !request.getCountry().isBlank()
                        ? request.getCountry() : "India")
                .addressType(request.getAddressType() != null ? request.getAddressType() : AddressType.HOME)
                .isDefault(makeDefault)
                .build();
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(Long id, AddressRequest request) {
        Address address = findOwned(id);
        address.setFullName(request.getFullName().trim());
        address.setMobile(request.getMobile());
        address.setAddressLine1(request.getAddressLine1().trim());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity().trim());
        address.setState(request.getState().trim());
        address.setPostalCode(request.getPostalCode());
        if (request.getCountry() != null && !request.getCountry().isBlank()) {
            address.setCountry(request.getCountry());
        }
        if (request.getAddressType() != null) {
            address.setAddressType(request.getAddressType());
        }
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long id) {
        Address address = findOwned(id);
        addressRepository.delete(address);
    }

    @Transactional
    public AddressResponse setDefault(Long id) {
        Address address = findOwned(id);
        addressRepository.clearDefaultForUser(address.getUser().getId());
        address.setDefault(true);
        return toResponse(addressRepository.save(address));
    }

    private Address findOwned(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        return addressRepository.findByIdAndUser_Id(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
    }

    private AddressResponse toResponse(Address a) {
        return AddressResponse.builder()
                .id(a.getId())
                .userId(a.getUser() != null ? a.getUser().getId() : null)
                .fullName(a.getFullName())
                .mobile(a.getMobile())
                .addressLine1(a.getAddressLine1())
                .addressLine2(a.getAddressLine2())
                .city(a.getCity())
                .state(a.getState())
                .postalCode(a.getPostalCode())
                .country(a.getCountry())
                .addressType(a.getAddressType().name())
                .isDefault(a.isDefault())
                .build();
    }
}
