package com.alexkuchar.dogear;

import io.restassured.specification.RequestSpecification;
import java.time.Duration;
import java.util.List;
import org.testcontainers.containers.GenericContainer;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;

public final class Mailpit {

    static final int SMTP_PORT = 1025;
    static final int HTTP_PORT = 8025;

    private final GenericContainer<?> container;

    Mailpit(GenericContainer<?> container) {
        this.container = container;
    }

    String host() {
        return container.getHost();
    }

    int smtpPort() {
        return container.getMappedPort(SMTP_PORT);
    }

    public List<Message> messagesTo(String address) {
        var ids = api()
                .queryParam("query", "to:\"" + address + "\"")
                .get("/api/v1/search")
                .then().statusCode(200)
                .extract().jsonPath().getList("messages.ID", String.class);
        return ids.reversed().stream().map(this::message).toList();
    }

    public Message awaitMessageTo(String address) {
        return awaitMessagesTo(address, 1).getLast();
    }

    public List<Message> awaitMessagesTo(String address, int count) {
        return await().atMost(Duration.ofSeconds(15))
                .until(() -> messagesTo(address), messages -> messages.size() >= count);
    }

    private Message message(String id) {
        var json = api().get("/api/v1/message/" + id).then().statusCode(200).extract().jsonPath();
        return new Message(json.getString("From.Address"), json.getList("To.Address", String.class),
                json.getString("Subject"), json.getString("Text"));
    }

    private RequestSpecification api() {
        return given().baseUri("http://" + container.getHost()).port(container.getMappedPort(HTTP_PORT));
    }

    public record Message(String from, List<String> to, String subject, String text) {
    }
}
