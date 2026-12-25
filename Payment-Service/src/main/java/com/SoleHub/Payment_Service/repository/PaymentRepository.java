package com.SoleHub.Payment_Service.repository;

import com.SoleHub.Payment_Service.model.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByCustomerEmailAndIdempotencyKey(String email, String key);
    List<Payment> findTop50ByCustomerEmailOrderByCreatedAtDesc(String email);
}
