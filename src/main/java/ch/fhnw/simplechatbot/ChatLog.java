package ch.fhnw.simplechatbot;

import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/**
 * Persists every answered message as one JSON line on the shared volume.
 * One file per pod (HOSTNAME = pod name): all pods share the RWX volume,
 * but no two pods ever write to the same file, so no lock across pods is needed.
 */
@Singleton
public class ChatLog {

    private static final Logger LOG = Logger.getLogger(ChatLog.class);

    // mountPath of the PVC in the deployment
    private static final String DIR = "/work/data";

    @ConfigProperty(name = "HOSTNAME", defaultValue = "local")
    String podName;

    // synchronized: several request threads of the same pod append to the same file
    synchronized void append(String message, String answer) {
        String line = new JSONObject()
                .put("time", Instant.now().toString())
                .put("pod", podName)
                .put("message", message)
                .put("answer", answer)
                + "\n";
        try {
            Files.writeString(Path.of(DIR, podName + ".jsonl"), line,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // a storage problem must not break the chat
            LOG.error("Could not write chat log: " + e.getMessage());
        }
    }
}
