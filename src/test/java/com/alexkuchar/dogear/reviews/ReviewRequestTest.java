package com.alexkuchar.dogear.reviews;

import com.alexkuchar.dogear.reviews.ReviewController.ReviewRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewRequestTest {

    @Test
    void stripsSurroundingWhitespaceFromTheText() {
        assertThat(new ReviewRequest(4, "  Loved it.\n", true).content())
                .isEqualTo(new Review.Content(4, "Loved it.", true));
    }

    @Test
    void treatsBlankOrMissingTextAsNoText() {
        assertThat(new ReviewRequest(3, " \n\t ", false).content().text()).isNull();
        assertThat(new ReviewRequest(3, "", false).content().text()).isNull();
        assertThat(new ReviewRequest(3, null, false).content().text()).isNull();
    }
}
