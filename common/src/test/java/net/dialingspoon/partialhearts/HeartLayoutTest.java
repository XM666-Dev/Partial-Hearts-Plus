package net.dialingspoon.partialhearts;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeartLayoutTest {
    @Test
    void preservesShortRowsAndFractionalPoints() {
        assertEquals(new HeartLayout(13, 6.25F, 9.5F, 3.25F),
                HeartLayout.singleRow(13, 6.25F, 9.5F, 8, 3.25F));
        assertEquals(new HeartLayout(20, 19.75F, 20, 20),
                HeartLayout.singleRow(20, 19.75F, 20, 20, 20));
    }

    @Test
    void scalesHealthAndBlinkingHealthIndependentlyOfAbsorption() {
        assertEquals(new HeartLayout(20, 9.25F, 12.5F, 3.5F),
                HeartLayout.singleRow(40, 18.5F, 25, 4, 3.5F));
        assertEquals(new HeartLayout(20, 9.25F, 12.5F, 5.25F),
                HeartLayout.singleRow(40, 18.5F, 25, 80, 21));
    }

    @Test
    void scalesAbsorptionEvenWhenHealthDoesNotFillARow() {
        assertEquals(new HeartLayout(10, 5, 10, 8.5F),
                HeartLayout.singleRow(10, 5, 10, 40, 17));
    }

    @Test
    void capsOverflowsAndHandlesMissingAbsorptionCapacity() {
        assertEquals(new HeartLayout(20, 20, 20, 20),
                HeartLayout.singleRow(30, 30, 60, 0, 60));
        assertEquals(new HeartLayout(20, 0, 0, 0),
                HeartLayout.singleRow(100, 0, 0, 0, 0));
    }

    @Test
    void keepsTheLastPixelOfVerySmallPositiveValues() {
        int[] order = new int[81];
        for (int i = 0; i < 34; i++) order[i] = i + 1;
        HeartLayout layout = HeartLayout.singleRow(1024, 1, 1, 512, 0.5F);
        for (float value : new float[]{layout.health(), layout.absorption()}) {
            float[] mask = PatternManager.createMask(value, order, true);
            assertEquals(1, mask[32]);
            assertEquals(0, mask[33]);
            assertEquals(1, PatternManager.createMask(value, order, false)[33]);
        }
    }

    @Test
    void oldConfigsDefaultToVanillaRows() {
        Gson gson = new Gson();
        var old = gson.fromJson("{\"patterns\":{},\"selectedPattern\":\"random\"}", PatternManager.PatternsConfig.class);
        assertFalse(old.singleRowHealth());
        assertNull(old.hueShiftMultiplier());
        var enabled = new PatternManager.PatternsConfig(old.patterns(), old.selectedPattern(), true, -2.5);
        assertEquals(enabled, gson.fromJson(gson.toJson(enabled), PatternManager.PatternsConfig.class));
    }

    @Test
    void shiftsHueOnlyForExtraMaximumHealth() {
        assertEquals(15.0F / 360, PatternManager.getHueShift(40));
        assertEquals(0.0F, PatternManager.getHueShift(15, 3));
        assertEquals(0.0F, PatternManager.getHueShift(20, 3));
        assertEquals(1.0F / 240, PatternManager.getHueShift(20.5F, 3));
        assertEquals(1.0F / 6, PatternManager.getHueShift(40, 3));
        assertEquals(1.0F / 6, PatternManager.getHueShift(160, 3));
        assertEquals(-1.0F / 6, PatternManager.getHueShift(40, -3));
        assertEquals(0.0F, PatternManager.getHueShift(40, 0));
    }
}
