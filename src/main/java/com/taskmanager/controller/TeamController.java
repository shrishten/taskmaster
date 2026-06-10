package com.taskmanager.controller;

import com.taskmanager.dto.request.TeamRequest;
import com.taskmanager.dto.response.ApiResponse;
import com.taskmanager.dto.response.ResponseDtos;
import com.taskmanager.service.impl.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@Tag(name = "Teams", description = "Team management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    @Operation(summary = "Create a new team")
    public ResponseEntity<ApiResponse<ResponseDtos.TeamDetail>> createTeam(
            @Valid @RequestBody TeamRequest.Create request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Team created", teamService.createTeam(request)));
    }

    @GetMapping("/{teamId}")
    @Operation(summary = "Get team details")
    public ResponseEntity<ApiResponse<ResponseDtos.TeamDetail>> getTeam(@PathVariable Long teamId) {
        return ResponseEntity.ok(ApiResponse.success(teamService.getTeam(teamId)));
    }

    @PutMapping("/{teamId}")
    @Operation(summary = "Update team details")
    public ResponseEntity<ApiResponse<ResponseDtos.TeamDetail>> updateTeam(
            @PathVariable Long teamId,
            @Valid @RequestBody TeamRequest.Update request) {
        return ResponseEntity.ok(ApiResponse.success(teamService.updateTeam(teamId, request)));
    }

    @PostMapping("/join")
    @Operation(summary = "Join a team with invite code")
    public ResponseEntity<ApiResponse<ResponseDtos.TeamDetail>> joinTeam(
            @Valid @RequestBody TeamRequest.Join request) {
        return ResponseEntity.ok(ApiResponse.success("Joined team successfully", teamService.joinTeam(request)));
    }

    @DeleteMapping("/{teamId}/leave")
    @Operation(summary = "Leave a team")
    public ResponseEntity<ApiResponse<Void>> leaveTeam(@PathVariable Long teamId) {
        teamService.leaveTeam(teamId);
        return ResponseEntity.ok(ApiResponse.success("Left team", null));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    @Operation(summary = "Remove a member from team (owner only)")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable Long teamId, @PathVariable Long userId) {
        teamService.removeMember(teamId, userId);
        return ResponseEntity.ok(ApiResponse.success("Member removed", null));
    }

    @GetMapping("/my")
    @Operation(summary = "Get teams I'm a member of")
    public ResponseEntity<ApiResponse<ResponseDtos.PageResponse<ResponseDtos.TeamSummary>>> getMyTeams(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(teamService.getMyTeams(PageRequest.of(page, size))));
    }

    @PostMapping("/{teamId}/invite-code/regenerate")
    @Operation(summary = "Regenerate team invite code (owner only)")
    public ResponseEntity<ApiResponse<String>> regenerateInviteCode(@PathVariable Long teamId) {
        return ResponseEntity.ok(ApiResponse.success(teamService.regenerateInviteCode(teamId)));
    }
}
