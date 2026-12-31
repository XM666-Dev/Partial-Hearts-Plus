package net.dialingspoon.partialhearts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dialingspoon.partialhearts.HeartLayout;
import net.dialingspoon.partialhearts.PatternManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow public abstract int getGuiTicks();
    @Shadow @Nullable private Player getCameraPlayer() { throw new AssertionError(); }
    @Unique
    private HeartLayout partialhearts$layout;
    @Unique
    private float partialhearts$hueShift;
    @Unique
    private boolean partialhearts$first = true;
    @Unique
    private boolean partialhearts$absorptionFirst = true;
    @Unique
    private boolean partialhearts$blinkingCalled = false;

    @ModifyExpressionValue(method = "renderPlayerHealth", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I", ordinal = 2))
    private int partialhearts$healthRows(int rows) {
        Player player = getCameraPlayer();
        if (!PatternManager.isSingleRowHealth() || player == null) return rows;
        return player.getAbsorptionAmount() > 0 ? 2 : 1;
    }

    @WrapMethod(method = "renderHearts")
    private void partialhearts$renderRows(GuiGraphics graphics, Player player, int x, int y, int spacing,
                                         int regen, float maxHealth, int health, int displayHealth, int absorption,
                                         boolean blinking, Operation<Void> original) {
        partialhearts$hueShift = PatternManager.getHueShift(player.getMaxHealth());
        float previous = PatternManager.displayHealthFloat >= 0 ? PatternManager.displayHealthFloat : displayHealth;
        if (!PatternManager.isSingleRowHealth()) {
            partialhearts$layout = new HeartLayout(maxHealth, player.getHealth(), previous, player.getAbsorptionAmount());
            original.call(graphics, player, x, y, spacing, regen, maxHealth, health, displayHealth, absorption, blinking);
            return;
        }

        MobEffectInstance absorptionEffect = player.getEffect(MobEffects.ABSORPTION);
        float maxAbsorption = absorptionEffect == null ? 0 : 4.0F * (absorptionEffect.getAmplifier() + 1);
        HeartLayout layout = HeartLayout.singleRow(player.getMaxHealth(), player.getHealth(), previous,
                maxAbsorption, player.getAbsorptionAmount());
        partialhearts$layout = layout;
        if (regen >= 0) {
            regen = getGuiTicks() % Mth.ceil(layout.maxHealth() + 5.0F);
        }

        // Vanilla appends absorption to the last health row. Start a separate pass if it has spare slots.
        int gold = Mth.ceil(layout.absorption());
        if (gold > 0 && layout.maxHealth() < HeartLayout.ROW_CAPACITY) {
            original.call(graphics, player, x, y - spacing, spacing, -1, 0.0F, 0, 0, gold, blinking);
            gold = 0;
        }
        original.call(graphics, player, x, y, spacing, regen, layout.maxHealth(), Mth.ceil(layout.health()),
                Mth.ceil(layout.displayHealth()), gold, blinking);
    }

    @WrapOperation(method = "renderHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderHeart(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Gui$HeartType;IIIZZ)V", ordinal = 1))
    private void prepareAbsorptionMask(Gui instance, GuiGraphics guiGraphics, Gui.HeartType heartType, int heartX, int heartY, int textureY, boolean blinking, boolean half, Operation<Void> original) {
        if (partialhearts$absorptionFirst) {
            partialhearts$absorptionFirst = false;
            PatternManager.health = partialhearts$layout.absorption();
        }
        original.call(instance, guiGraphics, heartType, heartX, heartY, textureY, blinking, false);
    }
    @WrapOperation(method = "renderHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderHeart(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Gui$HeartType;IIIZZ)V", ordinal = 2))
    private void prepareFlashingMask(Gui instance, GuiGraphics guiGraphics, Gui.HeartType heartType, int heartX, int heartY, int textureY, boolean blinking, boolean half, Operation<Void> original) {
        if (partialhearts$first) {
            partialhearts$first = false;
            partialhearts$blinkingCalled = true;
            PatternManager.health = partialhearts$layout.displayHealth();
        }
        partialhearts$drawHealthHeart(instance, guiGraphics, heartType, heartX, heartY, textureY, blinking, original);
    }
    @WrapOperation(method = "renderHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderHeart(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Gui$HeartType;IIIZZ)V", ordinal = 3))
    private void prepareHeartMask(Gui instance, GuiGraphics guiGraphics, Gui.HeartType heartType, int heartX, int heartY, int textureY, boolean blinking, boolean half, Operation<Void> original) {
        if (!partialhearts$blinkingCalled) {
            if (partialhearts$first) {
                partialhearts$first = false;
                PatternManager.health = partialhearts$layout.health();
            }
            partialhearts$drawHealthHeart(instance, guiGraphics, heartType, heartX, heartY, textureY, blinking, original);
        }
    }

    @Unique
    private void partialhearts$drawHealthHeart(Gui instance, GuiGraphics graphics, Gui.HeartType heartType,
                                             int x, int y, int textureY, boolean blinking, Operation<Void> original) {
        PatternManager.hueShift = partialhearts$hueShift;
        try {
            original.call(instance, graphics, heartType, x, y, textureY, blinking, false);
        } finally {
            PatternManager.hueShift = 0;
        }
    }

    @Inject(method = "renderHearts", at = @At("TAIL"))
    public void resetFirstHeartTrackers(GuiGraphics guiGraphics, Player player, int i, int j, int k, int l, float f, int m, int n, int o, boolean bl, CallbackInfo ci) {
        partialhearts$first = true;
        partialhearts$absorptionFirst = true;
        partialhearts$blinkingCalled = false;
    }

    @Inject(method = "renderPlayerHealth", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;displayHealth:I", opcode = Opcodes.PUTFIELD))
    private void recordDisplayHealth(GuiGraphics guiGraphics, CallbackInfo ci) {
        Player player = getCameraPlayer();
        if (player != null) PatternManager.displayHealthFloat = player.getHealth();
    }
}
