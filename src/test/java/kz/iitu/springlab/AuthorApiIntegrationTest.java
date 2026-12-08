package kz.iitu.springlab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Task 4 — the whole application on a random port against a REAL PostgreSQL in Docker.
 * Flyway V1..V5 run on an empty PostgreSQL, Hibernate validates the schema, and the
 * requests go through the real security chain (HTTP Basic, users and BCrypt hashes from V4).
 * Without Docker the class is reported as skipped (not failed) — see docs/lab12-evidence.md.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class AuthorApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Value("${local.server.port}")
    int port;

    private RestClient as(String user, String password) {
        return RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultHeaders(headers -> headers.setBasicAuth(user, password))
                .build();
    }

    @Test
    void theFlywaySeedDataIsReadableFromPostgres() {
        List<Map<String, Object>> kazakh = as("user", "user123").get()
                .uri("/api/authors?country=KZ")
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });

        assertThat(kazakh).extracting(author -> author.get("name")).contains("Abai Kunanbayuly");
    }

    @Test
    void createsThenReadsBackThenDeletesAnAuthor() {
        RestClient admin = as("admin", "admin123");

        ResponseEntity<Map> created = admin.post().uri("/api/authors")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\":\"Mukhtar Auezov\",\"country\":\"kz\"}")
                .retrieve()
                .toEntity(Map.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        Number id = (Number) created.getBody().get("id");

        Map<?, ?> read = admin.get().uri("/api/authors/{id}", id).retrieve().body(Map.class);
        assertThat(read.get("name")).isEqualTo("Mukhtar Auezov");
        assertThat(read.get("country")).isEqualTo("KZ");

        int deleted = admin.delete().uri("/api/authors/{id}", id)
                .exchange((request, response) -> response.getStatusCode().value());
        int afterDelete = admin.get().uri("/api/authors/{id}", id)
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(deleted).isEqualTo(204);
        assertThat(afterDelete).isEqualTo(404);
    }

    @Test
    void anAuthorWithBooksIsNotDeleted() {
        RestClient admin = as("admin", "admin123");
        List<Map<String, Object>> americans = admin.get().uri("/api/authors?country=US")
                .retrieve().body(new ParameterizedTypeReference<>() { });
        Object blochId = americans.stream()
                .filter(author -> "Joshua Bloch".equals(author.get("name")))
                .findFirst().orElseThrow().get("id");

        int status = admin.delete().uri("/api/authors/{id}", blochId)
                .exchange((request, response) -> response.getStatusCode().value());

        assertThat(status).isEqualTo(409);
    }

    @Test
    void anOrdinaryUserCannotCreateAnAuthor() {
        int status = as("user", "user123").post().uri("/api/authors")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\":\"Somebody\",\"country\":\"KZ\"}")
                .exchange((request, response) -> response.getStatusCode().value());

        assertThat(status).isEqualTo(403);
    }
}
