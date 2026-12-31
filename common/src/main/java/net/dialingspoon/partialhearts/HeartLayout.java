package net.dialingspoon.partialhearts;

/** Values in vanilla health points, with two points per heart. */
public record HeartLayout(float maxHealth, float health, float displayHealth, float absorption) {
    public static final int ROW_CAPACITY = 20;

    public static HeartLayout singleRow(float maxHealth, float health, float displayHealth,
                                        float maxAbsorption, float absorption) {
        // Some effects grant absorption above the reported attribute limit.
        float absorptionLimit = Math.max(maxAbsorption, absorption);
        return new HeartLayout(Math.min(maxHealth, ROW_CAPACITY), scale(health, maxHealth),
                scale(displayHealth, maxHealth), scale(absorption, absorptionLimit));
    }

    private static float scale(float value, float maximum) {
        float points = Math.max(0.0F, Math.min(value, maximum));
        return maximum > ROW_CAPACITY ? (float) (points * (double) ROW_CAPACITY / maximum) : points;
    }
}
