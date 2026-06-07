package com.linhnh35.clockticking.repository;

import com.linhnh35.clockticking.model.Countdown;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CountdownRepository extends JpaRepository<Countdown, Long> {
    Optional<Countdown> findByPublicSlug(String publicSlug);
    boolean existsByPublicSlug(String publicSlug);
    List<Countdown> findByOwnerIdOrderByTargetDatetimeAsc(Long ownerId);
}
