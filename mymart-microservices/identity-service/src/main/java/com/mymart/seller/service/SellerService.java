package com.mymart.seller.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.ForbiddenException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.user.dto.InternalUserCreateRequest;
import com.mymart.user.dto.UserResponse;
import com.mymart.user.service.UserService;
import com.mymart.seller.dto.SellerProfileResponse;
import com.mymart.seller.dto.SellerRegisterRequest;
import com.mymart.seller.dto.SellerStatusUpdateRequest;
import com.mymart.seller.entity.Seller;
import com.mymart.seller.entity.SellerStatus;
import com.mymart.seller.repository.SellerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerService {

    private final SellerRepository sellerRepository;
    private final UserService userService;

    /**
     * Public seller registration: provisions a SELLER user account via
     * user-service, then creates a PENDING seller profile. The seller must be
     * approved by an admin before protected selling operations are allowed.
     */
    @Transactional
    public SellerProfileResponse register(SellerRegisterRequest request) {
        if (sellerRepository.existsByStoreNameIgnoreCase(request.getStoreName().trim())) {
            throw new BadRequestException("Store name is already taken");
        }

        InternalUserCreateRequest userRequest = new InternalUserCreateRequest();
        userRequest.setFirstName(request.getFirstName());
        userRequest.setLastName(request.getLastName());
        userRequest.setEmail(request.getEmail());
        userRequest.setMobile(request.getMobile());
        userRequest.setPassword(request.getPassword());
        userRequest.setRole("SELLER");

        UserResponse user = userService.createUserInternal(userRequest);
        Long userId = user.getId();

        Seller seller = Seller.builder()
                .userId(userId)
                .storeName(request.getStoreName().trim())
                .description(request.getDescription())
                .contactEmail(request.getContactEmail())
                .contactMobile(request.getContactMobile())
                .addressLine1(request.getAddressLine1())
                .addressLine2(request.getAddressLine2())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .bankAccountName(request.getBankAccountName())
                .bankAccountNumber(request.getBankAccountNumber())
                .bankIfsc(request.getBankIfsc())
                .upiId(request.getUpiId())
                .gstNumber(request.getGstNumber())
                .documents(request.getDocuments())
                .status(SellerStatus.PENDING)
                .build();
        seller = sellerRepository.save(seller);
        log.info("Seller registered: id={}, userId={}, store={}", seller.getId(), userId, seller.getStoreName());
        return toResponse(seller);
    }

    /** Current seller's own profile. Requires ROLE_SELLER. */
    public SellerProfileResponse getMyProfile() {
        return toResponse(findMySeller());
    }

    /** Update own profile. Only allowed while PENDING or APPROVED. */
    @Transactional
    public SellerProfileResponse updateMyProfile(SellerRegisterRequest request) {
        Seller seller = findMySeller();
        if (seller.getStatus() == SellerStatus.REJECTED || seller.getStatus() == SellerStatus.SUSPENDED) {
            throw new ForbiddenException("Seller account is " + seller.getStatus().name().toLowerCase());
        }
        if (!seller.getStoreName().equalsIgnoreCase(request.getStoreName().trim())
                && sellerRepository.existsByStoreNameIgnoreCase(request.getStoreName().trim())) {
            throw new BadRequestException("Store name is already taken");
        }
        seller.setStoreName(request.getStoreName().trim());
        seller.setDescription(request.getDescription());
        seller.setContactEmail(request.getContactEmail());
        seller.setContactMobile(request.getContactMobile());
        seller.setAddressLine1(request.getAddressLine1());
        seller.setAddressLine2(request.getAddressLine2());
        seller.setCity(request.getCity());
        seller.setState(request.getState());
        seller.setPincode(request.getPincode());
        seller.setBankAccountName(request.getBankAccountName());
        seller.setBankAccountNumber(request.getBankAccountNumber());
        seller.setBankIfsc(request.getBankIfsc());
        seller.setUpiId(request.getUpiId());
        seller.setGstNumber(request.getGstNumber());
        seller.setDocuments(request.getDocuments());
        return toResponse(sellerRepository.save(seller));
    }

    /** Admin: paginated seller list with optional status/search filters. */
    public PageResponse<SellerProfileResponse> getSellers(String status, String search, int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        SellerStatus statusEnum = parseStatus(status);
        Page<Seller> result = (statusEnum == null && (search == null || search.isBlank()))
                ? sellerRepository.findAll(pageable)
                : sellerRepository.search(statusEnum,
                        (search == null || search.isBlank()) ? null : search.trim(), pageable);
        return PageResponse.of(result, this::toResponse);
    }

    public SellerProfileResponse getSellerById(Long id) {
        return toResponse(sellerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found")));
    }

    /** Admin: approve / reject / suspend / reactivate a seller. */
    @Transactional
    public SellerProfileResponse updateSellerStatus(Long id, SellerStatusUpdateRequest request) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found"));
        SellerStatus newStatus;
        try {
            newStatus = SellerStatus.valueOf(request.getStatus().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid seller status: " + request.getStatus());
        }
        seller.setStatus(newStatus);
        seller.setRejectionReason(newStatus == SellerStatus.REJECTED ? request.getReason() : null);
        seller.setReviewedBy(SecurityUtils.getCurrentUserId());
        seller.setReviewedAt(LocalDateTime.now());
        return toResponse(sellerRepository.save(seller));
    }

    /** Guard used by other services/flows: only APPROVED sellers may operate. */
    public Seller requireApprovedSeller(Long userId) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found"));
        if (seller.getStatus() != SellerStatus.APPROVED) {
            throw new ForbiddenException("Seller account is not approved (status: "
                    + seller.getStatus().name() + ")");
        }
        return seller;
    }

    private Seller findMySeller() {
        Long userId = SecurityUtils.getCurrentUserId();
        return sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found"));
    }

    private SellerStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return SellerStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid seller status filter: " + status);
        }
    }

    private SellerProfileResponse toResponse(Seller s) {
        return SellerProfileResponse.builder()
                .id(s.getId())
                .userId(s.getUserId())
                .storeName(s.getStoreName())
                .description(s.getDescription())
                .contactEmail(s.getContactEmail())
                .contactMobile(s.getContactMobile())
                .addressLine1(s.getAddressLine1())
                .addressLine2(s.getAddressLine2())
                .city(s.getCity())
                .state(s.getState())
                .pincode(s.getPincode())
                .country(s.getCountry())
                .bankAccountName(s.getBankAccountName())
                .bankAccountNumber(s.getBankAccountNumber())
                .bankIfsc(s.getBankIfsc())
                .upiId(s.getUpiId())
                .gstNumber(s.getGstNumber())
                .documents(s.getDocuments())
                .status(s.getStatus().name())
                .rejectionReason(s.getRejectionReason())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
