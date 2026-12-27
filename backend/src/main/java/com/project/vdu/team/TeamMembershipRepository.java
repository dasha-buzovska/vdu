package com.project.vdu.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeamMembershipRepository extends JpaRepository<TeamMembership, Long> {

	boolean existsByTeam_IdAndUser_Id(Long teamId, Long userId);

	Optional<TeamMembership> findFirstByTeam_IdOrderByIdAsc(Long teamId);

	@EntityGraph(attributePaths = {"team.region"})
	@Query("""
			select membership
			from TeamMembership membership
			join TeamCompetition teamCompetition on teamCompetition.team = membership.team
			where membership.user.id = :userId
				and teamCompetition.competition.id = :competitionId
			order by membership.id
			""")
	List<TeamMembership> findAllByUserIdAndCompetitionId(
			@Param("userId") Long userId,
			@Param("competitionId") Long competitionId);
}
