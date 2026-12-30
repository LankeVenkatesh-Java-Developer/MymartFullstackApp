package com.mymart.ai.service;

import org.springframework.stereotype.Service;

/**
 * Store policy knowledge for the AI assistant.
 *
 * No standalone policy documents exist in the repository yet, so the canonical
 * policy facts (mirroring the storefront copy in CheckoutPage/Footer) are kept
 * here as the single source of truth for the assistant. When formal policy
 * documents are added, this service should be replaced by a document/RAG
 * lookup without changing the tool interface.
 */
@Service
public class PolicyService {

    public String shippingPolicy() {
        return """
                MyMart Shipping Policy:
                - Free shipping on orders above ₹500; a nominal shipping fee applies below that.
                - Orders are dispatched from our warehouse and delivered across India.
                - Cash on Delivery (COD) and online payments (cards/UPI via Razorpay) are supported.
                - Delivery timelines vary by location; the estimated delivery date is shown on each order.
                - Track any order from My Account > My Orders > order details.
                """;
    }

    public String returnPolicy() {
        return """
                MyMart Return & Refund Policy:
                - 7-day return window for eligible products from the date of delivery.
                - Products must be unused, in original packaging with tags and accessories.
                - Perishable, personal-care and final-sale items may not be returnable — check the product page.
                - To return: go to My Orders, open the order, and raise a return request.
                - Refunds are processed to the original payment method after the returned item is received and inspected.
                """;
    }
}
