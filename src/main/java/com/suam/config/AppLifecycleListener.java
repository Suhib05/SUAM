package com.suam.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Starts the connection pool when Tomcat deploys SUAM and closes it on shutdown.
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppLifecycleListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        AppConfig config = AppConfig.get();
        Database.start(config);
        event.getServletContext().setAttribute("currency", config.currency());
        LOG.info(() -> "SUAM started (db=" + config.dbUrl() + ", zone=" + config.zone() + ")");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        com.suam.util.Mailer.shutdown();
        Database.stop();
        LOG.log(Level.INFO, "SUAM stopped");
    }
}
