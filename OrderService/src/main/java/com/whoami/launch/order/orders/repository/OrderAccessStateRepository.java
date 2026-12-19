package com.whoami.launch.order.orders.repository;

import com.whoami.launch.order.orders.entity.OrderAccessState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderAccessStateRepository extends JpaRepository<OrderAccessState, Long> {

    Optional<OrderAccessState> findByBusinessId(String businessId);
}
