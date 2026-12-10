# CricketHub Testing & Verification Report

## Automated Test Suites

### Backend Maven Test Suite (`cd backend; .\mvnw.cmd clean test`)
- **Tooling**: Apache Maven Wrapper `3.9.9` (`backend/mvnw.cmd`) + Java `21.0.13.1` + H2 (`MODE=MySQL` test profile).
- **Test Classes (27 total)**:
  - `AuthControllerTests`, `AuthAndWebSocketTests`, `CricketHubApplicationTests`, `CricketManagementCrudTests`, `CommunityServiceTests`
  - `EndToEndBugSweepTests`, `LiveScoringEngineTests`, `LiveScoringComprehensiveTests`, `ScoringEdgeCasesTests`, `ScoringAndNotificationIdempotencyTests`
  - `MatchManagementTests`, `MatchAnalyticsTests`, `PlayerStatisticsTests`, `RankingsAndComparisonTests`, `ProfileImagesAndUploadTests`, `ProfilesAndPersonalizationTests`
  - `TeamSquadPlayingXiAndFieldingTests`, `ModulesAndJoinRequestsTests`, `TournamentManagementTests`, `TournamentStandingsAndFixturesTests`
  - `NotificationsAndAlertsTests`, `NotificationsAndExternalApiTests`, `ScalabilityAndQueryTests`
  - `SecurityAndRolesTests`, `SecurityAndAdminTests`, `RateLimitAndQueryHardeningTests`, `RegressionAndSecurityAuditTests`

### Frontend Production Build (`npm ci; $env:VITE_BASE_PATH='/CricketHub/'; npm run build`)
- **Code Splitting**: Route-split lazy chunks (`LiveScoring`, `MatchDetails`, `TournamentDetails`, `PlayerDetails`, `PlayerStatistics`, `TeamDetails`, `Rankings`, `AdminDashboard`, `Matches`, etc.) + vendor chunks (`vendor-react`, `vendor-network`, `vendor-icons`).

## Notes
- Backend automated tests run against H2 in MySQL compatibility mode (`backend/src/test/resources/application.properties`).
- Local MySQL 8 and production TiDB Cloud compatibility are verified via standard JPA/Hibernate entity mappings and `MySqlSchemaMigrationRunner`.
