package net.dialingspoon.partialhearts.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.dialingspoon.partialhearts.PatternManager;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow @Nullable protected abstract Player getCameraPlayer();

    // NeoForge advances leftHeight by the calculated number of rows before drawing hearts.
    @ModifyExpressionValue(method = "renderHealthLevel(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(F)I", ordinal = 2))
    private int partialhearts$healthRows(int rows) {
        if (!PatternManager.isSingleRowHealth()) return rows;
        return getCameraPlayer().getAbsorptionAmount() > 0 ? 2 : 1;
    }

    @Inject(method = "renderHealthLevel(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;displayHealth:I", opcode = Opcodes.PUTFIELD))
    private void recordDisplayHealth(GuiGraphics guiGraphics, CallbackInfo ci) {
        PatternManager.displayHealthFloat = getCameraPlayer().getHealth();
    }
}
