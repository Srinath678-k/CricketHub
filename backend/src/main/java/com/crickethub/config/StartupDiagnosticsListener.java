package com.crickethub.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationFailedEvent;
import org.springframework.boot.web.server.PortInUseException;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import java.sql.SQLException;

/**
 * Logs actionable, secret-free startup troubleshooting hints when CricketHub fails to boot.
 */
@Component
public class StartupDiagnosticsListener implements ApplicationListener<ApplicationFailedEvent> {

    private static final Logger log = LoggerFactory.getLogger(StartupDiagnosticsListener.class);

    @Override
    public void onApplicationEvent(ApplicationFailedEvent event) {
        Throwable root = event.getException();
        while (root != null) {
            if (root instanceof PortInUseException portEx) {
                log.error(
                    "Startup blocked: Port {} is already in use. Stop the existing process holding port {} (or set SERVER_PORT) and retry.",
                    portEx.getPort(),
                    portEx.getPort()
                );
                return;
            }
            if (root instanceof SQLException sqlEx) {
                log.error(
                    "Startup blocked: Database connection failed (SQLState={}, ErrorCode={}). "
                        + "Ensure MySQL 8 is running and DB_HOST/DB_PORT/DB_NAME/DB_USERNAME/DB_PASSWORD in backend/.env are valid, "
                        + "or run with -Dspring-boot.run.profiles=h2 for temporary local testing.",
                    sqlEx.getSQLState(),
                    sqlEx.getErrorCode()
                );
                return;
            }
            root = root.getCause();
        }
    }
}
