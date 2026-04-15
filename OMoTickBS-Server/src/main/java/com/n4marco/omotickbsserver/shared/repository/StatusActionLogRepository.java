package com.n4marco.omotickbsserver.shared.repository;

import com.n4marco.omotickbsserver.shared.entity.StatusActionLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StatusActionLogRepository extends JpaRepository<StatusActionLog, UUID> {
}
