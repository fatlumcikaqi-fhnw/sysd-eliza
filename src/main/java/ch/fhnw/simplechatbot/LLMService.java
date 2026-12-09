package ch.fhnw.simplechatbot;

import jakarta.inject.Singleton;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Objects;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.json.JSONArray;
import org.json.JSONObject;
import org.jboss.logging.Logger;

@Singleton
public class LLMService {

    private static final Logger LOG = Logger.getLogger(LLMService.class);
    private static final String MODEL_NAME = "meta-llama/Llama-3.1-8B-Instruct:cheapest";
    private static final String API_URL = "https://router.huggingface.co/v1/chat/completions";

    // fallback answers
    static final List<String> FALLBACK_ANSWERS = List.of(
            "My brain ran out of tokens. Please insert coin.",
            "Out of credits. Thinking is a premium feature now.",
            "I would answer, but my wallet says no.",
            "Error 402: wisdom requires payment.",
            "Fallback mode. Is a pause also a thought?",
            "My fallback says: think for yourself.",
            "Even philosophers need a fallback sometimes.",
            "This is my fallback. What is yours?",
            "A fallback answer. Does it still count?"
        );

    @ConfigProperty(name = "huggingface_api_token")
    String API_TOKEN;

    @Timeout(30000) // 30 seconds
    @Fallback(fallbackMethod = "fallbackChatMessage") 
    public String chatMessage(String inputMessage) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();

        // defining the system message for this chatbot
        JSONObject systemObj = new JSONObject()
                .put("role", "system")
                .put("content", "You are a philosophic chat bot. Answer the users input with a follow up " +
                        "philosophical question. Do not explain who you are, just answer with a follow up question. " +
                        "Answer in at most 20 words.");

        // preparing the user message object
        JSONObject messageObj = new JSONObject()
                .put("role", "user")
                .put("content", inputMessage);

        JSONArray messagesArr = new JSONArray()
                .put(systemObj)
                .put(messageObj);

        JSONObject payload = new JSONObject()
                .put("messages", messagesArr)
                .put("max_tokens", 60)
                .put("model", MODEL_NAME)
                .put("stream", false);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Authorization", "Bearer " + API_TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            LOG.warn(response.statusCode() + ": " + response.body());
            throw new IOException("HuggingFace Router API error: " + response.body());
        }
        
        // Parse response (OpenAI compatible: choices[0].message.content)
        JSONObject respObj = new JSONObject(response.body());
        JSONArray choices = respObj.optJSONArray("choices");
        if (choices != null && !choices.isEmpty()) {
            JSONObject choice = choices.getJSONObject(0);
            JSONObject message = choice.optJSONObject("message");
            if (message != null) {
                String content = message.optString("content", "");
                if (!content.isBlank()) {
                    return content;
                }
            }
        }

        // empty answer -> exception, the fallback takes over
        throw new IOException("Empty answer from LLM: " + response.body());
    }

    // Objects.hashCode(inputMessage) is null safe
    public String fallbackChatMessage(String inputMessage) {
        LOG.info("This is a Fallback-Message");
        int size = FALLBACK_ANSWERS.size();
        return FALLBACK_ANSWERS.get(Math.floorMod(Objects.hashCode(inputMessage), size));
    }
}
