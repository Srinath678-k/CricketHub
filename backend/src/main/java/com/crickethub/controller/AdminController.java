package com.crickethub.controller;

import com.crickethub.dto.AdminOverviewDto;
import com.crickethub.dto.AdminUserUpdateDtos;
import com.crickethub.dto.ApiResponse;
import com.crickethub.dto.CommunityPostDto;
import com.crickethub.dto.PagedResponse;
import com.crickethub.dto.UserSummaryDto;
import com.crickethub.entity.AdminAuditLog;
import com.crickethub.entity.User;
import com.crickethub.repository.AdminAuditLogRepository;
import com.crickethub.service.AccessControlService;
import com.crickethub.service.AdminService;
import com.crickethub.service.CommunityService;
import com.crickethub.service.MatchService;
import com.crickethub.service.TeamService;
import com.crickethub.service.TournamentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final TeamService teamService;
    private final MatchService matchService;
    private final TournamentService tournamentService;
    private final CommunityService communityService;
    private final AdminAuditLogRepository auditLogRepository;
    private final AccessControlService accessControl;

    public AdminController(
        AdminService adminService,
        TeamService teamService,
        MatchService matchService,
        TournamentService tournamentService,
        CommunityService communityService,
        AdminAuditLogRepository auditLogRepository,
        AccessControlService accessControl
    ) {
        this.adminService = adminService;
        this.teamService = teamService;
        this.matchService = matchService;
        this.tournamentService = tournamentService;
        this.communityService = communityService;
        this.auditLogRepository = auditLogRepository;
        this.accessControl = accessControl;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<AdminOverviewDto>> getOverview() {
        return ResponseEntity.ok(ApiResponse.ok("Admin overview retrieved", adminService.getOverview()));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<UserSummaryDto>>> getUsers(
        @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved", adminService.getUsers(search)));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserSummaryDto>> updateUserStatus(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody AdminUserUpdateDtos.UpdateUserStatusRequest body
    ) {
        boolean active = body.active();
        UserSummaryDto updated = adminService.updateUserStatus(id, active);
        recordAudit(authentication, active ? "ACTIVATE_USER" : "DEACTIVATE_USER", "USER", id,
            updated.email() != null ? updated.email() : updated.username());
        return ResponseEntity.ok(ApiResponse.ok("User status updated", updated));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse<UserSummaryDto>> updateUserRole(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody AdminUserUpdateDtos.UpdateUserRoleRequest body
    ) {
        String role = body.role();
        UserSummaryDto updated = adminService.updateUserRole(id, role);
        recordAudit(authentication, "UPDATE_USER_ROLE", "USER", id, "Role set to " + updated.accountRole());
        return ResponseEntity.ok(ApiResponse.ok("User role updated", updated));
    }

    @DeleteMapping("/teams/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTeam(Authentication authentication, @PathVariable Long id) {
        teamService.deleteTeam(id);
        recordAudit(authentication, "DELETE_TEAM", "TEAM", id, "Team removed by admin");
        return ResponseEntity.ok(ApiResponse.ok("Team removed by admin", null));
    }

    @DeleteMapping("/matches/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMatch(Authentication authentication, @PathVariable Long id) {
        matchService.deleteMatch(id);
        recordAudit(authentication, "DELETE_MATCH", "MATCH", id, "Match removed by admin");
        return ResponseEntity.ok(ApiResponse.ok("Match removed by admin", null));
    }

    @DeleteMapping("/tournaments/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTournament(Authentication authentication, @PathVariable Long id) {
        tournamentService.deleteTournament(id);
        recordAudit(authentication, "DELETE_TOURNAMENT", "TOURNAMENT", id, "Tournament removed by admin");
        return ResponseEntity.ok(ApiResponse.ok("Tournament removed by admin", null));
    }

    @GetMapping("/posts")
    public ResponseEntity<ApiResponse<PagedResponse<CommunityPostDto>>> getPostsForModeration(
        Authentication authentication,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "30") int size
    ) {
        return ResponseEntity.ok(
            ApiResponse.ok("Posts retrieved for moderation", communityService.getPosts(null, null, page, size, authentication))
        );
    }

    @DeleteMapping("/posts/{id}")
    public ResponseEntity<ApiResponse<Void>> moderateDeletePost(Authentication authentication, @PathVariable Long id) {
        communityService.deletePost(id, authentication);
        recordAudit(authentication, "MODERATE_DELETE_POST", "POST", id, "Post removed by moderator");
        return ResponseEntity.ok(ApiResponse.ok("Post removed by admin", null));
    }

    @DeleteMapping("/comments/{id}")
    public ResponseEntity<ApiResponse<Void>> moderateDeleteComment(Authentication authentication, @PathVariable Long id) {
        communityService.deleteCommentByAdmin(id);
        recordAudit(authentication, "MODERATE_DELETE_COMMENT", "COMMENT", id, "Comment removed by moderator");
        return ResponseEntity.ok(ApiResponse.ok("Comment removed by admin", null));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<List<AuditLogDto>>> getAuditLogs() {
        List<AuditLogDto> logs = auditLogRepository.findTop50ByOrderByCreatedAtDesc().stream()
            .map(l -> new AuditLogDto(l.getId(), l.getAdminName(), l.getAction(), l.getTargetType(), l.getTargetId(), l.getDetails(), l.getCreatedAt()))
            .toList();
        return ResponseEntity.ok(ApiResponse.ok("Audit logs retrieved", logs));
    }

    private void recordAudit(Authentication authentication, String action, String targetType, Long targetId, String details) {
        User admin = accessControl.resolveOptionalUser(authentication);
        AdminAuditLog logEntry = new AdminAuditLog();
        logEntry.setAdminUser(admin);
        logEntry.setAdminName(admin != null ? admin.getFullName() : "Administrator");
        logEntry.setAction(action);
        logEntry.setTargetType(targetType);
        logEntry.setTargetId(targetId);
        logEntry.setDetails(details);
        auditLogRepository.save(logEntry);
    }

    public record AuditLogDto(
        Long id,
        String adminName,
        String action,
        String targetType,
        Long targetId,
        String details,
        Instant createdAt
    ) {
    }
}
