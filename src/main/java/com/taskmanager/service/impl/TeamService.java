package com.taskmanager.service.impl;

import com.taskmanager.dto.request.TeamRequest;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.entity.Notification;
import com.taskmanager.entity.Team;
import com.taskmanager.entity.User;
import com.taskmanager.exception.BadRequestException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.exception.UnauthorizedException;
import com.taskmanager.repository.TeamRepository;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TeamService {

    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    @Transactional
    public ResponseDtos.TeamDetail createTeam(TeamRequest.Create request) {
        User currentUser = userService.getCurrentUser();
        String inviteCode = generateUniqueInviteCode();

        Team team = Team.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(currentUser)
                .inviteCode(inviteCode)
                .build();
        team.getMembers().add(currentUser);

        return toTeamDetail(teamRepository.save(team));
    }

    public ResponseDtos.TeamDetail getTeam(Long teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));
        return toTeamDetail(team);
    }

    @Transactional
    public ResponseDtos.TeamDetail updateTeam(Long teamId, TeamRequest.Update request) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));

        if (!team.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only team owner can update the team");
        }

        if (request.getName() != null) team.setName(request.getName());
        if (request.getDescription() != null) team.setDescription(request.getDescription());

        return toTeamDetail(teamRepository.save(team));
    }

    @Transactional
    public ResponseDtos.TeamDetail joinTeam(TeamRequest.Join request) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findByInviteCode(request.getInviteCode())
                .orElseThrow(() -> new BadRequestException("Invalid invite code"));

        boolean alreadyMember = team.getMembers().stream()
                .anyMatch(m -> m.getId().equals(currentUser.getId()));
        if (alreadyMember) {
            throw new BadRequestException("You are already a member of this team");
        }

        team.getMembers().add(currentUser);

        // Notify team owner
        if (!team.getOwner().getId().equals(currentUser.getId())) {
            notificationService.createAndSend(
                    team.getOwner(),
                    currentUser.getUsername() + " joined your team: " + team.getName(),
                    Notification.Type.TEAM_INVITED,
                    team.getId(), "TEAM"
            );
        }

        return toTeamDetail(teamRepository.save(team));
    }

    @Transactional
    public void leaveTeam(Long teamId) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));

        if (team.getOwner().getId().equals(currentUser.getId())) {
            throw new BadRequestException("Team owner cannot leave. Transfer ownership or delete the team.");
        }

        team.getMembers().removeIf(m -> m.getId().equals(currentUser.getId()));
        teamRepository.save(team);
    }

    @Transactional
    public void removeMember(Long teamId, Long userId) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));

        if (!team.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only team owner can remove members");
        }

        team.getMembers().removeIf(m -> m.getId().equals(userId));
        teamRepository.save(team);
    }

    public ResponseDtos.PageResponse<ResponseDtos.TeamSummary> getMyTeams(Pageable pageable) {
        User currentUser = userService.getCurrentUser();
        Page<Team> page = teamRepository.findTeamsByMember(currentUser.getId(), pageable);
        return ResponseDtos.PageResponse.<ResponseDtos.TeamSummary>builder()
                .content(page.getContent().stream().map(this::toTeamSummary).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    @Transactional
    public String regenerateInviteCode(Long teamId) {
        User currentUser = userService.getCurrentUser();
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", teamId));
        if (!team.getOwner().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("Only team owner can regenerate invite code");
        }
        team.setInviteCode(generateUniqueInviteCode());
        teamRepository.save(team);
        return team.getInviteCode();
    }

    private String generateUniqueInviteCode() {
        String code;
        do {
            code = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        } while (teamRepository.existsByInviteCode(code));
        return code;
    }

    private ResponseDtos.TeamDetail toTeamDetail(Team team) {
        return ResponseDtos.TeamDetail.builder()
                .id(team.getId())
                .name(team.getName())
                .description(team.getDescription())
                .owner(userService.toUserSummary(team.getOwner()))
                .members(team.getMembers().stream().map(userService::toUserSummary).toList())
                .inviteCode(team.getInviteCode())
                .createdAt(team.getCreatedAt())
                .build();
    }

    private ResponseDtos.TeamSummary toTeamSummary(Team team) {
        return ResponseDtos.TeamSummary.builder()
                .id(team.getId())
                .name(team.getName())
                .description(team.getDescription())
                .owner(userService.toUserSummary(team.getOwner()))
                .memberCount(team.getMembers().size())
                .createdAt(team.getCreatedAt())
                .build();
    }
}
