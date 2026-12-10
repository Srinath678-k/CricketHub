package com.crickethub.config;

import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.MatchPlayingXi;
import com.crickethub.entity.Player;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.entity.TournamentTeamRegistration;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchPlayingXiRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.repository.TournamentTeamRegistrationRepository;
import com.crickethub.service.TournamentStandingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.demo-data.seed", havingValue = "true")
public class ProductionDemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProductionDemoDataSeeder.class);

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRepository tournamentRepository;
    private final TournamentTeamRegistrationRepository registrationRepository;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final PlayerInningsStatsRepository statsRepository;
    private final MatchPlayingXiRepository playingXiRepository;
    private final TournamentStandingsService standingsService;

    public ProductionDemoDataSeeder(
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        TournamentRepository tournamentRepository,
        TournamentTeamRegistrationRepository registrationRepository,
        MatchRepository matchRepository,
        InningsRepository inningsRepository,
        PlayerInningsStatsRepository statsRepository,
        MatchPlayingXiRepository playingXiRepository,
        TournamentStandingsService standingsService
    ) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.tournamentRepository = tournamentRepository;
        this.registrationRepository = registrationRepository;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.statsRepository = statsRepository;
        this.playingXiRepository = playingXiRepository;
        this.standingsService = standingsService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (teamRepository.count() > 0) {
            log.info("ProductionDemoDataSeeder: teams table is non-empty; skipping seed.");
            return;
        }

        log.info("ProductionDemoDataSeeder: seeding fictional demo teams, players, tournament, and matches...");

        String[][] teamSpecs = {
            {"Willowcrest Falcons", "WCF", "Willowcrest", "Aurora Oval", "Aarav Vance"},
            {"Silverbrook Spartans", "SBS", "Silverbrook", "Crescent Park Ground", "Liam Sterling"},
            {"Crestview Mavericks", "CVM", "Crestview", "Harborview Arena", "Noah Mercer"},
            {"Harborline Wolves", "HLW", "Harborline", "Pinewood Cricket Field", "Ethan Cross"},
            {"Pinewood Chargers", "PWC", "Pinewood", "Pinewood Cricket Field", "Mason Hale"},
            {"Stonebridge Royals", "SBR", "Stonebridge", "Aurora Oval", "Lucas Bennett"}
        };

        String[][] firstNames = {
            {"Aarav", "Rohan", "Kabir", "Dev", "Kiran", "Vivaan", "Arjun", "Siddharth", "Nikhil", "Pranav", "Yash", "Tarun"},
            {"Liam", "Owen", "Caleb", "Dylan", "Gavin", "Julian", "Nathan", "Connor", "Trevor", "Blake", "Simon", "Cole"},
            {"Noah", "Lucas", "Mateo", "Leo", "Ezra", "Asher", "Silas", "Miles", "Rowan", "Jasper", "Theo", "Finn"},
            {"Ethan", "Aiden", "Logan", "Wyatt", "Grayson", "Levi", "Isaac", "Eli", "Hunter", "Landon", "Carter", "Ryan"},
            {"Mason", "Henry", "Sebastian", "Jack", "Oliver", "James", "Benjamin", "Samuel", "Daniel", "Matthew", "Joseph", "David"},
            {"Adrian", "Victor", "Marcus", "Toby", "Felix", "Oscar", "Arthur", "Hugo", "Edward", "Louis", "Harvey", "George"}
        };

        String[] lastNames = {
            "Vance", "Sterling", "Mercer", "Cross", "Hale", "Bennett",
            "Rowe", "Hayes", "Keller", "Bramwell", "Sinclair", "Alden"
        };

        String[] roles = {
            "Batter", "Batter", "Wicketkeeper", "Batter", "All-rounder", "All-rounder",
            "All-rounder", "Bowler", "Bowler", "Bowler", "Bowler", "Batter"
        };

        List<Team> teams = new ArrayList<>();
        List<List<Player>> rosters = new ArrayList<>();

        for (int tIdx = 0; tIdx < teamSpecs.length; tIdx++) {
            String[] spec = teamSpecs[tIdx];
            Team team = new Team();
            team.setName(spec[0]);
            team.setShortCode(spec[1]);
            team.setCountry("CricketHub League");
            team.setLocation(spec[2]);
            team.setHomeGround(spec[3]);
            team.setCaptainName(spec[4]);
            team.setCoachName("Coach " + lastNames[tIdx]);
            team.setFormat("T20");
            team.setCategory("Club");
            team.setMaxCapacity(18);
            team.setActive(true);
            team.setDescription("Fictional regional T20 club representing " + spec[2] + ".");
            team = teamRepository.save(team);
            teams.add(team);

            List<Player> squad = new ArrayList<>();
            for (int pIdx = 0; pIdx < 12; pIdx++) {
                Player p = new Player();
                p.setFullName(firstNames[tIdx][pIdx] + " " + lastNames[(pIdx + tIdx) % lastNames.length]);
                p.setPlayingRole(roles[pIdx]);
                p.setBattingStyle(pIdx % 3 == 0 ? "Left-hand bat" : "Right-hand bat");
                p.setBowlingStyle(pIdx >= 4 ? (pIdx % 2 == 0 ? "Right-arm fast" : "Left-arm orthodox") : "Right-arm offbreak");
                p.setNationality("CricketHub");
                p.setAge(21 + ((tIdx + pIdx) % 10));
                p.setJerseyNumber(pIdx + 1);
                p.setCurrentTeam(team);
                p.setActive(true);
                squad.add(playerRepository.save(p));
            }
            team.setCaptainPlayer(squad.get(0));
            team.setViceCaptainPlayer(squad.get(2));
            teamRepository.save(team);
            rosters.add(squad);
        }

        Tournament tournament = new Tournament();
        tournament.setName("Aurora Premier Cup");
        tournament.setShortCode("APC");
        tournament.setSeason("2026");
        tournament.setOrganizerName("Aurora Cricket Association");
        tournament.setLocation("Aurora District");
        tournament.setVenueInfo("Aurora Oval & Crescent Park Ground");
        tournament.setStartDate(LocalDate.now().minusDays(10));
        tournament.setEndDate(LocalDate.now().plusDays(20));
        tournament.setRegistrationDeadline(LocalDate.now().minusDays(12));
        tournament.setFormat("T20");
        tournament.setTournamentType("LEAGUE_KNOCKOUT");
        tournament.setMaxTeams(6);
        tournament.setStatus("ONGOING");
        tournament.setDescription("Premier fictional 6-club T20 championship with round-robin league and knockouts.");
        tournament.getTeams().addAll(teams);
        tournament = tournamentRepository.save(tournament);

        for (Team t : teams) {
            TournamentTeamRegistration reg = new TournamentTeamRegistration();
            reg.setTournament(tournament);
            reg.setTeam(t);
            reg.setStatus("APPROVED");
            registrationRepository.save(reg);
        }

        // 3 Completed Matches with Full Scorecards
        seedCompletedMatch(tournament, teams.get(0), teams.get(1), rosters.get(0), rosters.get(1),
            "WCF vs SBS", LocalDate.now().minusDays(6), "Aurora Oval",
            174, 5, 120, 162, 8, 120, teams.get(0).getName(), "Willowcrest Falcons won by 12 runs");

        seedCompletedMatch(tournament, teams.get(2), teams.get(3), rosters.get(2), rosters.get(3),
            "CVM vs HLW", LocalDate.now().minusDays(4), "Crescent Park Ground",
            158, 7, 120, 161, 4, 114, teams.get(3).getName(), "Harborline Wolves won by 6 wickets");

        seedCompletedMatch(tournament, teams.get(4), teams.get(5), rosters.get(4), rosters.get(5),
            "PWC vs SBR", LocalDate.now().minusDays(2), "Harborview Arena",
            182, 4, 120, 168, 9, 120, teams.get(4).getName(), "Pinewood Chargers won by 14 runs");

        // 2 Upcoming Fixtures
        seedUpcomingMatch(tournament, teams.get(0), teams.get(2), "WCF vs CVM", LocalDate.now().plusDays(2), "19:30", "Aurora Oval");
        seedUpcomingMatch(tournament, teams.get(1), teams.get(4), "SBS vs PWC", LocalDate.now().plusDays(4), "19:30", "Pinewood Cricket Field");

        standingsService.recordStandingsSnapshotAndBroadcast(tournament.getId());
        log.info("ProductionDemoDataSeeder: seeded 6 teams, 72 players, 1 tournament, 3 completed matches, 2 upcoming fixtures.");
    }

    private void seedCompletedMatch(
        Tournament tournament,
        Team team1,
        Team team2,
        List<Player> roster1,
        List<Player> roster2,
        String title,
        LocalDate matchDate,
        String venue,
        int inn1Runs,
        int inn1Wickets,
        int inn1Balls,
        int inn2Runs,
        int inn2Wickets,
        int inn2Balls,
        String winnerName,
        String resultSummary
    ) {
        Match match = new Match();
        match.setTournament(tournament);
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setMatchTitle(title);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(matchDate);
        match.setMatchTime("19:30");
        match.setVenue(venue);
        match.setStage("LEAGUE");
        match.setStatus("COMPLETED");
        match.setTossWinner(team1.getName());
        match.setTossDecision("BAT");
        match.setWinningTeamName(winnerName);
        match.setResultSummary(resultSummary);
        match = matchRepository.save(match);

        savePlayingXi(match, team1, roster1);
        savePlayingXi(match, team2, roster2);

        Innings inn1 = createInnings(match, 1, team1, team2, inn1Runs, inn1Wickets, inn1Balls, null);
        seedInningsStats(inn1, team1, team2, roster1, roster2, inn1Runs, inn1Wickets, inn1Balls);

        Innings inn2 = createInnings(match, 2, team2, team1, inn2Runs, inn2Wickets, inn2Balls, inn1Runs + 1);
        seedInningsStats(inn2, team2, team1, roster2, roster1, inn2Runs, inn2Wickets, inn2Balls);
    }

    private void savePlayingXi(Match match, Team team, List<Player> roster) {
        for (int i = 0; i < 11 && i < roster.size(); i++) {
            MatchPlayingXi xi = new MatchPlayingXi();
            xi.setMatch(match);
            xi.setTeam(team);
            xi.setPlayer(roster.get(i));
            xi.setBattingOrder(i + 1);
            xi.setCaptain(i == 0);
            xi.setWicketkeeper(i == 2);
            xi.setSubstitute(false);
            playingXiRepository.save(xi);
        }
    }

    private Innings createInnings(
        Match match, int number, Team bat, Team bowl, int runs, int wickets, int balls, Integer target
    ) {
        Innings inn = new Innings();
        inn.setMatch(match);
        inn.setInningsNumber(number);
        inn.setBattingTeam(bat);
        inn.setBowlingTeam(bowl);
        inn.setTotalRuns(runs);
        inn.setTotalWickets(wickets);
        inn.setTotalLegalBalls(balls);
        inn.setOversLimit(20);
        inn.setTargetRuns(target);
        inn.setWides(4);
        inn.setNoBalls(1);
        inn.setByes(1);
        inn.setLegByes(2);
        inn.setTotalExtras(8);
        inn.setStatus("COMPLETED");
        return inningsRepository.save(inn);
    }

    private void seedInningsStats(
        Innings inn,
        Team batTeam,
        Team bowlTeam,
        List<Player> batRoster,
        List<Player> bowlRoster,
        int totalRuns,
        int totalWickets,
        int totalBalls
    ) {
        int batRunsRemaining = Math.max(0, totalRuns - 8);
        int ballsRemaining = Math.max(0, totalBalls - 1);
        int[] shares = {38, 26, 20, 10, 6};
        for (int i = 0; i < 5; i++) {
            int r = (i == 4) ? batRunsRemaining : Math.min(batRunsRemaining, (totalRuns - 8) * shares[i] / 100);
            batRunsRemaining -= r;
            int b = (i == 4) ? ballsRemaining : Math.min(ballsRemaining, Math.max(6, totalBalls * shares[i] / 100));
            ballsRemaining -= b;

            PlayerInningsStats st = new PlayerInningsStats();
            st.setInnings(inn);
            st.setPlayer(batRoster.get(i));
            st.setBattingOrder(i + 1);
            st.setRuns(r);
            st.setBallsFaced(b);
            st.setFours(r / 12);
            st.setSixes(r / 24);
            boolean out = i < totalWickets;
            st.setOut(out);
            st.setDismissalText(out ? (i % 2 == 0 ? "c fielder b " + bowlRoster.get(7).getFullName() : "b " + bowlRoster.get(8).getFullName()) : "not out");
            statsRepository.save(st);
        }

        int bowlRunsRemaining = totalRuns - 3;
        int bowlWicketsRemaining = totalWickets;
        int bowlBallsRemaining = totalBalls;
        for (int i = 0; i < 4; i++) {
            int bowlerIdx = 7 + i;
            int b = (i == 3) ? bowlBallsRemaining : Math.min(24, bowlBallsRemaining);
            bowlBallsRemaining -= b;
            int rc = (i == 3) ? bowlRunsRemaining : Math.min(bowlRunsRemaining, totalRuns / 4);
            bowlRunsRemaining -= rc;
            int w = (i == 3) ? bowlWicketsRemaining : Math.min(bowlWicketsRemaining, totalWickets > i ? 1 : 0);
            bowlWicketsRemaining -= w;

            PlayerInningsStats st = new PlayerInningsStats();
            st.setInnings(inn);
            st.setPlayer(bowlRoster.get(bowlerIdx));
            st.setBallsBowled(b);
            st.setRunsConceded(Math.max(0, rc));
            st.setWicketsTaken(Math.max(0, w));
            statsRepository.save(st);
        }
    }

    private void seedUpcomingMatch(
        Tournament tournament, Team team1, Team team2, String title, LocalDate date, String time, String venue
    ) {
        Match match = new Match();
        match.setTournament(tournament);
        match.setTeam1(team1);
        match.setTeam2(team2);
        match.setMatchTitle(title);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(date);
        match.setMatchTime(time);
        match.setVenue(venue);
        match.setStage("LEAGUE");
        match.setStatus("UPCOMING");
        matchRepository.save(match);
    }
}
