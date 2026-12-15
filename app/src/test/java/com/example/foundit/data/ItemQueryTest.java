package com.example.foundit.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.foundit.model.ItemFilter;

import org.junit.Test;

import java.util.Arrays;
import java.util.TimeZone;

public class ItemQueryTest {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final long NOW = 1_797_000_000_000L;

    @Test
    public void noTypeAndNoFilterSelectsEverything() {
        ItemQuery q = ItemQuery.build(null, ItemFilter.NONE, NOW, UTC);
        assertNull(q.selection);
        assertNull(q.args);
    }

    @Test
    public void typeOnly() {
        ItemQuery q = ItemQuery.build("LOST", ItemFilter.NONE, NOW, UTC);
        assertEquals("type = ?", q.selection);
        assertArrayEquals(new String[]{"LOST"}, q.args);
    }

    @Test
    public void searchUsesTheFoldedSearchColumn() {
        ItemQuery q = ItemQuery.build(null, ItemFilter.NONE.withQuery("Парк"), NOW, UTC);
        assertEquals("search_text LIKE ? ESCAPE '\\'", q.selection);
        assertArrayEquals(new String[]{"%park%"}, q.args);
    }

    @Test
    public void latinAndCyrillicQueriesGiveTheSamePattern() {
        String latin = ItemQuery.build(null, ItemFilter.NONE.withQuery("ključevi"), NOW, UTC).args[0];
        String cyrillic = ItemQuery.build(null, ItemFilter.NONE.withQuery("клучеви"), NOW, UTC).args[0];
        assertEquals(cyrillic, latin);
    }

    @Test
    public void userInputNeverEntersTheSql() {
        String nasty = "x'); DROP TABLE items; --";
        ItemQuery q = ItemQuery.build("FOUND", ItemFilter.NONE.withQuery(nasty)
                .withCategories(Arrays.asList(nasty)), NOW, UTC);
        assertFalse(q.selection.contains("DROP"));
        assertTrue(Arrays.asList(q.args).contains(nasty));
    }

    @Test
    public void likeWildcardsInSearchTextMatchLiterally() {
        assertEquals("50\\% off\\_now\\\\", ItemQuery.escapeLike("50% off_now\\"));
    }

    @Test
    public void categoriesBecomeOnePlaceholderEach() {
        ItemQuery q = ItemQuery.build(null,
                ItemFilter.NONE.withCategories(Arrays.asList("Bags", "Keys", "Phones")), NOW, UTC);
        assertEquals("category IN (?, ?, ?)", q.selection);
        assertArrayEquals(new String[]{"Bags", "Keys", "Phones"}, q.args);
    }

    @Test
    public void everythingCombinedInOrder() {
        ItemFilter filter = ItemFilter.NONE.withQuery("red")
                .withCategories(Arrays.asList("Bags"))
                .withDateRange(ItemFilter.DateRange.TODAY);
        ItemQuery q = ItemQuery.build("LOST", filter, NOW, UTC);
        long[] day = filter.dateBounds(NOW, UTC);

        assertEquals("type = ? AND search_text LIKE ? ESCAPE '\\' AND category IN (?) AND date BETWEEN ? AND ?",
                q.selection);
        assertEquals(1 + 1 + 1 + 2, q.args.length);
        assertEquals("LOST", q.args[0]);
        assertEquals("%red%", q.args[1]);
        assertEquals("Bags", q.args[2]);
        assertEquals(String.valueOf(day[0]), q.args[3]);
        assertEquals(String.valueOf(day[1]), q.args[4]);
    }
}
