package tech.coffers.veloxsync.server.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tech.coffers.veloxsync.server.entity.PipelineEntity;

import java.util.Optional;

/**
 * Repository for pipeline configurations.
 */
@Repository
public interface PipelineRepository extends JpaRepository<PipelineEntity, Long> {

    Optional<PipelineEntity> findByName(String name);

    boolean existsByName(String name);
}
