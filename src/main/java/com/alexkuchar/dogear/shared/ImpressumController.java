package com.alexkuchar.dogear.shared;

import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

@RestController
@EnableConfigurationProperties(OperatorProperties.class)
class ImpressumController {

    private static final String PATH = "/impressum";
    private static final String OPEN_LIBRARY = "Open Library";
    private static final String OPEN_LIBRARY_URL = "https://openlibrary.org";

    private final OperatorProperties operator;

    ImpressumController(OperatorProperties operator) {
        this.operator = operator;
    }

    @SecurityRequirements
    @GetMapping(path = PATH, produces = "text/html;charset=UTF-8")
    String page() {
        var phone = phone();
        var phoneLine = phone == null ? "" : "<br>Phone: " + escape(phone);
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head><meta charset="utf-8"><title>Impressum – Dogear</title></head>
                <body>
                <h1>Impressum</h1>
                <h2>Information pursuant to § 5 DDG</h2>
                <p>%s<br>%s<br>%s %s<br>%s</p>
                <h2>Contact</h2>
                <p>Email: <a href="mailto:%s">%s</a>%s</p>
                <h2>Book data and covers</h2>
                <p>Book data and cover images come from <a href="%s">%s</a>, \
                a project of the Internet Archive. Covers are removed on request: write to the email address above.</p>
                <h2>Source code</h2>
                <p>Dogear is open source: <a href="https://github.com/alxkcr/dogear">github.com/alxkcr/dogear</a>.</p>
                </body>
                </html>
                """.formatted(
                escape(operator.name()), escape(operator.street()),
                escape(operator.postalCode()), escape(operator.city()), escape(operator.country()),
                escape(operator.email()), escape(operator.email()), phoneLine,
                OPEN_LIBRARY_URL, OPEN_LIBRARY);
    }

    @SecurityRequirements
    @GetMapping(path = PATH, produces = MediaType.APPLICATION_JSON_VALUE)
    ImpressumResponse json() {
        return new ImpressumResponse(
                new Operator(operator.name(), operator.street(), operator.postalCode(), operator.city(),
                        operator.country(), operator.email(), phone()),
                new Attribution(OPEN_LIBRARY, OPEN_LIBRARY_URL));
    }

    private String phone() {
        return operator.phone() == null || operator.phone().isBlank() ? null : operator.phone();
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value, "UTF-8");
    }

    record ImpressumResponse(Operator operator, Attribution attribution) {
    }

    record Operator(String name, String street, String postalCode, String city, String country, String email,
            String phone) {
    }

    record Attribution(String name, String url) {
    }
}
