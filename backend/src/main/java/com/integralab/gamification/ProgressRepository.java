package com.integralab.gamification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.UUID;
import java.util.Optional;
import java.util.List;

public interface ProgressRepository extends JpaRepository<Progress, UUID> {
    Optional<Progress> findByUserIdAndMissionId(UUID userId, UUID missionId);
    List<Progress> findByUserId(UUID userId);

    /** Available missions of the track that the user has not completed yet. */
    @Query("""
            select count(m) from Mission m, LearningModule lm
            where lm.id = m.moduleId and lm.trackId = :trackId
              and m.status = com.integralab.tracks.MissionStatus.AVAILABLE
              and not exists (select p.id from Progress p
                              where p.mission = m and p.user.id = :userId and p.completed = true)
            """)
    long countPendingMissions(UUID userId, UUID trackId);
}
