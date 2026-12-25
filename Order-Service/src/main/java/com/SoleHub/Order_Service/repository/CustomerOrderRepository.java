package com.SoleHub.Order_Service.repository;

import com.SoleHub.Order_Service.model.CustomerOrder;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {
    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findByCustomerEmailAndIdempotencyKey(String email, String idempotencyKey);

    @EntityGraph(attributePaths = "items")
    Optional<CustomerOrder> findWithItemsById(UUID id);

    Page<CustomerOrder> findByCustomerEmailOrderByCreatedAtDesc(String email, Pageable pageable);

    Page<CustomerOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = "items")
    @Query("select distinct orders from CustomerOrder orders where orders.id in :ids")
    List<CustomerOrder> findWithItemsByIdIn(@Param("ids") List<UUID> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CustomerOrder> findLockedById(UUID id);
}
