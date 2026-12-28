package com.mymart.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.mymart.notification", "com.mymart.admin",
        "com.mymart.content", "com.mymart.platform", "com.mymart.common"})
@EntityScan({"com.mymart.notification.entity", "com.mymart.content.entity"})
@EnableJpaRepositories({"com.mymart.notification.repository", "com.mymart.content.repository"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.mymart.notification.client", "com.mymart.admin.client"})
public class PlatformServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlatformServiceApplication.class, args);
    }
}
