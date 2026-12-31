package net.dialingspoon.partialhearts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import terrails.colorfulhearts.CColorfulHearts;

import java.io.*;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import static net.dialingspoon.partialhearts.PlatformSpecific.isModLoaded;

public class PatternManager {
    public static final String ORIGINAL_PATTERN = "original";
    public static final String RANDOM_PATTERN = "random";
    private static final double DEFAULT_HUE_SHIFT_MULTIPLIER = 0.75;
    private static final float[] FULL_HEART_MASK = new float[81];
    private static String selectedPatternName = ORIGINAL_PATTERN;
    private static boolean singleRowHealth;
    private static double hueShiftMultiplier = DEFAULT_HUE_SHIFT_MULTIPLIER;
    private static int[] selectedPattern;
    private static int[] usedPixels;
    public static float displayHealthFloat = -1;
    public static float health = -1;
    public static float hueShift;

    public static int[] getUsedPixels() {
        return usedPixels.clone();
    }

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public static String getSelectedPatternName() {
        return selectedPatternName;
    }

    public static void setSelectedPattern(int[] selectedPattern) {
        PatternManager.selectedPattern = selectedPattern;
    }

    public static boolean isSingleRowHealth() {
        return singleRowHealth;
    }

    public static float getHueShift(float maxHealth) {
        return getHueShift(maxHealth, hueShiftMultiplier);
    }

    static float getHueShift(float maxHealth, double multiplier) {
        double extraHealth = Math.max(0.0, maxHealth - HeartLayout.ROW_CAPACITY);
        double degrees = extraHealth * multiplier;
        return Double.isFinite(degrees) ? (float) ((degrees % 360.0) / 360.0) : 0.0F;
    }

    public static void savePatterns(Map<String, int[]> patterns, String selectedName, boolean singleRowHealth) {
        try {
            selectedPatternName = selectedName;
            selectedPattern = patterns.get(selectedName);
            PatternManager.singleRowHealth = singleRowHealth;

            File configFile = new File(Minecraft.getInstance().gameDirectory, "config/partialhearts.json");
            configFile.getParentFile().mkdirs();
            configFile.createNewFile();

            Map<String, int[]> savePatterns = new HashMap<>(patterns);
            savePatterns.remove(ORIGINAL_PATTERN);
            savePatterns.remove(RANDOM_PATTERN);

            PatternsConfig value = new PatternsConfig(savePatterns, selectedPatternName, singleRowHealth, hueShiftMultiplier);

            try (Writer writer = new FileWriter(configFile)) {
                GSON.toJson(value, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static Map<String, int[]> loadPatterns() {
        File configFile = new File(Minecraft.getInstance().gameDirectory, "config/partialhearts.json");
        Map<String, int[]> patterns = new HashMap<>();
        patterns.put(ORIGINAL_PATTERN, createOriginalPattern());
        patterns.put(RANDOM_PATTERN, createRandomPattern());
        selectedPatternName = ORIGINAL_PATTERN;
        singleRowHealth = false;
        hueShiftMultiplier = DEFAULT_HUE_SHIFT_MULTIPLIER;

        if (configFile.exists()) {
            try (Reader reader = new FileReader(configFile)) {
                PatternsConfig loadedConfig = GSON.fromJson(reader, PatternsConfig.class);
                if (loadedConfig != null) {
                    if (loadedConfig.patterns != null) patterns.putAll(loadedConfig.patterns);
                    if (patterns.containsKey(loadedConfig.selectedPattern)) selectedPatternName = loadedConfig.selectedPattern;
                    singleRowHealth = loadedConfig.singleRowHealth;
                    if (loadedConfig.hueShiftMultiplier != null && Double.isFinite(loadedConfig.hueShiftMultiplier)) {
                        hueShiftMultiplier = loadedConfig.hueShiftMultiplier;
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        selectedPattern = patterns.get(selectedPatternName);

        return patterns;
    }

    public static int[] createOriginalPattern() {
        int[] resultArray = getUsedPixels();

        int value = 1;
        for (int col = 8; col >= 0; col--) {
            for (int row = 0; row < 9; row++) {
                int index = row * 9 + col;
                if (resultArray[index] == -1) {
                    resultArray[index] = value++;
                }
            }
        }

        return resultArray;
    }


    public static int[] createRandomPattern() {
        int[] resultArray = getUsedPixels();

        long visibleCount = Arrays.stream(resultArray)
                .filter(value -> value == -1)
                .count();

        List<Integer> randomValues = new ArrayList<>();
        for (int i = 1; i <= visibleCount; i++) {
            randomValues.add(i);
        }
        Collections.shuffle(randomValues);

        int randomIndex = 0;
        for (int col = 8; col >= 0; col--) {
            for (int row = 0; row < 9; row++) {
                int index = row * 9 + col;
                if (resultArray[index] == -1) {
                    resultArray[index] = randomValues.get(randomIndex++);
                }
            }
        }

        return resultArray;
    }

    public static boolean hasHeartEffect() {
        return health != -1 || hueShift != 0;
    }

    public static Supplier<ShaderInstance> takeHeartShader(float u0, float u1, float v0, float v1) {
        return takeHeartShader(false, u0, u1, v0, v1);
    }

    public static Supplier<ShaderInstance> takeHeartShader(boolean color, float u0, float u1, float v0, float v1) {
        float maskedHealth = health;
        float hueOffset = hueShift;
        health = -1;
        hueShift = 0;

        return () -> {
            ShaderInstance shader = color ? PartialHearts.COLOR_SHADER : PartialHearts.SHADER;

            shader.safeGetUniform("UVStart").set(u0, v0);
            shader.safeGetUniform("UVEnd").set(u1, v1);

            shader.safeGetUniform("Mask").set(maskedHealth == -1 ? FULL_HEART_MASK : createMask(maskedHealth));
            if (!color) shader.safeGetUniform("HueShift").set(hueOffset);
            return shader;
        };
    }

    public static float[] createMask(float health) {
        return createMask(health, selectedPattern, singleRowHealth);
    }

    static float[] createMask(float health, int[] pixelOrder, boolean keepLastPixel) {
        float[] mask = new float[81];

        int usedIndicesCount = Arrays.stream(pixelOrder)
                .max()
                .getAsInt();

        double lastHeartFraction = 1 - (health % 2) / 2.0;
        lastHeartFraction = lastHeartFraction == 1 ? 0 : lastHeartFraction;
        int fullPixelsToRemove = (int) Math.ceil(lastHeartFraction * (usedIndicesCount + 1));
        // A large maximum can compress the entire remaining bar below one visible pixel.
        if (keepLastPixel && health > 0 && health < 2) {
            fullPixelsToRemove = Math.min(fullPixelsToRemove, usedIndicesCount);
        }

        for (int i = 0; i < pixelOrder.length; i++) {
            if (pixelOrder[i] < fullPixelsToRemove && pixelOrder[i] != 0) {
                mask[i] = 1;
            }
        }
        return mask;
    }

    public static void onResourceManagerReload(ResourceManager resourceManager) {
        ResourceLocation original;
        int[] xPositions;
        int[] yPositions;

        if (isModLoaded("colorfulhearts")) {
            original = CColorfulHearts.HEALTH_ICONS_LOCATION;

            xPositions = new int[]{0, 18, 36, 54};
            yPositions = new int[]{0, 9, 18, 36, 45, 54};
        } else {
            original = new ResourceLocation("textures/gui/icons.png");

            xPositions = Arrays.stream(Gui.HeartType.values())
                    .filter(heartType -> heartType != Gui.HeartType.CONTAINER)
                    .flatMapToInt(type -> IntStream.of(
                            type.getX(false, false),
                            type.getX(false, true),
                            type.getX(true, false),
                            type.getX(true, true)
                    ))
                    .toArray();
            yPositions = new int[]{0, 45};
        }

        NativeImage image;
        try {
            Resource resource = resourceManager.getResourceOrThrow(original);
            InputStream inputStream = resource.open();
            image = NativeImage.read(inputStream);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        NativeImage cellImage = new NativeImage(9, 9, true);
        int[] usedArray = new int[81];
        Arrays.fill(usedArray, 0);

        for (int x : xPositions) {
            for (int y : yPositions) {
                image.copyRect(cellImage, x, y, 0, 0, 9, 9, false, false);

                for (int i = 0; i < 81; i++) {
                    int pixel = cellImage.getPixelRGBA(i % 9, i / 9);
                    if ((pixel >>> 24) != 0) usedArray[i] = -1;
                }
            }
        }
        usedPixels = usedArray;

        cellImage.close();
        image.close();

        loadPatterns();
    }

    public record PatternsConfig(Map<String, int[]> patterns, String selectedPattern, boolean singleRowHealth,
                                 Double hueShiftMultiplier) {
        public PatternsConfig {
            if (patterns != null) patterns = Map.copyOf(patterns);
        }
    }
}

