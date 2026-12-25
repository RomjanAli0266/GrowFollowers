
package com.growfollowers.user.dto;

import java.time.LocalDateTime;

public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String role;
    private LocalDateTime createdAt;
    private boolean active;
    private String acquisitionSource;

    public UserResponse() {
    }

    public UserResponse(
            Long id,
            String fullName,
            String email,
            String role,
            LocalDateTime createdAt
    ) {
        this(id, fullName, email, role, createdAt, true, "UNKNOWN");
    }

    public UserResponse(
            Long id,
            String fullName,
            String email,
            String role,
            LocalDateTime createdAt,
            boolean active
    ) {
        this(id, fullName, email, role, createdAt, active, "UNKNOWN");
    }

    public UserResponse(
            Long id,
            String fullName,
            String email,
            String role,
            LocalDateTime createdAt,
            boolean active,
            String acquisitionSource
    ) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
        this.active = active;
        this.acquisitionSource = acquisitionSource;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getAcquisitionSource() {
        return acquisitionSource;
    }

    public void setAcquisitionSource(String acquisitionSource) {
        this.acquisitionSource = acquisitionSource;
    }
}
