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
    
    // setting model name to be used on Huggingface
    //    Important: the model needs to be available via the Huggingface inference provider
    //    The following query lists these: https://huggingface.co/models?inference_provider=hf-inference&pipeline_tag=text-generation&sort=trending
    private static final String MODEL_NAME = "microsoft/Phi-3-mini-4k-instruct";
    // setting API URL for Huggingface - docs: https://huggingface.co/docs/inference-providers/en/tasks/chat-completion
    private static final String API_URL = "https://router.huggingface.co/hf-inference/models/" + MODEL_NAME + "/v1/chat/completions";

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
}
