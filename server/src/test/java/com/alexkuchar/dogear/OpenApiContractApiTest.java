package com.alexkuchar.dogear;

import com.github.difflib.DiffUtils;
import com.github.difflib.UnifiedDiffUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

class OpenApiContractApiTest extends ApiTest {

    static final Path CONTRACT = Path.of("..", "openapi.json");
    static final String UPDATE_PROPERTY = "dogear.openapi.update";
    static final String UPDATE_COMMAND = "./mvnw test -Dtest=OpenApiContractApiTest -D" + UPDATE_PROPERTY + "=true";

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final DefaultIndenter INDENTER = new DefaultIndenter("  ", "\n");
    private static final DefaultPrettyPrinter PRETTY_PRINTER = new DefaultPrettyPrinter(
            Separators.createDefaultInstance().withObjectNameValueSpacing(Separators.Spacing.AFTER))
            .withObjectIndenter(INDENTER)
            .withArrayIndenter(INDENTER);

    @Test
    void liveSpecMatchesTheCommittedContract() throws IOException {
        var live = canonical(given().when().get("/v3/api-docs").then().statusCode(200).extract().asString());

        if (Boolean.getBoolean(UPDATE_PROPERTY)) {
            Files.writeString(CONTRACT, live);
            return;
        }

        var committed = Files.exists(CONTRACT) ? Files.readString(CONTRACT) : "";
        var diff = unifiedDiff(committed, live);
        assertThat(diff)
                .withFailMessage(() -> """
                        The live OpenAPI spec differs from the committed contract openapi.json.
                        If the change is intended, regenerate it from server/ with:
                          %s

                        %s""".formatted(UPDATE_COMMAND, String.join("\n", diff)))
                .isEmpty();
    }

    private static String canonical(String spec) {
        var root = (ObjectNode) JSON.readTree(spec);
        root.remove("servers");
        return JSON.writer().with(PRETTY_PRINTER).writeValueAsString(sorted(root)) + "\n";
    }

    private static JsonNode sorted(JsonNode node) {
        if (node.isObject()) {
            var result = JSON.createObjectNode();
            node.propertyNames().stream().sorted().forEach(name -> result.set(name, sorted(node.get(name))));
            return result;
        }
        if (node.isArray()) {
            var result = JSON.createArrayNode();
            node.values().forEach(element -> result.add(sorted(element)));
            return result;
        }
        return node;
    }

    private static List<String> unifiedDiff(String committed, String live) {
        var committedLines = committed.lines().toList();
        var liveLines = live.lines().toList();
        return UnifiedDiffUtils.generateUnifiedDiff("openapi.json (committed)", "openapi.json (live)",
                committedLines, DiffUtils.diff(committedLines, liveLines), 3);
    }
}
