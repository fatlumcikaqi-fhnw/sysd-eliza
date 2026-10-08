package ch.fhnw.simplechatbot;

import jakarta.inject.Singleton;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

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
    static final String NO_CREDITS_FALLBACK_ANSWER = "What remains meaningful when resources become limited?";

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
            if (isNoCreditsError(response.body())) {
                return NO_CREDITS_FALLBACK_ANSWER;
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

    static boolean isNoCreditsError(String responseBody) {
        return responseBody != null && responseBody.toLowerCase().contains(NO_CREDITS_ERROR);
    }
}
