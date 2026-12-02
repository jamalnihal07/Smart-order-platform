package com.smartorderlogistics.userservice.dto.request;

import com.smartorderlogistics.userservice.entity.RoleName;
import jakarta.validation.constraints.NotNull;

public class RoleRequest {

    @NotNull(message = "Role is required")
    private RoleName role;

    public RoleRequest() {
    }

    public RoleRequest(RoleName role) {
        this.role = role;
    }

    public RoleName getRole() {
        return role;
    }

    public void setRole(RoleName role) {
        this.role = role;
    }
}