package com.n4marco.omotickbsserver.shared.repository;

import com.n4marco.omotickbsserver.shared.entity.VerificationMedia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface VerificationMediaRepository extends JpaRepository<VerificationMedia, UUID> {}
