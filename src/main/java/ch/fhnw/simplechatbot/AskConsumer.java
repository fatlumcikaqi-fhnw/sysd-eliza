package ch.fhnw.simplechatbot;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.reactive.messaging.GenericPayload;
import io.smallrye.reactive.messaging.rabbitmq.OutgoingRabbitMQMetadata;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Acknowledgment;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.eclipse.microprofile.reactive.messaging.Metadata;
import org.eclipse.microprofile.reactive.messaging.Outgoing;
import org.jboss.logging.Logger;

/**
 * Takes a question from the queue "eliza" and returns the answer, which goes to the queue "cw".
 * Several eliza pods consume from the same queue, RabbitMQ gives each question to only one of them.
 */
@ApplicationScoped
public class AskConsumer {

    private static final Logger LOG = Logger.getLogger(AskConsumer.class);

    // persistent: survives a broker restart
    private static final Metadata PERSISTENT = Metadata.of(new OutgoingRabbitMQMetadata.Builder()
            .withDeliveryMode(2)
            .build());

    @Inject
    ChatGenerator chatGenerator;

    @Inject
    ChatLog chatLog;

    // POST_PROCESSING: the question is acked only after the broker has confirmed the answer;
    // an exception nacks it, so it goes back to the queue
    @Incoming("asks")
    @Outgoing("answers")
    @Acknowledgment(Acknowledgment.Strategy.POST_PROCESSING)
    @Blocking
    GenericPayload<JsonObject> onAsk(JsonObject ask) throws Exception {
        String message = ask.getString("message");
        String answer;
        try {
            answer = chatGenerator.getAnswer(message);
        } catch (Exception e) {
            // wait before the question goes back to the queue, otherwise it comes back immediately in a loop
            LOG.error("No answer from the LLM, retry in 5s: " + e.getMessage());
            Thread.sleep(5000);
            throw e;
        }
        chatLog.append(message, answer);
        JsonObject reply = new JsonObject()
                .put("id", ask.getLong("id"))
                .put("from", "eliza")
                .put("message", answer);
        LOG.info("Answered " + reply.encode());
        return GenericPayload.of(reply, PERSISTENT);
    }
}
