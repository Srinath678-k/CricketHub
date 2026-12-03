package com.crickethub.config;

import com.crickethub.entity.Innings;
import com.crickethub.entity.Match;
import com.crickethub.entity.MatchPlayingXi;
import com.crickethub.entity.Player;
import com.crickethub.entity.PlayerInningsStats;
import com.crickethub.entity.Team;
import com.crickethub.entity.Tournament;
import com.crickethub.repository.InningsRepository;
import com.crickethub.repository.MatchPlayingXiRepository;
import com.crickethub.repository.MatchRepository;
import com.crickethub.repository.PlayerInningsStatsRepository;
import com.crickethub.repository.PlayerRepository;
import com.crickethub.repository.TeamRepository;
import com.crickethub.repository.TournamentRepository;
import com.crickethub.service.TournamentStandingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile({"dev", "h2", "default"})
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final PlayerInningsStatsRepository statsRepository;
    private final MatchPlayingXiRepository playingXiRepository;
    private final TournamentStandingsService standingsService;

    public DemoDataSeeder(
        TeamRepository teamRepository,
        PlayerRepository playerRepository,
        TournamentRepository tournamentRepository,
        MatchRepository matchRepository,
        InningsRepository inningsRepository,
        PlayerInningsStatsRepository statsRepository,
        MatchPlayingXiRepository playingXiRepository,
        TournamentStandingsService standingsService
    ) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.tournamentRepository = tournamentRepository;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.statsRepository = statsRepository;
        this.playingXiRepository = playingXiRepository;
        this.standingsService = standingsService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!teamRepository.existsByNameIgnoreCase("Mumbai Strikers XI")) {
            seedCoreDemoData();
        } else {
            log.info("DemoDataSeeder: demo cricket data already exists; skipping duplicate seed.");
        }
        seedDemoLiveMatchIfMissing();
    }

    private void seedCoreDemoData() {

        log.info("DemoDataSeeder: seeding realistic DEMO DATA (8 teams, 40 players, 3 tournaments, matches, scorecards, standings)...");

        // 1. Seed 8 Teams + 40 Players (5 per team)
        List<Team> teams = new ArrayList<>();
        List<List<Player>> rosters = new ArrayList<>();

        Object[][] teamDefs = {
            {"Mumbai Strikers XI", "MSX", "Mumbai", "India", "Vikram Rathour", "Aarav Sharma", "Wankhede Practice Ground", "T20", "Club"},
            {"Bengaluru Royals Club", "BRC", "Bengaluru", "India", "Anil Deshmukh", "Rohan Kulkarni", "Chinnaswamy Turf", "T20", "Club"},
            {"Chennai Mariners CC", "CMC", "Chennai", "India", "Srinivas Rao", "Karthik Subramanian", "Marina Cricket Oval", "T20", "Club"},
            {"Delhi Capitals Club", "DCC", "New Delhi", "India", "Rajesh Khanna", "Siddharth Malhotra", "Kotla Club Ground", "ODI", "Premier"},
            {"Hyderabad Falcons CC", "HFC", "Hyderabad", "India", "Azharuddin Khan", "Nikhil Reddy", "Uppal Academy Ground", "T20", "Club"},
            {"Kolkata Knights Club", "KKC", "Kolkata", "India", "Sourav Chatterjee", "Anirban Sen", "Eden Club Ground", "ODI", "Premier"},
            {"Pune Challengers XI", "PCX", "Pune", "India", "Milind Joshi", "Pranav Patil", "Gahunje Turf Arena", "T10", "Community"},
            {"Jaipur Royals CC", "JRC", "Jaipur", "India", "Mahendra Singh", "Devendra Chauhan", "SMS Practice Oval", "T20", "Club"}
        };

        String[][][] playerDefs = {
            {
                {"Aarav Sharma", "Batsman", "Right-hand bat", "Right-arm offbreak", "18"},
                {"Ishaan Verma", "Wicket-keeper", "Left-hand bat", "None", "7"},
                {"Kunal Naik", "All-rounder", "Right-hand bat", "Right-arm medium", "24"},
                {"Pratik Sawant", "Bowler", "Right-hand bat", "Right-arm fast", "99"},
                {"Sameer Joshi", "Bowler", "Left-hand bat", "Slow left-arm orthodox", "14"}
            },
            {
                {"Rohan Kulkarni", "Batsman", "Right-hand bat", "Right-arm legbreak", "45"},
                {"Varun Hegde", "Wicket-keeper", "Right-hand bat", "None", "1"},
                {"Nitin Gowda", "All-rounder", "Left-hand bat", "Right-arm medium-fast", "33"},
                {"Abhishek Nair", "Bowler", "Right-hand bat", "Right-arm fast", "11"},
                {"Deepak Shetty", "Bowler", "Right-hand bat", "Right-arm offbreak", "27"}
            },
            {
                {"Karthik Subramanian", "Batsman", "Left-hand bat", "Right-arm offbreak", "9"},
                {"Arvind Krishnan", "Wicket-keeper", "Right-hand bat", "None", "12"},
                {"Vijay Sundar", "All-rounder", "Left-hand bat", "Right-arm offbreak", "5"},
                {"Harish Balaji", "Bowler", "Right-hand bat", "Right-arm fast-medium", "21"},
                {"Naveen Natarajan", "Bowler", "Left-hand bat", "Left-arm fast-medium", "44"}
            },
            {
                {"Siddharth Malhotra", "Batsman", "Right-hand bat", "Right-arm medium", "10"},
                {"Rishabh Tyagi", "Wicket-keeper", "Left-hand bat", "None", "17"},
                {"Akash Chopra", "All-rounder", "Right-hand bat", "Right-arm legbreak", "22"},
                {"Mohit Sharma", "Bowler", "Right-hand bat", "Right-arm fast", "6"},
                {"Yashwant Negi", "Bowler", "Left-hand bat", "Slow left-arm orthodox", "31"}
            },
            {
                {"Nikhil Reddy", "Batsman", "Right-hand bat", "Right-arm offbreak", "8"},
                {"Tarun Varma", "Wicket-keeper", "Right-hand bat", "None", "19"},
                {"Sandeep Goud", "All-rounder", "Left-hand bat", "Left-arm medium", "29"},
                {"Farhan Siddiqui", "Bowler", "Right-hand bat", "Right-arm fast", "77"},
                {"Kiran Kumar", "Bowler", "Right-hand bat", "Right-arm legbreak", "55"}
            },
            {
                {"Anirban Sen", "Batsman", "Left-hand bat", "Slow left-arm orthodox", "3"},
                {"Subham Saha", "Wicket-keeper", "Right-hand bat", "None", "15"},
                {"Ritwik Mukherjee", "All-rounder", "Right-hand bat", "Right-arm medium", "25"},
                {"Arjun Ghosh", "Bowler", "Right-hand bat", "Right-arm fast", "88"},
                {"Debashis Roy", "Bowler", "Left-hand bat", "Left-arm chinaman", "41"}
            },
            {
                {"Pranav Patil", "Batsman", "Right-hand bat", "Right-arm medium", "4"},
                {"Omkar Deshpande", "Wicket-keeper", "Right-hand bat", "None", "16"},
                {"Sagar Bhosale", "All-rounder", "Left-hand bat", "Slow left-arm orthodox", "28"},
                {"Tejas Gokhale", "Bowler", "Right-hand bat", "Right-arm fast-medium", "63"},
                {"Ruturaj Pawar", "Bowler", "Right-hand bat", "Right-arm legbreak", "72"}
            },
            {
                {"Devendra Chauhan", "Batsman", "Left-hand bat", "Right-arm offbreak", "2"},
                {"Manish Rathore", "Wicket-keeper", "Right-hand bat", "None", "20"},
                {"Yuvraj Shekhawat", "All-rounder", "Right-hand bat", "Right-arm medium-fast", "13"},
                {"Lokesh Bishnoi", "Bowler", "Right-hand bat", "Right-arm legbreak", "36"},
                {"Harshvardhan Jadeja", "Bowler", "Left-hand bat", "Left-arm fast", "90"}
            }
        };

        for (int i = 0; i < teamDefs.length; i++) {
            Object[] td = teamDefs[i];
            Team team = new Team();
            team.setName((String) td[0]);
            team.setShortCode((String) td[1]);
            team.setLocation((String) td[2]);
            team.setCountry((String) td[3]);
            team.setCoachName((String) td[4]);
            team.setCaptainName((String) td[5]);
            team.setHomeGround((String) td[6]);
            team.setFormat((String) td[7]);
            team.setCategory((String) td[8]);
            team.setMaxCapacity(18);
            team.setDescription("[DEMO DATA] Regional cricket club competing in CricketHub " + td[7] + " tournaments.");
            team = teamRepository.save(team);

            List<Player> squad = new ArrayList<>();
            for (String[] pd : playerDefs[i]) {
                Player p = new Player();
                p.setFullName(pd[0]);
                p.setPlayingRole(pd[1]);
                p.setBattingStyle(pd[2]);
                p.setBowlingStyle(pd[3]);
                p.setJerseyNumber(Integer.parseInt(pd[4]));
                p.setNationality("India");
                p.setAge(23 + (i % 5));
                p.setExperience("4+ years club cricket");
                p.setPreferredFormat((String) td[7]);
                p.setAvailability("Available");
                p.setBio("[DEMO DATA] Registered " + pd[1] + " for " + team.getName() + ".");
                p.setCurrentTeam(team);
                p.setActive(true);
                p = playerRepository.save(p);
                team.getPlayers().add(p);
                squad.add(p);
            }
            team = teamRepository.save(team);
            teams.add(team);
            rosters.add(squad);
        }

        // 2. Seed 3 Tournaments
        LocalDate today = LocalDate.now();
        Tournament t20Cup = new Tournament();
        t20Cup.setName("CricketHub Premier T20 Cup (Demo)");
        t20Cup.setShortCode("CHPT20");
        t20Cup.setSeason("2026");
        t20Cup.setOrganizerName("CricketHub Community League");
        t20Cup.setLocation("Mumbai & Bengaluru");
        t20Cup.setStartDate(today.minusDays(14));
        t20Cup.setEndDate(today.plusDays(21));
        t20Cup.setRegistrationDeadline(today.minusDays(18));
        t20Cup.setFormat("T20");
        t20Cup.setTournamentType("League");
        t20Cup.setMaxTeams(8);
        t20Cup.setStatus("Ongoing");
        t20Cup.setDescription("[DEMO DATA] Flagship 20-over club league with live NRR standings and playoffs.");
        t20Cup.setVenueInfo("Wankhede Practice Ground & Chinnaswamy Turf");
        t20Cup.setRulesSummary("20 overs per side. Win: 2 pts, Tie/NR: 1 pt. Top 4 qualify for semi-finals.");
        t20Cup.getTeams().addAll(List.of(teams.get(0), teams.get(1), teams.get(2), teams.get(4), teams.get(7)));
        t20Cup = tournamentRepository.save(t20Cup);

        Tournament odiChallenge = new Tournament();
        odiChallenge.setName("Metro One-Day Challenge (Demo)");
        odiChallenge.setShortCode("MODC");
        odiChallenge.setSeason("2026");
        odiChallenge.setOrganizerName("Metro Cricket Association");
        odiChallenge.setLocation("New Delhi & Kolkata");
        odiChallenge.setStartDate(today.plusDays(5));
        odiChallenge.setEndDate(today.plusDays(35));
        odiChallenge.setRegistrationDeadline(today.plusDays(2));
        odiChallenge.setFormat("ODI");
        odiChallenge.setTournamentType("Group Stage");
        odiChallenge.setMaxTeams(8);
        odiChallenge.setStatus("Upcoming");
        odiChallenge.setDescription("[DEMO DATA] 50-over inter-city club championship.");
        odiChallenge.setVenueInfo("Kotla Club Ground & Eden Club Ground");
        odiChallenge.getTeams().addAll(List.of(teams.get(3), teams.get(5), teams.get(0), teams.get(1)));
        odiChallenge = tournamentRepository.save(odiChallenge);

        Tournament t10Knockout = new Tournament();
        t10Knockout.setName("Super 10 Knockout Trophy (Demo)");
        t10Knockout.setShortCode("S10KT");
        t10Knockout.setSeason("2026");
        t10Knockout.setOrganizerName("West Zone Cricket Board");
        t10Knockout.setLocation("Pune");
        t10Knockout.setStartDate(today.minusDays(2));
        t10Knockout.setEndDate(today.plusDays(12));
        t10Knockout.setRegistrationDeadline(today.minusDays(5));
        t10Knockout.setFormat("T10");
        t10Knockout.setTournamentType("Knockout");
        t10Knockout.setMaxTeams(4);
        t10Knockout.setStatus("Ongoing");
        t10Knockout.setDescription("[DEMO DATA] Fast-paced 10-over knockout tournament.");
        t10Knockout.setVenueInfo("Gahunje Turf Arena");
        t10Knockout.getTeams().addAll(List.of(teams.get(6), teams.get(0), teams.get(4), teams.get(7)));
        t10Knockout = tournamentRepository.save(t10Knockout);

        // 3. Seed 4 Completed Matches in T20 Cup (with Innings, PlayerInningsStats, Playing XI)
        seedCompletedT20Match(
            t20Cup, 1, today.minusDays(10), "19:30",
            teams.get(0), rosters.get(0),
            teams.get(1), rosters.get(1),
            176, 5, 120, new int[]{64, 42, 31, 22, 11}, new int[]{38, 25, 19, 14, 7}, new int[]{2, 1, 1, 1, 0},
            158, 7, 120, new int[]{55, 34, 28, 19, 12}, new int[]{36, 24, 20, 14, 8}, new int[]{2, 2, 2, 1, 0},
            "Mumbai Strikers XI won by 18 runs", teams.get(0).getName(), rosters.get(0).get(0).getFullName()
        );

        seedCompletedT20Match(
            t20Cup, 2, today.minusDays(8), "19:30",
            teams.get(4), rosters.get(4),
            teams.get(2), rosters.get(2),
            149, 8, 120, new int[]{48, 33, 27, 18, 13}, new int[]{34, 24, 20, 15, 10}, new int[]{2, 2, 1, 1, 2},
            152, 4, 110, new int[]{61, 39, 25, 16, 4}, new int[]{37, 26, 18, 12, 5}, new int[]{2, 1, 1, 0, 0},
            "Chennai Mariners CC won by 6 wickets", teams.get(2).getName(), rosters.get(2).get(0).getFullName()
        );

        seedCompletedT20Match(
            t20Cup, 3, today.minusDays(5), "19:30",
            teams.get(0), rosters.get(0),
            teams.get(2), rosters.get(2),
            184, 4, 120, new int[]{78, 46, 29, 18, 5}, new int[]{44, 28, 18, 12, 4}, new int[]{2, 1, 1, 0, 0},
            172, 6, 120, new int[]{52, 41, 30, 21, 14}, new int[]{33, 27, 21, 16, 9}, new int[]{2, 2, 1, 1, 0},
            "Mumbai Strikers XI won by 12 runs", teams.get(0).getName(), rosters.get(0).get(0).getFullName()
        );

        seedCompletedT20Match(
            t20Cup, 4, today.minusDays(3), "19:30",
            teams.get(1), rosters.get(1),
            teams.get(4), rosters.get(4),
            168, 6, 120, new int[]{58, 37, 29, 20, 14}, new int[]{38, 25, 21, 14, 10}, new int[]{2, 2, 1, 1, 0},
            144, 9, 120, new int[]{44, 31, 24, 18, 15}, new int[]{31, 22, 19, 15, 12}, new int[]{3, 2, 2, 1, 1},
            "Bengaluru Royals Club won by 24 runs", teams.get(1).getName(), rosters.get(1).get(0).getFullName()
        );

        standingsService.recordStandingsSnapshotAndBroadcast(t20Cup.getId());

        // 4. Seed 4 Upcoming Fixtures across the 3 tournaments
        seedUpcomingMatch(t20Cup, 5, today.plusDays(2), "19:30", teams.get(0), teams.get(4), "T20", 20, "LEAGUE");
        seedUpcomingMatch(t20Cup, 6, today.plusDays(4), "19:30", teams.get(1), teams.get(7), "T20", 20, "LEAGUE");
        seedUpcomingMatch(odiChallenge, 1, today.plusDays(6), "09:30", teams.get(3), teams.get(5), "ODI", 50, "GROUP_A");
        seedUpcomingMatch(t10Knockout, 1, today.plusDays(3), "18:00", teams.get(6), teams.get(7), "T10", 10, "SEMI_FINAL");

        log.info("DemoDataSeeder: completed seeding 8 teams, 40 players, 3 tournaments, and 8 matches.");
    }

    private void seedDemoLiveMatchIfMissing() {
        boolean exists = matchRepository.findByStatusIgnoreCase("LIVE").stream()
            .anyMatch(m -> m.getMatchTitle() != null && m.getMatchTitle().contains("[DEMO]"));
        if (exists) {
            return;
        }
        Team mumbai = teamRepository.findByNameIgnoreCase("Mumbai Strikers XI").orElse(null);
        Team jaipur = teamRepository.findByNameIgnoreCase("Jaipur Royals CC").orElse(null);
        if (mumbai == null || jaipur == null) {
            return;
        }
        List<Player> mumbaiPlayers = new ArrayList<>(mumbai.getSquadPlayers());
        List<Player> jaipurPlayers = new ArrayList<>(jaipur.getSquadPlayers());
        if (mumbaiPlayers.size() < 3 || jaipurPlayers.size() < 3) {
            return;
        }

        Tournament t20Cup = tournamentRepository.findByStatusIgnoreCase("Ongoing").stream()
            .filter(t -> t.getName() != null && t.getName().contains("Premier T20 Cup"))
            .findFirst()
            .orElse(null);

        Match liveMatch = new Match();
        liveMatch.setMatchTitle("[DEMO] Mumbai Strikers XI vs Jaipur Royals CC");
        liveMatch.setTeam1(mumbai);
        liveMatch.setTeam2(jaipur);
        liveMatch.setTournament(t20Cup);
        liveMatch.setFormat("T20");
        liveMatch.setOvers(20);
        liveMatch.setMatchDate(LocalDate.now());
        liveMatch.setMatchTime("19:30");
        liveMatch.setVenue(mumbai.getHomeGround());
        liveMatch.setStatus("LIVE");
        liveMatch.setTossWinner(mumbai.getName());
        liveMatch.setTossDecision("BAT");
        liveMatch.setTossDetails(mumbai.getName() + " won the toss and elected to bat");
        liveMatch.setStage("LEAGUE");
        liveMatch.setFixtureNumber(7);
        liveMatch.setDescription("[DEMO DATA] Simulated live T20 match for scoring and scoreboard preview.");
        liveMatch = matchRepository.save(liveMatch);

        createInnings(liveMatch, mumbai, jaipur, 1, 164, 6, 120, 20, null);

        Innings inn2 = new Innings();
        inn2.setMatch(liveMatch);
        inn2.setBattingTeam(jaipur);
        inn2.setBowlingTeam(mumbai);
        inn2.setInningsNumber(2);
        inn2.setTotalRuns(108);
        inn2.setTotalWickets(3);
        inn2.setTotalLegalBalls(76);
        inn2.setOversLimit(20);
        inn2.setTargetRuns(165);
        inn2.setWides(3);
        inn2.setNoBalls(1);
        inn2.setByes(0);
        inn2.setLegByes(2);
        inn2.setTotalExtras(6);
        inn2.setStriker(jaipurPlayers.get(0));
        inn2.setNonStriker(jaipurPlayers.get(2));
        inn2.setCurrentBowler(mumbaiPlayers.get(3));
        inn2.setStatus("IN_PROGRESS");
        inn2 = inningsRepository.save(inn2);

        PlayerInningsStats s1 = new PlayerInningsStats();
        s1.setInnings(inn2);
        s1.setPlayer(jaipurPlayers.get(0));
        s1.setBattingOrder(1);
        s1.setRuns(46);
        s1.setBallsFaced(31);
        s1.setFours(5);
        s1.setSixes(2);
        s1.setOut(false);
        s1.setDismissalText("batting");
        statsRepository.save(s1);

        PlayerInningsStats s2 = new PlayerInningsStats();
        s2.setInnings(inn2);
        s2.setPlayer(jaipurPlayers.get(2));
        s2.setBattingOrder(4);
        s2.setRuns(24);
        s2.setBallsFaced(18);
        s2.setFours(2);
        s2.setSixes(1);
        s2.setOut(false);
        s2.setDismissalText("batting");
        statsRepository.save(s2);

        PlayerInningsStats bw = new PlayerInningsStats();
        bw.setInnings(inn2);
        bw.setPlayer(mumbaiPlayers.get(3));
        bw.setBallsBowled(16);
        bw.setRunsConceded(22);
        bw.setWicketsTaken(1);
        statsRepository.save(bw);

        log.info("DemoDataSeeder: seeded [DEMO] live match '{}'.", liveMatch.getMatchTitle());
    }

    private void seedCompletedT20Match(
        Tournament tournament,
        int fixtureNum,
        LocalDate date,
        String time,
        Team batFirst,
        List<Player> batFirstPlayers,
        Team batSecond,
        List<Player> batSecondPlayers,
        int inn1Runs,
        int inn1Wkts,
        int inn1Balls,
        int[] inn1BatterRuns,
        int[] inn1BatterBalls,
        int[] inn1BowlerWkts,
        int inn2Runs,
        int inn2Wkts,
        int inn2Balls,
        int[] inn2BatterRuns,
        int[] inn2BatterBalls,
        int[] inn2BowlerWkts,
        String resultSummary,
        String winnerName,
        String potm
    ) {
        Match match = new Match();
        match.setMatchTitle(batFirst.getName() + " vs " + batSecond.getName());
        match.setTeam1(batFirst);
        match.setTeam2(batSecond);
        match.setTournament(tournament);
        match.setFormat("T20");
        match.setOvers(20);
        match.setMatchDate(date);
        match.setMatchTime(time);
        match.setVenue(batFirst.getHomeGround());
        match.setStatus("COMPLETED");
        match.setTossWinner(batFirst.getName());
        match.setTossDecision("BAT");
        match.setTossDetails(batFirst.getName() + " won the toss and elected to bat");
        match.setResultSummary(resultSummary);
        match.setWinningTeamName(winnerName);
        match.setPlayerOfTheMatch(potm);
        match.setStage("LEAGUE");
        match.setFixtureNumber(fixtureNum);
        match.setDescription("[DEMO DATA] Completed league fixture in " + tournament.getName());
        match = matchRepository.save(match);

        seedPlayingXiForTeam(match, batFirst, batFirstPlayers);
        seedPlayingXiForTeam(match, batSecond, batSecondPlayers);

        Innings inn1 = createInnings(match, batFirst, batSecond, 1, inn1Runs, inn1Wkts, inn1Balls, 20, null);
        seedInningsPlayerStats(inn1, batFirstPlayers, inn1BatterRuns, inn1BatterBalls, batSecondPlayers, inn1BowlerWkts, inn1Runs);

        Innings inn2 = createInnings(match, batSecond, batFirst, 2, inn2Runs, inn2Wkts, inn2Balls, 20, inn1Runs + 1);
        seedInningsPlayerStats(inn2, batSecondPlayers, inn2BatterRuns, inn2BatterBalls, batFirstPlayers, inn2BowlerWkts, inn2Runs);
    }

    private Innings createInnings(
        Match match,
        Team battingTeam,
        Team bowlingTeam,
        int inningsNumber,
        int runs,
        int wickets,
        int legalBalls,
        int oversLimit,
        Integer targetRuns
    ) {
        Innings inn = new Innings();
        inn.setMatch(match);
        inn.setBattingTeam(battingTeam);
        inn.setBowlingTeam(bowlingTeam);
        inn.setInningsNumber(inningsNumber);
        inn.setTotalRuns(runs);
        inn.setTotalWickets(wickets);
        inn.setTotalLegalBalls(legalBalls);
        inn.setOversLimit(oversLimit);
        inn.setTargetRuns(targetRuns);
        inn.setWides(4);
        inn.setNoBalls(1);
        inn.setByes(1);
        inn.setLegByes(2);
        inn.setTotalExtras(8);
        inn.setStatus("COMPLETED");
        return inningsRepository.save(inn);
    }

    private void seedInningsPlayerStats(
        Innings inn,
        List<Player> batters,
        int[] batRuns,
        int[] batBalls,
        List<Player> bowlers,
        int[] bowlWkts,
        int totalRunsConceded
    ) {
        for (int i = 0; i < batters.size(); i++) {
            PlayerInningsStats bs = new PlayerInningsStats();
            bs.setInnings(inn);
            bs.setPlayer(batters.get(i));
            bs.setBattingOrder(i + 1);
            bs.setRuns(batRuns[i]);
            bs.setBallsFaced(batBalls[i]);
            bs.setFours(batRuns[i] / 12);
            bs.setSixes(batRuns[i] / 25);
            bs.setOut(i < 4);
            bs.setDismissalText(i < 4 ? "c & b " + bowlers.get(Math.min(i + 2, bowlers.size() - 1)).getFullName() : "not out");
            statsRepository.save(bs);
        }

        // Bowlers (last 3 players of bowling squad)
        int[] oversBalls = {24, 24, 24, 24, 24};
        int remainingRuns = Math.max(0, totalRunsConceded - 8);
        for (int i = 0; i < bowlers.size(); i++) {
            Player bowler = bowlers.get(i);
            PlayerInningsStats bws = new PlayerInningsStats();
            bws.setInnings(inn);
            bws.setPlayer(bowler);
            bws.setBallsBowled(oversBalls[i]);
            bws.setMaidens(i == 3 ? 1 : 0);
            int conceded = (i == bowlers.size() - 1) ? remainingRuns : remainingRuns / (bowlers.size() - i);
            remainingRuns -= conceded;
            bws.setRunsConceded(conceded);
            bws.setWicketsTaken(bowlWkts[i]);
            statsRepository.save(bws);
        }
    }

    private void seedPlayingXiForTeam(Match match, Team team, List<Player> players) {
        for (int i = 0; i < players.size(); i++) {
            MatchPlayingXi xi = new MatchPlayingXi();
            xi.setMatch(match);
            xi.setTeam(team);
            xi.setPlayer(players.get(i));
            xi.setBattingOrder(i + 1);
            xi.setCaptain(i == 0);
            xi.setWicketkeeper(i == 1);
            playingXiRepository.save(xi);
        }
    }

    private void seedUpcomingMatch(
        Tournament tournament,
        int fixtureNum,
        LocalDate date,
        String time,
        Team team1,
        Team team2,
        String format,
        int overs,
        String stage
    ) {
        Match m = new Match();
        m.setMatchTitle(team1.getName() + " vs " + team2.getName());
        m.setTeam1(team1);
        m.setTeam2(team2);
        m.setTournament(tournament);
        m.setFormat(format);
        m.setOvers(overs);
        m.setMatchDate(date);
        m.setMatchTime(time);
        m.setVenue(team1.getHomeGround());
        m.setStatus("UPCOMING");
        m.setStage(stage);
        m.setFixtureNumber(fixtureNum);
        m.setDescription("[DEMO DATA] Upcoming " + format + " fixture in " + tournament.getName());
        matchRepository.save(m);
    }
}
