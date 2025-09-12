package ch.fhnw.simplechatbot;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.Template;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;
import java.util.Map;

@Path("/")
public class HTMLGenerator {

    private static final Logger LOG = Logger.getLogger(ChatResource.class);

    @Inject
    Template index;

    @Inject
    ChatGenerator chatGenerator;

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance generate() {
        return index.data("messages", chatGenerator.messagesFromEliza);
    }

}
