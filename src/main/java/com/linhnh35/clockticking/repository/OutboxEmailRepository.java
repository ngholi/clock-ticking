package com.linhnh35.clockticking.repository;

import com.linhnh35.clockticking.model.OutboxEmail;
import com.linhnh35.clockticking.model.OutboxEmail.Status;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxEmailRepository extends JpaRepository<OutboxEmail, Long> {

    @Query("SELECT o FROM OutboxEmail o WHERE o.status = :status ORDER BY o.createdAt ASC")
    List<OutboxEmail> findByStatusOrderByCreatedAtAsc(Status status, Pageable pageable);
}
