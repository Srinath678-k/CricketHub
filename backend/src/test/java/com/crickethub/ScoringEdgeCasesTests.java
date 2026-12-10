package com.crickethub;

import com.crickethub.dto.LiveScoreDto;
import com.crickethub.dto.RecordDeliveryRequest;
import com.crickethub.dto.StartInningsRequest;
import com.crickethub.entity.Match;
import com.crickethub.entity.Player;
import com.crickethub.entity.Team;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.service.LiveScoringService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ScoringEdgeCasesTests {

    @Autowired private LiveScoringService scoringService;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private MatchRepository matchRepository;

    private Team teamA;
    private Team teamB;
    private List<Player> rosterA;
    private List<Player> rosterB;

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        teamA = saveTeam("Edge Alpha " + ts, "EDA");
        teamB = saveTeam("Edge Beta " + ts, "EDB");
        rosterA = saveRoster("Alpha", teamA, ts);
        rosterB = saveRoster("Beta", teamB, ts);
    }

    @Test
    void lastBallOfOverStrikeRotationAndFreeHitAfterNoBall() {
        Match match = saveMatch(teamA, teamB, 2);
        LiveScoreDto start = scoringService.startInnings(
            match.getId(),
            new StartInningsRequest(teamA.getId(), teamB.getId(), rosterA.get(0).getId(), rosterA.get(1).getId(), rosterB.get(10).getId())
        );
        Long innId = start.activeInningsId();
        assertFalse(start.freeHit());

        // Ball 1-5: dot balls
        for (int seq = 1; seq <= 5; seq++) {
            scoringService.recordDelivery(innId, new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, seq, null));
        }

        // Ball 6 (last ball of over 1): 1 run -> odd run swaps + over-end swaps -> striker0 stays on strike
        LiveScoreDto overEnd = scoringService.recordDelivery(
            innId,
            new RecordDeliveryRequest(1, "NONE", 0, false, null, null, null, rosterB.get(9).getId(), 6, null)
        );
        assertEquals("1.0", overEnd.oversCompleted());
        assertEquals(rosterA.get(0).getFullName(), overEnd.strikerName());

        // Over 2, No-Ball -> triggers free hit
        LiveScoreDto nb = scoringService.recordDelivery(
            innId,
            new RecordDeliveryRequest(0, "NO_BALL", 1, false, null, null, null, null, 7, null)
        );
        assertTrue(nb.freeHit());

        // Wide on free hit keeps free hit active
        LiveScoreDto wideOnFh = scoringService.recordDelivery(
            innId,
            new RecordDeliveryRequest(0, "WIDE", 1, false, null, null, null, null, 8, null)
        );
        assertTrue(wideOnFh.freeHit());

        // Legal dot ball clears free hit
        LiveScoreDto afterFh = scoringService.recordDelivery(
            innId,
            new RecordDeliveryRequest(0, "NONE", 0, false, null, null, null, null, 9, null)
        );
        assertFalse(afterFh.freeHit());
    }

    @Test
    void allOutEndsInningsAndChaseCompletedCompletesMatch() {
        Match match = saveMatch(teamA, teamB, 5);
        Long inn1Id = scoringService.startInnings(
            match.getId(),
            new StartInningsRequest(teamA.getId(), teamB.getId(), rosterA.get(0).getId(), rosterA.get(1).getId(), rosterB.get(10).getId())
        ).activeInningsId();

        // Score 4 runs first, then take 10 wickets -> all out
        scoringService.recordDelivery(inn1Id, new RecordDeliveryRequest(4, "NONE", 0, false, null, null, null, null, 1, null));
        int seq = 2;
        for (int w = 0; w < 10; w++) {
            Long nextBatterId = (w < 9) ? rosterA.get(w + 2).getId() : null;
            Long nextBowlerId = (seq % 6 == 0) ? rosterB.get(w % 2 == 0 ? 9 : 10).getId() : null;
            LiveScoreDto res = scoringService.recordDelivery(
                inn1Id,
                new RecordDeliveryRequest(0, "NONE", 0, true, "BOWLED", null, nextBatterId, nextBowlerId, seq++, null)
            );
            if (w == 9) {
                assertEquals(10, res.totalWickets());
                assertEquals("COMPLETED", res.inningsStatus());
            }
        }

        // Start 2nd innings (target = 5) and hit a 6 -> chase completed & match completed
        Long inn2Id = scoringService.startInnings(
            match.getId(),
            new StartInningsRequest(teamB.getId(), teamA.getId(), rosterB.get(0).getId(), rosterB.get(1).getId(), rosterA.get(10).getId())
        ).activeInningsId();

        LiveScoreDto chaseWin = scoringService.recordDelivery(
            inn2Id,
            new RecordDeliveryRequest(6, "NONE", 0, false, null, null, null, null, 1, null)
        );
        assertEquals("COMPLETED", chaseWin.inningsStatus());
        LiveScoreDto completed = scoringService.completeMatch(match.getId());
        assertEquals("COMPLETED", completed.matchStatus());
        assertTrue(completed.resultSummary().contains("won by 10 wickets"));
    }

    @Test
    void tiedMatchSetsMatchTiedResultWithoutWinner() {
        Match match = saveMatch(teamA, teamB, 1);
        Long inn1Id = scoringService.startInnings(
            match.getId(),
            new StartInningsRequest(teamA.getId(), teamB.getId(), rosterA.get(0).getId(), rosterA.get(1).getId(), rosterB.get(10).getId())
        ).activeInningsId();

        for (int seq = 1; seq <= 6; seq++) {
            scoringService.recordDelivery(
                inn1Id,
                new RecordDeliveryRequest(seq == 1 ? 4 : 0, "NONE", 0, false, null, null, null, null, seq, null)
            );
        }

        Long inn2Id = scoringService.startInnings(
            match.getId(),
            new StartInningsRequest(teamB.getId(), teamA.getId(), rosterB.get(0).getId(), rosterB.get(1).getId(), rosterA.get(10).getId())
        ).activeInningsId();

        LiveScoreDto finalBall = null;
        for (int seq = 1; seq <= 6; seq++) {
            finalBall = scoringService.recordDelivery(
                inn2Id,
                new RecordDeliveryRequest(seq == 1 ? 4 : 0, "NONE", 0, false, null, null, null, null, seq, null)
            );
        }
        assertEquals("COMPLETED", finalBall.inningsStatus());
        LiveScoreDto completed = scoringService.completeMatch(match.getId());
        assertEquals("COMPLETED", completed.matchStatus());
        assertEquals("Match Tied", completed.resultSummary());
        Match saved = matchRepository.findById(match.getId()).orElseThrow();
        assertNull(saved.getWinningTeamName());
    }

    private Team saveTeam(String name, String code) {
        Team t = new Team();
        t.setName(name);
        t.setShortCode(code);
        t.setLocation("Aurora");
        t.setFormat("T20");
        return teamRepository.save(t);
    }

    private List<Player> saveRoster(String prefix, Team team, long ts) {
        List<Player> list = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Player p = new Player();
            p.setFullName(prefix + " Player " + i + " " + ts);
            p.setPlayingRole(i >= 8 ? "Bowler" : "Batter");
            p.setCurrentTeam(team);
            list.add(playerRepository.save(p));
        }
        return list;
    }

    private Match saveMatch(Team t1, Team t2, int overs) {
        Match m = new Match();
        m.setMatchTitle(t1.getShortCode() + " vs " + t2.getShortCode());
        m.setTeam1(t1);
        m.setTeam2(t2);
        m.setFormat("T20");
        m.setOvers(overs);
        m.setMatchDate(LocalDate.of(2027, 10, 1));
        m.setMatchTime("19:00");
        m.setVenue("Aurora Oval");
        m.setStatus("UPCOMING");
        return matchRepository.save(m);
    }
}
