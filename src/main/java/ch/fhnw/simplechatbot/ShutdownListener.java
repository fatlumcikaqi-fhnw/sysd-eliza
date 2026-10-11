package ch.fhnw.simplechatbot;

import io.quarkus.runtime.ShutdownEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.jboss.logging.Logger;

@ApplicationScoped
public class ShutdownListener {

    private static final Logger LOG = Logger.getLogger(ShutdownListener.class);

    // fired by Quarkus on SIGTERM (e.g. pod deletion, drain, rollout)
    void onStop(@Observes ShutdownEvent ev) {
        LOG.info("Eliza is shutting down. Goodbye!");
    }
}
