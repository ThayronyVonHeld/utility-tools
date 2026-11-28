package com.sgr.utilitytools_v1.phonescontacts;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContactFilterTest {

    private final PhonesContacts joao = new PhonesContacts("João da Silva", "(21) 2222-3333", "Rio de Janeiro");

    @Test
    void emptyQueryMatchesEverything() {
        assertTrue(ContactFilter.matches(joao, ""));
        assertTrue(ContactFilter.matches(joao, null));
    }

    @Test
    void ignoresAccentsAndCase() {
        assertTrue(ContactFilter.matches(joao, "joao"));
        assertTrue(ContactFilter.matches(joao, "SILVA"));
    }

    @Test
    void matchesPartialPhoneDigits() {
        assertTrue(ContactFilter.matches(joao, "2222"));
        assertTrue(ContactFilter.matches(joao, "(21) 2222"));
    }

    @Test
    void textQueryDoesNotMatchEverythingThroughPhone() {
        assertFalse(ContactFilter.matches(joao, "maria"));
    }
}
