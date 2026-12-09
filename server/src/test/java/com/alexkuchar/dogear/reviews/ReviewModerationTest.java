package com.alexkuchar.dogear.reviews;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewModerationTest {

    @Test
    void theThirdDistinctReportHidesTheReview() {
        var review = new Review();

        assertThat(review.hideIfReportedBy(1)).isFalse();
        assertThat(review.hideIfReportedBy(2)).isFalse();
        assertThat(review.hidden()).isFalse();

        assertThat(review.hideIfReportedBy(3)).isTrue();
        assertThat(review.hidden()).isTrue();
    }

    @Test
    void furtherReportsLeaveAHiddenReviewAsItIs() {
        var review = new Review();
        review.hideIfReportedBy(3);

        assertThat(review.hideIfReportedBy(4)).isFalse();
        assertThat(review.hidden()).isTrue();
    }

    @Test
    void restoringShowsAHiddenReviewAgain() {
        var review = new Review();
        review.hideIfReportedBy(3);

        assertThat(review.restore()).isTrue();
        assertThat(review.hidden()).isFalse();
        assertThat(review.restore()).isFalse();
    }
}
