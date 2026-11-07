package ch.fhnw.simplechatbot;

import jakarta.inject.Singleton;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.json.JSONArray;
import org.json.JSONObject;

@Singleton
public class LLMService {
    
    // setting model name to be used on Huggingface, with the ":cheapest" policy suffix so the
    // router always picks whichever available provider currently charges least for this model
    // (avoids hardcoding one provider, which breaks with 404s once that provider drops the model)
    // Note: only providers enabled at https://hf.co/settings/inference-providers are eligible -
    // pick a model available on one of those. Avoid "reasoning" models (gpt-oss, Qwen3, ...): they
    // spend max_tokens on hidden reasoning first and can return an empty reply for short budgets.
    private static final String MODEL_NAME = "meta-llama/Llama-3.1-8B-Instruct:cheapest";
    // unified router URL (no provider hardcoded) - docs: https://huggingface.co/docs/inference-providers/en/index
    private static final String API_URL = "https://router.huggingface.co/v1/chat/completions";
    private static final String NO_CREDITS_ERROR = "no remaining credits";
    // HTTP 402 Payment Required: HF account has no credits left
    private static final int NO_CREDITS_STATUS = 402;
    // rotating fallback answers when HF has no credits (no #, & or emojis: CW puts them into a URL)
    static final List<String> NO_CREDITS_FALLBACK_ANSWERS = List.of(
            "My brain ran out of tokens. Please insert coin.===STOP===",
            "Out of credits. Thinking is a premium feature now.===STOP===",
            "I would answer, but my wallet says no.===STOP===",
            "Error 402: wisdom requires payment.===STOP===");
    private final AtomicInteger fallbackIndex = new AtomicInteger();

    @ConfigProperty(name = "huggingface_api_token")
    String API_TOKEN;

    public String chatMessage(String inputMessage) throws IOException, InterruptedException {

        if (API_TOKEN == null || API_TOKEN.isEmpty()) {
            throw new IllegalStateException("Huggingface API token is not set.");
        }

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
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + API_TOKEN)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            if (response.statusCode() == NO_CREDITS_STATUS || isNoCreditsError(response.body())) {
                return nextNoCreditsAnswer();
            }
            throw new IOException("HuggingFace Router API error: " + response.body());
        }
        
        // Parse response (OpenAI compatible: choices[0].message.content)
        JSONObject respObj = new JSONObject(response.body());
        JSONArray choices = respObj.optJSONArray("choices");
        if (choices != null && !choices.isEmpty()) {
            JSONObject choice = choices.getJSONObject(0);
            JSONObject message = choice.optJSONObject("message");
            if (message != null) {
                return message.optString("content", "");
            }
        }

        // TODO how to handle empty response from LLM?
        return "";
    }

    String nextNoCreditsAnswer() {
        int i = Math.floorMod(fallbackIndex.getAndIncrement(), NO_CREDITS_FALLBACK_ANSWERS.size());
        return NO_CREDITS_FALLBACK_ANSWERS.get(i);
    }

    static boolean isNoCreditsError(String responseBody) {
        return responseBody != null && responseBody.toLowerCase().contains(NO_CREDITS_ERROR);
    }
}
