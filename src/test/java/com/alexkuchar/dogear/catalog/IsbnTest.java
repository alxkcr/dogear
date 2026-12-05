package com.alexkuchar.dogear.catalog;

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

    @Test
    void acceptsSpacesAndALowercaseCheckCharacter() {
        assertThat(Isbn.toIsbn13(" 978 0 441 17271 9 ")).isEqualTo("9780441172719");
        assertThat(Isbn.toIsbn13("0-10-836528-x")).isEqualTo("9780108365287");
    }

    @Test
    void keepsAnIsbn13WithTheBookland979Prefix() {
        assertThat(Isbn.toIsbn13("979-10-90636-07-1")).isEqualTo("9791090636071");
    }

    @Test
    void rejectsMalformedInput() {
        assertThat(Isbn.toIsbn13("")).isNull();
        assertThat(Isbn.toIsbn13("04411X2717")).isNull();
        assertThat(Isbn.toIsbn13("978044117271X")).isNull();
        assertThat(Isbn.toIsbn13("978-0-441-1727a-9")).isNull();
        assertThat(Isbn.toIsbn13("0441172717.")).isNull();
        assertThat(Isbn.toIsbn13("97804411727190")).isNull();
    }

    @Test
    void rejectsAnIsbn13WhosePrefixIsNotBookland() {
        assertThat(Isbn.toIsbn13("1234567890128")).isNull();
    }
}
