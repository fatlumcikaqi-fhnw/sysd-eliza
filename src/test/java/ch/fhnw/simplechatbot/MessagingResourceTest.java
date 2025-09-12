package ch.fhnw.simplechatbot;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;


@QuarkusTest
public class MessagingResourceTest {

    @Test
    public void testMessageWithSpacesEndpoint() {
        given()
                .when().get("/message/Hi Joe")
                .then()
                .statusCode(200);
    }
}