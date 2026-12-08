package com.mymart.user.dto;

import com.mymart.user.entity.UserStatus;
import lombok.Data;

@Data
public class UserStatusUpdateRequest {
    private UserStatus status;
}
