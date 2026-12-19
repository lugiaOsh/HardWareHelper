package tw.edu.niu.hardwarehelper;

import com.google.gson.Gson;
import org.junit.Test;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import tw.edu.niu.hardwarehelper.models.Item;

import static org.junit.Assert.*;

public class AtlasSearchTest {
    @Test public void numbersOnAllSixChipImagesFindTheRightCatalogEntry() throws Exception {
        Item[] catalog;
        try (Reader reader = Files.newBufferedReader(Paths.get("src/main/assets/data.json"))) {
            catalog = new Gson().fromJson(reader, Item[].class);
        }
        for (String suffix : new String[]{"00", "02", "04", "08", "32", "86"}) {
            AtlasSearch search = new AtlasSearch("74" + suffix);
            List<String> results = new ArrayList<>();
            for (Item item : catalog) {
                if (search.matches(item)) results.add(item.name);
            }
            assertEquals(Collections.singletonList("74LS" + suffix), results);
        }
    }

    @Test public void numericAndOriginalNamesWorkWithOtherKeywords() {
        Item item = new Item();
        item.name = "74LS00";
        item.title = "四 NAND 閘";
        assertTrue(new AtlasSearch("  7400   nand ").matches(item));
        assertTrue(new AtlasSearch("74ls00").matches(item));
        assertFalse(new AtlasSearch("7400 XOR").matches(item));
        assertEquals("74LS00", item.name);
    }

    @Test public void otherNamesAndEmptySearchKeepTheirOriginalBehavior() {
        Item item = new Item();
        item.name = "HC-SR501";
        item.keyword = "人體感測";
        assertTrue(new AtlasSearch("hc-sr501 人體").matches(item));
        assertTrue(new AtlasSearch("  ").matches(item));
        assertFalse(new AtlasSearch("7400").matches(item));
    }
}
