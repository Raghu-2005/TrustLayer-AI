package com.atvp.verification.infrastructure.persistence;

import com.atvp.verification.application.port.ClaimRepository;
import com.atvp.verification.domain.Claim;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
class ClaimRepositoryAdapter implements ClaimRepository {

    private final ClaimJpaRepository jpaRepository;

    ClaimRepositoryAdapter(ClaimJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Claim> saveAll(List<Claim> claims) {
        List<ClaimJpaEntity> entities = claims.stream().map(this::toEntity).toList();
        return jpaRepository.saveAll(entities).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Claim> findByRequestId(UUID requestId) {
        return jpaRepository.findByRequestIdOrderByPosition(requestId).stream().map(this::toDomain).toList();
    }

    private ClaimJpaEntity toEntity(Claim claim) {
        ClaimJpaEntity entity = new ClaimJpaEntity();
        entity.setId(claim.id());
        entity.setRequestId(claim.requestId());
        entity.setText(claim.text());
        entity.setCategory(claim.category());
        entity.setCertaintyWeight(claim.certaintyWeight());
        entity.setPosition(claim.position());
        return entity;
    }

    private Claim toDomain(ClaimJpaEntity e) {
        return new Claim(e.getId(), e.getRequestId(), e.getText(), e.getCategory(), e.getCertaintyWeight(), e.getPosition());
    }
}
