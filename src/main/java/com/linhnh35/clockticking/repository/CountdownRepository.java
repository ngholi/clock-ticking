package com.linhnh35.clockticking.repository;

import com.linhnh35.clockticking.model.Countdown;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CountdownRepository extends JpaRepository<Countdown, Long> {
}
