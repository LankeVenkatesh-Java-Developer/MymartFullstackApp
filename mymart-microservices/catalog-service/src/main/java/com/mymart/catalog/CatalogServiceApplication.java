package com.mymart.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {"com.mymart.category", "com.mymart.product",
        "com.mymart.inventory", "com.mymart.review", "com.mymart.common"})
@EntityScan({"com.mymart.category.entity", "com.mymart.product.entity",
        "com.mymart.inventory.entity", "com.mymart.review.entity"})
@EnableJpaRepositories({"com.mymart.category.repository", "com.mymart.product.repository",
        "com.mymart.inventory.repository", "com.mymart.review.repository"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.mymart.review.client"})
public class CatalogServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogServiceApplication.class, args);
    }
}
