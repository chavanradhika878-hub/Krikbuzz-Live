package com.krikbuzz.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {
}
