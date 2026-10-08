package ch.fhnw.simplechatbot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LLMServiceTest {

    @Test
    public void detectsNoCreditsError() {
        assertTrue(LLMService.isNoCreditsError("{\"error\":\"You have no remaining credits. Purchase pre-paid credits.\"}"));
    }

    @Test
    public void doesNotTreatOtherErrorsAsNoCreditsError() {
        assertFalse(LLMService.isNoCreditsError("{\"error\":\"Model not found\"}"));
    }
}
