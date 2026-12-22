
package com.growfollowers.user.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_role_lock")
public class AdminRoleLock {

    @Id
    private Long id;

    public AdminRoleLock() {
    }

    public AdminRoleLock(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
