package com.mymart.commerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.mymart.cart", "com.mymart.order",
        "com.mymart.payment", "com.mymart.commerce", "com.mymart.common"})
@EntityScan({"com.mymart.cart.entity", "com.mymart.order.entity",
        "com.mymart.payment.entity", "com.mymart.common.outbox"})
@EnableJpaRepositories({"com.mymart.cart.repository", "com.mymart.order.repository",
        "com.mymart.payment.repository", "com.mymart.common.outbox"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.mymart.cart.client", "com.mymart.order.client"})
public class CommerceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommerceServiceApplication.class, args);
    }
}
