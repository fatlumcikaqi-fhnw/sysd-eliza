package ch.fhnw.simplechatbot;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatLogTest {

    @TempDir
    Path dir;

    @Test
    void appendsOneJsonLinePerMessageIntoPodFile() throws IOException {
        ChatLog chatLog = new ChatLog();
        chatLog.dir = dir.toString();
        chatLog.podName = "eliza-pod-1";

        chatLog.append("Hi", "Hello");
        chatLog.append("How are you?", "Fine");

        List<String> lines = Files.readAllLines(dir.resolve("eliza-pod-1.jsonl"));
        assertEquals(2, lines.size());
        JSONObject first = new JSONObject(lines.get(0));
        assertEquals("Hi", first.getString("message"));
        assertEquals("Hello", first.getString("answer"));
        assertEquals("eliza-pod-1", first.getString("pod"));
    }
}
