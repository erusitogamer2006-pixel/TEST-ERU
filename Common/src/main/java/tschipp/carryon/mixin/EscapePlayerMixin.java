package tschipp.carryon.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.carryon.escape.EscapeManager;

/**
 * In vanilla, a passenger gets off when Player#wantsToStopRiding() returns true
 * (that happens when they hold Shift).
 * When the host is carrying them, we say "no" and start the escape minigame instead.
 */
@Mixin(Player.class)
public abstract class EscapePlayerMixin
{
	@Inject(method = "wantsToStopRiding()Z", at = @At("RETURN"), cancellable = true)
	private void carryon$blockShiftEscape(CallbackInfoReturnable<Boolean> cir)
	{
		if (Boolean.TRUE.equals(cir.getReturnValue()) && EscapeManager.shouldBlockDismount((Player) (Object) this))
			cir.setReturnValue(false);
	}
}
