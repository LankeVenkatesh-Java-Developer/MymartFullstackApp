package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

/**
 * Feign client to inventory-service for recording stock transactions.
 */
@FeignClient(name = "inventory-service", contextId = "orderInventoryClient",
        fallbackFactory = InventoryClientFallbackFactory.class)
public interface InventoryClient {

    @PostMapping("/internal/inventory/transactions")
    ApiResponse<List<Map<String, Object>>> recordTransactions(@RequestBody List<Map<String, Object>> transactions);
}
