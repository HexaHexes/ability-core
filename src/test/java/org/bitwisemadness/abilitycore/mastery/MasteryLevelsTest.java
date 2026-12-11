//? if !fabric {
package org.bitwisemadness.abilitycore.mastery;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * The datapack level table (REQ-CORE-12): parse validation (fail to the
 * formula), the exactly-one install rule (conflicts never pick
 * silently), and the table's level reads - authoritative over the
 * config formula while installed, degenerate inputs reading as 0.
 */
class MasteryLevelsTest {

    // keys shaped as vanilla produces them: mastery/ and .json stripped
    private static final ResourceLocation ONE =
            //? if 1.21.1 {
            ResourceLocation.fromNamespaceAndPath("pack_a", "levels");
            //?} elif 1.20.1 {
            /*
            new ResourceLocation("pack_a", "levels");
            */
            //?}
    private static final ResourceLocation TWO =
            //? if 1.21.1 {
            ResourceLocation.fromNamespaceAndPath("pack_b", "levels");
            //?} elif 1.20.1 {
            /*
            new ResourceLocation("pack_b", "levels");
            */
            //?}

    @AfterEach
    void isolate() {
        MasteryLevels.installForTests(null);
    }

    private static double[] parse(String json) {
        return MasteryLevels.parseLevels(JsonParser.parseString(json));
    }

    @Test
    void parsesAnAscendingTable() {
        assertArrayEquals(new double[] {100.0, 250.0, 450.0},
                parse("{ \"levels\": [100, 250, 450] }"));
    }

    @Test
    void rejectsBadTablesLoudly() {
        assertThrows(IllegalArgumentException.class, () -> parse("{}"),
                "missing levels array");
        assertThrows(IllegalArgumentException.class, () -> parse("{ \"levels\": [] }"),
                "empty means use the formula instead");
        assertThrows(IllegalArgumentException.class,
                () -> parse("{ \"levels\": [100, 50] }"), "must strictly ascend");
        assertThrows(IllegalArgumentException.class,
                () -> parse("{ \"levels\": [100, 100] }"), "no duplicates");
        assertThrows(IllegalArgumentException.class,
                () -> parse("{ \"levels\": [-5] }"), "no negatives");
        assertThrows(IllegalArgumentException.class,
                () -> parse("{ \"levels\": [\"lots\"] }"), "numbers only");
        assertThrows(com.google.gson.JsonSyntaxException.class,
                () -> parse("{ \"levels\": [100, 250, 450]"), "not even JSON");
    }

    @Test
    void applyTablesFollowsTheExactlyOneRule() {
        assertFalse(MasteryLevels.hasTable(), "starts on the formula");

        MasteryLevels.applyTables(new LinkedHashMap<>());
        assertFalse(MasteryLevels.hasTable(), "zero tables = formula");

        MasteryLevels.applyTables(Map.of(ONE, new double[] {100.0, 250.0}));
        assertTrue(MasteryLevels.hasTable(), "one table wins");

        MasteryLevels.applyTables(Map.of(ONE, new double[] {100.0},
                TWO, new double[] {50.0}));
        assertFalse(MasteryLevels.hasTable(),
                "a conflict never picks silently - back to the formula");
    }

    @Test
    void tableLevelsAreAuthoritative() {
        MasteryLevels.installForTests(new double[] {100.0, 250.0});
        assertTrue(MasteryLevels.hasTable());
        assertEquals(0, MasteryLevels.level(0.0));
        assertEquals(0, MasteryLevels.level(99.0));
        assertEquals(1, MasteryLevels.level(100.0));
        assertEquals(1, MasteryLevels.level(249.0));
        assertEquals(2, MasteryLevels.level(250.0));
        assertEquals(2, MasteryLevels.level(1_000_000.0),
                "past the table the level pins at its length - the table owns the cap");
        assertEquals(0, MasteryLevels.level(Double.NaN), "degenerate reads as 0");
    }

    @Test
    void withoutATableTheConfigFormulaAnswers() {
        MasteryLevels.installForTests(null);
        assertFalse(MasteryLevels.hasTable());
        assertEquals(0, MasteryLevels.level(0.0));
        // config fallback with no loaded config: base 100, growth 1.15 -
        // one full base step is always one level
        assertEquals(1, MasteryLevels.level(100.0));
        assertTrue(MasteryLevels.level(10_000.0) > 1, "the formula keeps leveling");
    }

    @Test
    void tableProgressRunsBetweenTheThresholds() {
        MasteryLevels.installForTests(new double[] {100.0, 250.0});
        assertEquals(0.0, MasteryLevels.progress(-1.0), 1e-9, "degenerate reads as empty");
        assertEquals(0.5, MasteryLevels.progress(50.0), 1e-9, "halfway to the first step");
        assertEquals(0.0, MasteryLevels.progress(100.0), 1e-9,
                "exactly at a level the next step starts empty");
        assertEquals(100.0 / 150.0, MasteryLevels.progress(200.0), 1e-9,
                "inside level 1: (200 - 100) / (250 - 100)");
        assertEquals(1.0, MasteryLevels.progress(250.0), 1e-9,
                "at the table's length the bar pins full - the table owns the cap");
        assertEquals(1.0, MasteryLevels.progress(1_000_000.0), 1e-9);
        assertEquals(0.0, MasteryLevels.progress(Double.NaN), 1e-9);
    }

    @Test
    void formulaProgressAnswersWithoutATable() {
        MasteryLevels.installForTests(null);
        assertEquals(0.0, MasteryLevels.progress(0.0), 1e-9);
        assertEquals(0.5, MasteryLevels.progress(50.0), 1e-9,
                "level 0's step is the base (100 with no loaded config)");
        assertEquals(0.0, MasteryLevels.progress(100.0), 1e-9,
                "the level-1 step starts empty");
        double inRange = MasteryLevels.progress(5_000.0);
        assertTrue(inRange >= 0.0 && inRange <= 1.0,
                "the formula path stays in range, got " + inRange);
        double vast = MasteryLevels.progress(1.0e12);
        assertTrue(vast >= 0.0 && vast < 1.0,
                "the unbounded formula fill never pins at 1.0, got " + vast);
    }

    @Test
    void xpForLevelPricesFromTheTableThenTheFormula() {
        // the admin command's conversion (owner's brief): the table owns
        // the price while installed, the last threshold caps it past the
        // data (matching the level read), and the formula answers after
        assertEquals(0.0, MasteryLevels.xpForLevel(0), 1e-9,
                "level 0 prices at 0");
        MasteryLevels.installForTests(new double[] {100.0, 250.0, 450.0});
        assertEquals(100.0, MasteryLevels.xpForLevel(1), 1e-9,
                "the table's first threshold");
        assertEquals(250.0, MasteryLevels.xpForLevel(2), 1e-9);
        assertEquals(450.0, MasteryLevels.xpForLevel(3), 1e-9);
        assertEquals(450.0, MasteryLevels.xpForLevel(99),
                "past the data the last threshold caps it, like the level read");
        assertEquals(3, MasteryLevels.level(MasteryLevels.xpForLevel(3)),
                "table round trip");

        MasteryLevels.installForTests(null);
        double xp = MasteryLevels.xpForLevel(5);
        assertEquals(5, MasteryLevels.level(xp), "formula round trip");
        assertEquals(0.0, MasteryLevels.xpForLevel(-1), 1e-9,
                "degenerate levels price at 0");
    }
}
//?}
