package com.crickethub;

import com.crickethub.dto.MatchAvailabilityDto;
import com.crickethub.dto.PlayingXiDto;
import com.crickethub.dto.TeamJoinRequestDto;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Role;
import com.crickethub.entity.Team;
import com.crickethub.entity.User;
import com.crickethub.exception.DuplicateResourceException;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.UserRepository;
import com.crickethub.service.AdminService;
import com.crickethub.service.FileStorageService;
import com.crickethub.service.MatchAvailabilityService;
import com.crickethub.service.PlayingXiService;
import com.crickethub.service.TeamJoinRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ModulesAndJoinRequestsTests {

    @Autowired private UserRepository userRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;
    @Autowired private TeamJoinRequestService joinRequestService;
    @Autowired private MatchAvailabilityService availabilityService;
    @Autowired private PlayingXiService playingXiService;
    @Autowired private AdminService adminService;
    @Autowired private FileStorageService fileStorageService;

    private User captain;
    private User applicant;
    private Team team1;
    private Team team2;
    private Match match;
    private List<Player> team1Roster;

    @BeforeEach
    void setUp() {
        captain = saveUser("Captain", "cap3", "cap3@crickethub.test", Role.CAPTAIN);
        applicant = saveUser("Applicant", "app3", "app3@crickethub.test", Role.PLAYER);

        team1 = new Team();
        team1.setName("Madurai Royals");
        team1.setShortName("MDR");
        team1.setLocation("Madurai");
        team1.setFormat("T20");
        team1.setCaptain(captain);
        team1 = teamRepository.save(team1);

        team2 = new Team();
        team2.setName("Coimbatore Kings");
        team2.setShortName("CBK");
        team2.setLocation("Coimbatore");
        team2.setFormat("T20");
        team2 = teamRepository.save(team2);

        team1Roster = new ArrayList<>();
        for (int i = 1; i <= 11; i++) {
            Player p = new Player();
            p.setFullName("Player " + i);
            p.setNationality("India");
            p.setPlayingRole(i == 1 ? "Wicketkeeper" : "All-rounder");
            p.setCurrentTeam(team1);
            team1Roster.add(playerRepository.save(p));
        }

        match = new Match();
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(LocalDate.now().plusDays(1));
        match.setMatchTime("18:30");
        match.setVenue("Chennai Turf");
        match.setStatus("UPCOMING");
        match = matchRepository.save(match);
    }

    private User saveUser(String name, String username, String email, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash("hashed");
        u.setAccountRole(role);
        return userRepository.save(u);
    }

    @Test
    void testJoinRequestFlowAndDuplicatePrevention() {
        var authApp = new UsernamePasswordAuthenticationToken(
            applicant.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))
        );
        var authCap = new UsernamePasswordAuthenticationToken(
            captain.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_CAPTAIN"))
        );

        var created = joinRequestService.submitJoinRequest(
            team1.getId(), new TeamJoinRequestDto.CreateJoinRequest("Batter", "Ready to play"), authApp
        );
        assertEquals("PENDING", created.status());

        assertThrows(DuplicateResourceException.class, () -> joinRequestService.submitJoinRequest(
            team1.getId(), new TeamJoinRequestDto.CreateJoinRequest("Batter", "Again"), authApp
        ));

        assertThrows(AccessDeniedException.class, () -> joinRequestService.approveJoinRequest(created.id(), authApp));

        var approved = joinRequestService.approveJoinRequest(created.id(), authCap);
        assertEquals("APPROVED", approved.status());
    }

    @Test
    void testAvailabilityAndPlayingXiValidation() {
        var authCap = new UsernamePasswordAuthenticationToken(
            captain.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_CAPTAIN"))
        );
        var authOut = new UsernamePasswordAuthenticationToken(
            applicant.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_PLAYER"))
        );

        // Non-rostered player cannot set availability
        assertThrows(AccessDeniedException.class, () -> availabilityService.updateAvailability(
            match.getId(), new MatchAvailabilityDto.UpdateAvailabilityRequest("YES", "In"), authOut
        ));

        var avail = availabilityService.updateAvailability(
            match.getId(), new MatchAvailabilityDto.UpdateAvailabilityRequest("YES", "Available"), authCap
        );
        assertEquals("YES", avail.status());

        // Playing XI must be exactly 11
        List<PlayingXiDto.PlayingXiPlayerInput> tooFew = team1Roster.subList(0, 5).stream()
            .map(p -> new PlayingXiDto.PlayingXiPlayerInput(p.getId(), 1, false, false))
            .toList();
        assertThrows(IllegalArgumentException.class, () -> playingXiService.setPlayingXi(
            match.getId(), new PlayingXiDto.SetPlayingXiRequest(team1.getId(), tooFew), authCap
        ));

        List<PlayingXiDto.PlayingXiPlayerInput> validXi = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            validXi.add(new PlayingXiDto.PlayingXiPlayerInput(team1Roster.get(i).getId(), i + 1, i == 0, i == 0));
        }
        var savedXi = playingXiService.setPlayingXi(
            match.getId(), new PlayingXiDto.SetPlayingXiRequest(team1.getId(), validXi), authCap
        );
        assertEquals(11, savedXi.players().size());
    }

    @Test
    void testAdminOverviewAndImageUploadValidation() {
        assertTrue(adminService.getOverview().totalUsers() >= 2);

        byte[] pngBytes = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile validPng = new MockMultipartFile("file", "logo.png", "image/png", pngBytes);
        String url = fileStorageService.storeImage(validPng, "teams");
        assertTrue(url.startsWith("/uploads/teams/"));

        MockMultipartFile exe = new MockMultipartFile("file", "bad.exe", "application/octet-stream", "MZ".getBytes());
        assertThrows(IllegalArgumentException.class, () -> fileStorageService.storeImage(exe, "teams"));
    }
}
