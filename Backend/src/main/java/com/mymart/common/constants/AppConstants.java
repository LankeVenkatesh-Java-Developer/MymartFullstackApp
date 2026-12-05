package com.mymart.common.constants;

public final class AppConstants {

    private AppConstants() {
    }

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_CUSTOMER = "CUSTOMER";

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";
    public static final String STATUS_BLOCKED = "BLOCKED";

    public static final String ORDER_CREATED = "CREATED";
    public static final String ORDER_PAYMENT_PENDING = "PAYMENT_PENDING";
    public static final String ORDER_CONFIRMED = "CONFIRMED";
    public static final String ORDER_PROCESSING = "PROCESSING";
    public static final String ORDER_SHIPPED = "SHIPPED";
    public static final String ORDER_OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY";
    public static final String ORDER_DELIVERED = "DELIVERED";
    public static final String ORDER_CANCELLED = "CANCELLED";
    public static final String ORDER_PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String ORDER_REFUNDED = "REFUNDED";

    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_SUCCESS = "SUCCESS";
    public static final String PAYMENT_FAILED = "FAILED";
    public static final String PAYMENT_REFUNDED = "REFUNDED";

    public static final String NOTIFICATION_ORDER = "ORDER";
    public static final String NOTIFICATION_PAYMENT = "PAYMENT";
    public static final String NOTIFICATION_SHIPPING = "SHIPPING";
    public static final String NOTIFICATION_PROMOTION = "PROMOTION";
    public static final String NOTIFICATION_SYSTEM = "SYSTEM";

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 100;

    public static final double FREE_SHIPPING_THRESHOLD = 999.0; // in major currency units (INR)
    public static final double SHIPPING_FEE = 50.0;
    public static final double TAX_RATE = 0.18;
}
