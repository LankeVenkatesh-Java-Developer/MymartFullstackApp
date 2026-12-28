package com.mymart.user.controller;

import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.ApiResponse;
import com.mymart.user.dto.AddressResponse;
import com.mymart.user.dto.UserResponse;
import com.mymart.user.entity.Address;
import com.mymart.user.entity.User;
import com.mymart.user.repository.AddressRepository;
import com.mymart.user.repository.UserRepository;
import com.mymart.user.service.AuthService;
import com.mymart.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Internal service-to-service endpoints. Not exposed through the API gateway
 * (gateway has no /internal/** route) - reachable only inside the cluster.
 * Used by order-service, cart-service, admin-service etc. via Feign.
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "Service-to-service user/address lookups (not publicly routed)")
public class InternalUserController {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final UserService userService;

    @PostMapping("/users")
    @Operation(summary = "Create a user account (internal, service-to-service)")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @jakarta.validation.Valid @RequestBody com.mymart.user.dto.InternalUserCreateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("User created", userService.createUserInternal(request)));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user summary by ID (internal)")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(ApiResponse.success(AuthService.toUserResponse(user)));
    }

    @GetMapping("/users/by-ids")
    @Operation(summary = "Get multiple users by IDs (internal)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersByIds(@RequestParam List<Long> ids) {
        List<UserResponse> users = userRepository.findAllById(ids).stream()
                .map(AuthService::toUserResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/users/by-email/{email}")
    @Operation(summary = "Get user by email (internal)")
    public ResponseEntity<ApiResponse<UserResponse>> getUserByEmail(@PathVariable String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(ApiResponse.success(AuthService.toUserResponse(user)));
    }

    @GetMapping("/users/admins")
    @Operation(summary = "Get all admin users (internal, e.g. for notification recipients)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAdmins() {
        List<UserResponse> admins = userRepository.findByRole(com.mymart.user.entity.Role.ADMIN).stream()
                .map(AuthService::toUserResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(admins));
    }

    @GetMapping("/addresses/{id}")
    @Operation(summary = "Get address by ID (internal, no ownership check)")
    public ResponseEntity<ApiResponse<AddressResponse>> getAddress(@PathVariable Long id) {
        Address address = addressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found"));
        return ResponseEntity.ok(ApiResponse.success(toAddressResponse(address)));
    }

    @GetMapping("/addresses/user/{userId}")
    @Operation(summary = "Get all addresses for a user (internal)")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getAddressesByUser(@PathVariable Long userId) {
        List<AddressResponse> addresses = addressRepository
                .findByUser_IdOrderByIsDefaultDescCreatedAtDesc(userId).stream()
                .map(this::toAddressResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(addresses));
    }

    @GetMapping("/addresses/user/{userId}/default")
    @Operation(summary = "Get default address for a user (internal)")
    public ResponseEntity<ApiResponse<Map<String, AddressResponse>>> getDefaultAddress(@PathVariable Long userId) {
        return addressRepository.findByUser_IdAndIsDefaultTrue(userId)
                .map(a -> ResponseEntity.ok(ApiResponse.success(Map.of("address", toAddressResponse(a)))))
                .orElse(ResponseEntity.ok(ApiResponse.success(Map.of())));
    }

    // ------------------------------------------------------------------
    // Admin dashboard aggregates (consumed by admin-service)
    // ------------------------------------------------------------------

    @GetMapping("/users/list")
    @Operation(summary = "Paginated user list with filters (internal)")
    public ResponseEntity<ApiResponse<com.mymart.common.response.PageResponse<UserResponse>>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(userService.getAllUsers(search, status, role, page, limit)));
    }

    @PutMapping("/users/{id}/status")
    @Operation(summary = "Update user status (internal)")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(
            @PathVariable Long id, @RequestBody com.mymart.user.dto.UserStatusUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(userService.updateUserStatus(id, request)));
    }

    @GetMapping("/users/recent")
    @Operation(summary = "Most recently registered users (internal)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getRecentUsers(
            @RequestParam(defaultValue = "5") int limit) {
        int size = Math.min(Math.max(limit, 1), 50);
        List<UserResponse> users = userRepository.findAll(
                        org.springframework.data.domain.PageRequest.of(0, size,
                                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")))
                .getContent().stream()
                .map(AuthService::toUserResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/users/count")
    @Operation(summary = "Count users by role (internal)")
    public ResponseEntity<ApiResponse<Map<String, Long>>> countByRole(
            @RequestParam(required = false) String role) {
        if (role == null || role.isBlank()) {
            return ResponseEntity.ok(ApiResponse.success(Map.of("count", userRepository.count())));
        }
        return ResponseEntity.ok(ApiResponse.success(Map.of("count",
                userRepository.countByRole(com.mymart.user.entity.Role.valueOf(role.toUpperCase())))));
    }

    private AddressResponse toAddressResponse(Address a) {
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
