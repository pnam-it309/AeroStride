package com.example.be.core.common.repository;

import com.example.be.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {

    Optional<IdempotencyRecord> findByIdempotencyKeyAndScope(String idempotencyKey, String scope);

    long deleteByExpiresAtBefore(Long expiresAt);

    long deleteByIdempotencyKeyAndScopeAndExpiresAtBefore(String idempotencyKey, String scope, Long expiresAt);

    long deleteByIdempotencyKeyAndScopeAndResponseStatus(String idempotencyKey, String scope, Integer responseStatus);
}
