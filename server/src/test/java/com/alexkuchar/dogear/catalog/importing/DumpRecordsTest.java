package com.alexkuchar.dogear.catalog.importing;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DumpRecordsTest {

    private static final String WORK_LINE = "/type/work\t/works/OL10000132W\t3\t2024-07-18T11:14:50.369368\t"
            + "{\"title\": \"al-Nass wa-al-rasas\", \"subjects\": [\"Copts\", \"Islam and politics\"], "
            + "\"key\": \"/works/OL10000132W\", \"authors\": [{\"type\": {\"key\": \"/type/author_role\"}, "
            + "\"author\": {\"key\": \"/authors/OL3965113A\"}}, {\"type\": \"/type/author_role\", "
            + "\"author\": {\"key\": \"/authors/OL1A\"}}], \"type\": {\"key\": \"/type/work\"}, "
            + "\"covers\": [3140066, -1], \"first_publish_date\": \"March 1965\", "
            + "\"description\": {\"type\": \"/type/text\", \"value\": \"Islamic fundamentalism; Egypt.\"}, "
            + "\"latest_revision\": 3, \"revision\": 3}";

    private static final String EDITION_LINE = "/type/edition\t/books/OL10000383M\t4\t2025-12-18T10:59:12.523289\t"
            + "{\"title\": \"Regional Development Agencies Bill\", \"authors\": [{\"key\": \"/authors/OL46053A\"}], "
            + "\"publish_date\": \"November 21, 1998\", \"publishers\": [\"Stationery Office Books\"], "
            + "\"physical_format\": \"Paperback\", \"isbn_10\": [\"0108361551\"], "
            + "\"languages\": [{\"key\": \"/languages/eng\"}], \"key\": \"/books/OL10000383M\", "
            + "\"number_of_pages\": 52, \"works\": [{\"key\": \"/works/OL14903245W\"}], \"revision\": 4}";

    private static final String AUTHOR_LINE = "/type/author\t/authors/OL10000228A\t1\t2021-12-26T21:42:13.982192\t"
            + "{\"type\": {\"key\": \"/type/author\"}, \"name\": \"Federick Merk\", \"key\": \"/authors/OL10000228A\", "
            + "\"bio\": \"Historian.\", \"birth_date\": \"1887\", \"death_date\": \"1977\", \"revision\": 1}";

    private static final String REDIRECT_LINE = "/type/redirect\t/authors/OL10001203A\t2\t2024-12-29T21:16:06.507965\t"
            + "{\"key\": \"/authors/OL10001203A\", \"type\": {\"key\": \"/type/redirect\"}, "
            + "\"location\": \"/authors/OL10001201A\", \"latest_revision\": 2, \"revision\": 2}";

    @Test
    void readsTheKeyFromTheSecondColumn() {
        assertThat(DumpRecords.key(WORK_LINE)).isEqualTo("/works/OL10000132W");
        assertThat(DumpRecords.key("garbage")).isNull();
    }

    @Test
    void parsesAWork() {
        var work = DumpRecords.work(WORK_LINE);

        assertThat(work.key()).isEqualTo("/works/OL10000132W");
        assertThat(work.title()).isEqualTo("al-Nass wa-al-rasas");
        assertThat(work.description()).isEqualTo("Islamic fundamentalism; Egypt.");
        assertThat(work.subjects()).containsExactly("Copts", "Islam and politics");
        assertThat(work.coverIds()).containsExactly(3140066L);
        assertThat(work.authorKeys()).containsExactly("/authors/OL3965113A", "/authors/OL1A");
        assertThat(work.firstPublishYear()).isEqualTo(1965);
    }

    @Test
    void acceptsAPlainStringDescriptionAndMissingFields() {
        var work = DumpRecords.work("/type/work\t/works/OL1W\t1\t2020-01-01T00:00:00\t"
                + "{\"title\": \"Dune\", \"description\": \"Spice.\", \"key\": \"/works/OL1W\"}");

        assertThat(work.description()).isEqualTo("Spice.");
        assertThat(work.subjects()).isEmpty();
        assertThat(work.coverIds()).isEmpty();
        assertThat(work.authorKeys()).isEmpty();
        assertThat(work.firstPublishYear()).isNull();
    }

    @Test
    void parsesAnEditionAndConvertsItsIsbn10() {
        var edition = DumpRecords.edition(EDITION_LINE);

        assertThat(edition.key()).isEqualTo("/books/OL10000383M");
        assertThat(edition.workKeys()).containsExactly("/works/OL14903245W");
        assertThat(edition.isbn13()).isEqualTo("9780108361555");
        assertThat(edition.publisher()).isEqualTo("Stationery Office Books");
        assertThat(edition.language()).isEqualTo("eng");
        assertThat(edition.publishDate()).isEqualTo("November 21, 1998");
        assertThat(edition.publishYear()).isEqualTo(1998);
        assertThat(edition.pageCount()).isEqualTo(52);
    }

    @Test
    void keepsEveryValidIsbnOfAnEditionOnceIsbn13sFirst() {
        var edition = DumpRecords.edition("/type/edition\t/books/OL24874305M\t31\t2023-02-16T04:48:33.703358\t"
                + "{\"isbn_10\": [\"067003262X\", \"0670875279\", \"0000000000X\"], "
                + "\"isbn_13\": [\"9780670875276\", \"9780670032625\"], \"key\": \"/books/OL24874305M\"}");

        assertThat(edition.isbns()).containsExactly("9780670875276", "9780670032624");
        assertThat(edition.isbn13()).isEqualTo("9780670875276");
    }

    @Test
    void findsTheWorksAnEditionLineReferencesWithoutParsingIt() {
        assertThat(DumpRecords.referencedWorks(EDITION_LINE)).containsExactly("/works/OL14903245W");
        assertThat(DumpRecords.referencedWorks("/type/edition\t/books/OL1M\t1\t2020\t{\"title\": \"x\"}")).isEmpty();
    }

    @Test
    void findsReferencedWorksWhateverTheJsonSpacing() {
        var compact = "/type/edition\t/books/OL1M\t1\t2020\t{\"works\":[{\"key\":\"/works/OL7W\"},{\"key\":\"/works/OL9W\"}]}";

        assertThat(DumpRecords.referencedWorks(compact)).containsExactly("/works/OL7W", "/works/OL9W");
    }

    @Test
    void parsesAnAuthor() {
        var author = DumpRecords.author(AUTHOR_LINE);

        assertThat(author.key()).isEqualTo("/authors/OL10000228A");
        assertThat(author.name()).isEqualTo("Federick Merk");
        assertThat(author.bio()).isEqualTo("Historian.");
        assertThat(author.birthDate()).isEqualTo("1887");
        assertThat(author.deathDate()).isEqualTo("1977");
    }

    @Test
    void parsesARedirect() {
        assertThat(DumpRecords.redirect(REDIRECT_LINE))
                .isEqualTo(new Redirect("/authors/OL10001203A", "/authors/OL10001201A"));
        assertThat(DumpRecords.redirect(WORK_LINE)).isNull();
    }
}
