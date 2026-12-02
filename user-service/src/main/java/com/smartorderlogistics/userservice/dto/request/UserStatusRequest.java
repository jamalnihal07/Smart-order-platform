package com.smartorderlogistics.userservice.dto.request;

import com.smartorderlogistics.userservice.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public class UserStatusRequest {

    @NotNull(message = "Status is required")
    private UserStatus status;

    public UserStatusRequest() {
    }

    public UserStatusRequest(UserStatus status) {
        this.status = status;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }
}