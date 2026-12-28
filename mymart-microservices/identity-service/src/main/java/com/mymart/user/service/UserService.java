package com.mymart.user.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.DuplicateResourceException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.response.PageResponse;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.user.dto.UserResponse;
import com.mymart.user.dto.UserStatusUpdateRequest;
import com.mymart.user.entity.Role;
import com.mymart.user.entity.User;
import com.mymart.user.entity.UserStatus;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PageResponse<UserResponse> getAllUsers(String search, String status, String role,
                                                  int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.min(limit, 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        UserStatus statusEnum = parseStatus(status);
        Role roleEnum = parseRole(role);
        Page<User> result = userRepository.search(
                (search == null || search.isBlank()) ? null : search.trim(),
                statusEnum, roleEnum, pageable);
        return PageResponse.of(result, AuthService::toUserResponse);
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return AuthService.toUserResponse(user);
    }

    @Transactional
    public UserResponse updateUserStatus(Long id, UserStatusUpdateRequest request) {
        if (request.getStatus() == null) {
            throw new BadRequestException("Status is required");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN && request.getStatus() != UserStatus.ACTIVE
                && user.getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BadRequestException("You cannot deactivate your own admin account");
        }
        user.setStatus(request.getStatus());
        return AuthService.toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be deleted");
        }
        user.setStatus(UserStatus.INACTIVE);
        userRepository.save(user);
    }

    /**
     * Creates a user account on behalf of another service (e.g. seller-service
     * registering a SELLER). Only CUSTOMER and SELLER roles may be created here;
     * ADMIN accounts are never provisioned through this path.
     */
    @Transactional
    public UserResponse createUserInternal(com.mymart.user.dto.InternalUserCreateRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (userRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }
        Role role;
        try {
            role = Role.valueOf(request.getRole().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + request.getRole());
        }
        if (role == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be created via this endpoint");
        }
        User user = User.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(email)
                .mobile(request.getMobile())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .status(UserStatus.ACTIVE)
                .emailVerified(false)
                .build();
        return AuthService.toUserResponse(userRepository.save(user));
    }

    private UserStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return UserStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + status);
        }
    }

    private Role parseRole(String role) {
        if (role == null || role.isBlank()) return null;
        try {
            return Role.valueOf(role.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + role);
        }
    }
}
