package africa.samaki.marketplace.service;

import africa.samaki.marketplace.model.*;
import africa.samaki.marketplace.repository.DeliveryJobRepository;
import africa.samaki.marketplace.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DeliveryService {

    private final DeliveryJobRepository deliveryJobRepository;
    private final OrderRepository orderRepository;
    private final WalletService walletService;
    private final CommissionService commissionService;
    private final SecureRandom random = new SecureRandom();

    public DeliveryService(DeliveryJobRepository deliveryJobRepository,
                           OrderRepository orderRepository,
                           WalletService walletService,
                           CommissionService commissionService) {
        this.deliveryJobRepository = deliveryJobRepository;
        this.orderRepository = orderRepository;
        this.walletService = walletService;
        this.commissionService = commissionService;
    }

    /**
     * Creates a new delivery dispatch request for an order that requires a rider.
     */
    @Transactional
    public DeliveryJob createDeliveryJob(Order order) {
        String pin = String.valueOf(1000 + random.nextInt(9000));
        order.setConfirmationPin(pin);
        orderRepository.save(order);

        DeliveryJob job = new DeliveryJob();
        job.setOrder(order);
        job.setPickupLocation(order.getListing().getLandingSite() != null ?
                order.getListing().getLandingSite() : order.getListing().getFishingGround());
        job.setDeliveryAddress(order.getDeliveryAddress() != null ? order.getDeliveryAddress() : "Customer Address");
        job.setRecipientName(order.getBuyer().getFullName());
        job.setRecipientPhone(order.getBuyer().getPhone());
        job.setWeightKg(order.getQuantityKg());
        job.setConfirmationPin(pin);
        job.setStatus(DeliveryStatus.REQUESTED);

        return deliveryJobRepository.save(job);
    }

    public List<DeliveryJob> getAvailableJobs() {
        return deliveryJobRepository.findByStatusOrderByCreatedAtDesc(DeliveryStatus.REQUESTED);
    }

    public List<DeliveryJob> getRiderJobs(User rider) {
        return deliveryJobRepository.findByRiderOrderByCreatedAtDesc(rider);
    }

    public Optional<DeliveryJob> getJobById(Long id) {
        return deliveryJobRepository.findById(id);
    }

    public Optional<DeliveryJob> getJobByOrder(Order order) {
        return deliveryJobRepository.findByOrder(order);
    }

    @Transactional
    public DeliveryJob acceptJob(Long jobId, User rider) {
        DeliveryJob job = deliveryJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Delivery job not found: " + jobId));

        if (job.getStatus() != DeliveryStatus.REQUESTED) {
            throw new IllegalStateException("Delivery job is no longer available.");
        }

        job.setRider(rider);
        job.setStatus(DeliveryStatus.ASSIGNED);
        job.setAssignedAt(LocalDateTime.now());
        job.setTrackingNotes("Accepted by rider " + rider.getFullName() + ". Heading to landing pier for collection.");

        Order order = job.getOrder();
        order.setStatus(OrderStatus.PROCESSING);
        orderRepository.save(order);

        return deliveryJobRepository.save(job);
    }

    @Transactional
    public DeliveryJob markPickedUp(Long jobId, User rider) {
        DeliveryJob job = deliveryJobRepository.findById(jobId).orElseThrow();
        if (!job.getRider().getId().equals(rider.getId())) {
            throw new IllegalArgumentException("Not authorized for this delivery job.");
        }

        job.setStatus(DeliveryStatus.PICKED_UP);
        job.setPickedUpAt(LocalDateTime.now());
        job.setTrackingNotes("Fish collected from pier, iced in cooler box. In transit.");

        Order order = job.getOrder();
        order.setStatus(OrderStatus.DISPATCHED);
        order.setDispatchedAt(LocalDateTime.now());
        orderRepository.save(order);

        return deliveryJobRepository.save(job);
    }

    @Transactional
    public DeliveryJob confirmDelivery(Long jobId, User rider, String pinEntered) {
        DeliveryJob job = deliveryJobRepository.findById(jobId).orElseThrow();
        if (!job.getRider().getId().equals(rider.getId())) {
            throw new IllegalArgumentException("Not authorized for this delivery job.");
        }

        if (pinEntered == null || !pinEntered.trim().equals(job.getConfirmationPin())) {
            throw new IllegalArgumentException("Invalid buyer confirmation PIN code.");
        }

        job.setStatus(DeliveryStatus.COMPLETED);
        job.setDeliveredAt(LocalDateTime.now());
        job.setTrackingNotes("Delivered and confirmed with buyer PIN verification.");
        deliveryJobRepository.save(job);

        // Update Order
        Order order = job.getOrder();
        order.setStatus(OrderStatus.COMPLETED);
        order.setDeliveredAt(LocalDateTime.now());
        order.setCompletedAt(LocalDateTime.now());

        // Apply Commission & decrement intro trades if promo
        commissionService.applyCommissionOnOrder(order);
        orderRepository.save(order);

        // Record Ledger Entries for Seller, Buyer, and Rider
        walletService.recordOrderCompletion(order);
        walletService.recordDeliveryCompletion(job);

        return job;
    }
}
