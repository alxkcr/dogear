package com.alexkuchar.dogear.tracking;

import org.junit.jupiter.api.Test;
import org.springframework.web.ErrorResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProgressTest {

    @Test
    void percentageIsDerivedFromPagesAndRoundedDown() {
        assertThat(new Progress(0, 412).percentage()).isZero();
        assertThat(new Progress(103, 412).percentage()).isEqualTo(25);
        assertThat(new Progress(411, 412).percentage()).isEqualTo(99);
        assertThat(new Progress(412, 412).percentage()).isEqualTo(100);
    }

    @Test
    void pagesOutsideTheBookAreRejected() {
        assertThatThrownBy(() -> new Progress(413, 412))
                .isInstanceOf(ErrorResponseException.class)
                .extracting(e -> ((ErrorResponseException) e).getBody().getType().toString())
                .isEqualTo("https://dogear.alexkuchar.com/problems/page-beyond-total");
        assertThatThrownBy(() -> new Progress(-1, 412)).isInstanceOf(ErrorResponseException.class);
    }

    @Test
    void largeBooksDoNotOverflow() {
        assertThat(new Progress(Integer.MAX_VALUE / 2, Integer.MAX_VALUE).percentage()).isEqualTo(49);
    }
}
