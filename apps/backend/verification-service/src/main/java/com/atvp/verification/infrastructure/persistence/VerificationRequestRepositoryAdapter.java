package com.atvp.verification.infrastructure.persistence;

import com.atvp.verification.application.port.VerificationRequestRepository;
import com.atvp.verification.domain.VerificationRequest;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class VerificationRequestRepositoryAdapter implements VerificationRequestRepository {

    private final VerificationRequestJpaRepository jpaRepository;

    VerificationRequestRepositoryAdapter(VerificationRequestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VerificationRequest save(VerificationRequest request) {
        VerificationRequestJpaEntity entity = jpaRepository.findById(request.id())
                .orElseGet(VerificationRequestJpaEntity::new);
        entity.setId(request.id());
        entity.setOwnerId(request.ownerId());
        entity.setOrgId(request.orgId());
        entity.setRawText(request.rawText());
        entity.setSourceModel(request.sourceModel());
        entity.setStatus(request.status());
        entity.setCreatedAt(request.createdAt());
        entity.setCompletedAt(request.completedAt());
        entity.setFailureReason(request.failureReason());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<VerificationRequest> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    private VerificationRequest toDomain(VerificationRequestJpaEntity e) {
        return VerificationRequest.reconstitute(e.getId(), e.getOwnerId(), e.getOrgId(), e.getRawText(),
                e.getSourceModel(), e.getStatus(), e.getCreatedAt(), e.getCompletedAt(), e.getFailureReason());
    }
}
