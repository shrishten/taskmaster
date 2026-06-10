package com.taskmanager.repository;

import com.taskmanager.entity.Team;
import com.taskmanager.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {
    Optional<Team> findByInviteCode(String inviteCode);
    Page<Team> findByOwner(User owner, Pageable pageable);

    @Query("SELECT t FROM Team t JOIN t.members m WHERE m.id = :userId")
    Page<Team> findTeamsByMember(@Param("userId") Long userId, Pageable pageable);

    boolean existsByInviteCode(String inviteCode);
}
