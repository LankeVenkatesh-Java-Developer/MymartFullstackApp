package com.mymart.identity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.mymart.user", "com.mymart.seller", "com.mymart.common"})
@EntityScan({"com.mymart.user.entity", "com.mymart.seller.entity", "com.mymart.common.outbox"})
@EnableJpaRepositories({"com.mymart.user.repository", "com.mymart.seller.repository", "com.mymart.common.outbox"})
public class IdentityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }
}
