package com.mymart.order.client;

import com.mymart.common.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class InventoryClientFallbackFactory implements FallbackFactory<InventoryClient> {

    @Override
    public InventoryClient create(Throwable cause) {
        return transactions -> {
            log.warn("Inventory-service unavailable for transaction recording: {}", cause.getMessage());
            return ApiResponse.error("Inventory service unavailable");
        };
    }
}
