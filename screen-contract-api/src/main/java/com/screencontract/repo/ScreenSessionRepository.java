package com.screencontract.repo;

import com.screencontract.domain.ScreenSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScreenSessionRepository extends JpaRepository<ScreenSession, Long> {

    Optional<ScreenSession> findByChildMember_IdAndStatus(Long childMemberId, com.screencontract.domain.SessionStatus status);

    @Query("SELECT s FROM ScreenSession s WHERE s.childMember.id = :childId AND s.startedAt >= :start AND s.startedAt < :end")
    List<ScreenSession> findByChildAndDay(@Param("childId") Long childId, @Param("start") Instant start, @Param("end") Instant end);

    @Query("SELECT s FROM ScreenSession s JOIN s.childMember m WHERE m.family.id = :familyId AND s.startedAt >= :from AND s.startedAt < :to")
    List<ScreenSession> findByFamilyAndStartedBetween(
            @Param("familyId") long familyId,
            @Param("from") Instant from,
            @Param("to") Instant to);
}
