package africa.samaki.marketplace.model;

public enum DeliveryStatus {
    REQUESTED,          // Buyer requested delivery, available for nearby riders
    ASSIGNED,           // Rider accepted the delivery assignment
    PICKED_UP,          // Rider collected catch from pier/farm
    IN_TRANSIT,         // On route to destination
    DELIVERED,          // Reached buyer, pending confirmation code
    COMPLETED,          // Delivery confirmed with buyer PIN
    CANCELLED           // Delivery job cancelled
}
