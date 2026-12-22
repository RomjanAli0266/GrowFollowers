
package com.growfollowers.user.config;

import com.growfollowers.user.entity.AdminRoleLock;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;

@Configuration
public class AdminRoleLockInitializer {

    @Bean
    ApplicationRunner initializeAdminRoleLock(
            AdminRoleLockRepository repository) {

        return args -> createLockRecord(repository);
    }

    @Transactional
    public void createLockRecord(AdminRoleLockRepository repository) {

        if (!repository.existsById(1L)) {
            repository.saveAndFlush(new AdminRoleLock(1L));
        }
    }
}
