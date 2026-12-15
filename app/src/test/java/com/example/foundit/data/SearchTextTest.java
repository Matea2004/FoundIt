package com.example.foundit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SearchTextTest {

    private static boolean finds(String stored, String query) {
        return SearchText.fold(stored).contains(SearchText.fold(query));
    }

    @Test
    public void cyrillicBecomesPlainLatin() {
        assertEquals("klucevi od avtomobil", SearchText.fold("Клучеви од автомобил"));
        assertEquals("crn paricnik", SearchText.fold("Црн паричник"));
        assertEquals("zenska canta", SearchText.fold("Женска чанта"));
    }

    @Test
    public void latinSpellingsOfTheSameLetterAreEqual() {
        String expected = "klucevi";
        assertEquals(expected, SearchText.fold("ključevi"));
        assertEquals(expected, SearchText.fold("kluchevi"));
        assertEquals(expected, SearchText.fold("KLUCEVI"));
        assertEquals("zenska", SearchText.fold("zhenska"));
        assertEquals("sal", SearchText.fold("šal"));
    }

    @Test
    public void macedonianSpecialLetters() {
        assertEquals("gorce", SearchText.fold("Ѓорче"));
        assertEquals("kesa", SearchText.fold("ќеса"));
        assertEquals("kesa", SearchText.fold("kjesa"));
        assertEquals("lubov", SearchText.fold("љубов"));
        assertEquals("lubov", SearchText.fold("ljubov"));
        assertEquals("dzeb", SearchText.fold("џеб"));
        assertEquals("dzeb", SearchText.fold("djeb"));
    }

    @Test
    public void searchWorksAcrossScripts() {
        assertTrue(finds("Изгубени клучеви од автомобил", "klucevi"));
        assertTrue(finds("Najden crn kožen paričnik", "паричник"));
        assertTrue(finds("Кај влезот на ФЕИТ", "feit"));
        assertTrue(finds("Gradski park", "ГРАДСКИ"));
        assertTrue(finds("Безжични слушалки", "Слушалки"));
    }

    @Test
    public void emptyAndNullAreEmpty() {
        assertEquals("", SearchText.fold(null));
        assertEquals("", SearchText.fold(""));
    }
}
