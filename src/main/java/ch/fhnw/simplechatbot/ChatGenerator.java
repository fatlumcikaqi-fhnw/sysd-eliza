package ch.fhnw.simplechatbot;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.util.LinkedHashMap;

@Singleton
public class ChatGenerator {

    private static final Logger LOG = Logger.getLogger(ChatGenerator.class);

    LinkedHashMap<String, String> messagesFromEliza = new LinkedHashMap<>();

    @Inject
    LLMService llmService;


    String getAnswer(String input) throws IOException, InterruptedException {
        LOG.info("Receiving " + input + " for handling to llm");
        String completeOutput;
        completeOutput = llmService.chatMessage(input);

        // store chatbot message in LinkedHashMap for keeping record
        messagesFromEliza.put(String.valueOf(System.currentTimeMillis()),completeOutput);
        return completeOutput;
    }

}
