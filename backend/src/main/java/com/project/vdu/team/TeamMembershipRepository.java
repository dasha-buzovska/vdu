package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeamMembershipRepository extends JpaRepository<TeamMembership, Long> {

	boolean existsByTeam_IdAndUser_IdAndRole(Long teamId, Long userId, TeamMembershipRole role);

	Optional<TeamMembership> findFirstByTeam_IdAndRoleOrderByIdAsc(Long teamId, TeamMembershipRole role);
}
