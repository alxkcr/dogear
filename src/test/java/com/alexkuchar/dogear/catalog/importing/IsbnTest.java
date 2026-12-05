package com.alexkuchar.dogear.catalog.importing;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IsbnTest {

    @Test
    void keepsAValidIsbn13() {
        assertThat(Isbn.toIsbn13("978-0-441-17271-9")).isEqualTo("9780441172719");
    }

    @Test
    void convertsAValidIsbn10() {
        assertThat(Isbn.toIsbn13("0441172717")).isEqualTo("9780441172719");
        assertThat(Isbn.toIsbn13("010836528X")).isEqualTo("9780108365287");
    }

    @Test
    void rejectsWrongChecksumsAndLengths() {
        assertThat(Isbn.toIsbn13("9780441172710")).isNull();
        assertThat(Isbn.toIsbn13("0441172718")).isNull();
        assertThat(Isbn.toIsbn13("12345")).isNull();
        assertThat(Isbn.toIsbn13(null)).isNull();
    }
}
