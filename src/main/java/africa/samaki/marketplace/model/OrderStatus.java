
package africa.samaki.marketplace.model;

public enum OrderStatus {
    PENDING,            // Order created, awaiting seller acceptance
    ORDER_CREATED,      // Equivalent to PENDING
    ACCEPTED,           // Seller accepted order, awaiting payment or dispatch
    PAYMENT_PENDING,    // Awaiting buyer payment
    PAYMENT_CONFIRMED,  // Buyer payment confirmed
    PROCESSING,         // Seller preparing harvest / packing
    DISPATCHED,         // Given to delivery rider / in transit
    DELIVERED,          // Delivered to buyer destination
    COMPLETED,          // Order fulfilled and confirmed by buyer
    DECLINED,           // Seller declined order
    CANCELLED,          // Cancelled before fulfillment
    DISPUTED,           // Dispute logged
    REFUNDED            // Refund issued
}
