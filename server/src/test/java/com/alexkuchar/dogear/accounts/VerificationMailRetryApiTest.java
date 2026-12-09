package com.alexkuchar.dogear.accounts;

import com.alexkuchar.dogear.ApiTest;
import com.alexkuchar.dogear.Mailpit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import static com.alexkuchar.dogear.accounts.EmailVerificationApiTest.follow;
import static com.alexkuchar.dogear.accounts.EmailVerificationApiTest.linkIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

@TestPropertySource(properties = "dogear.events.retry-interval=500ms")
class VerificationMailRetryApiTest extends ApiTest {

    @Autowired
    private Mailpit mailpit;

    @MockitoSpyBean
    private MailSender mailSender;

    @Test
    void verificationEmailIsSentOnceTheMailServerRecovers() {
        var failuresLeft = new AtomicInteger(2);
        doAnswer(invocation -> {
            if (failuresLeft.getAndDecrement() > 0) {
                throw new MailSendException("SMTP server unavailable");
            }
            return invocation.callRealMethod();
        }).when(mailSender).send(any(SimpleMailMessage[].class));
        var email = uniqueEmail();

        registerUser(email);

        follow(linkIn(mailpit.awaitMessageTo(email))).then().statusCode(200);
        assertThat(failuresLeft).hasNegativeValue();
    }
}
