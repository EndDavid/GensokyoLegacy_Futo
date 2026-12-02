package dev.xkmc.gensokyolegacy.mixin;

import net.minecraft.Util;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lowers the datafixer's "No data fixer registered for {}" message from error to debug.
 *
 * <p>Vanilla reports an unknown choice type with {@code LOGGER.error}; every vanilla
 * {@code fetchChoiceType} for an optional/modded type therefore prints a scary error at startup
 * even though the fallback ({@code IS_RUNNING_IN_IDE} throw aside) is perfectly normal. Forge
 * 47.4.10 patches exactly this call to {@code debug}, and the port wants the same startup log.
 * Only the one call inside {@code doFetchChoiceType} is redirected, so real datafixer errors are
 * untouched.
 */
@Mixin(Util.class)
public class UtilMixin {

	@Redirect(method = "doFetchChoiceType", at = @At(value = "INVOKE",
			target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V"))
	private static void gensokyolegacy$dataFixerMissingIsDebug(Logger logger, String format, Object arg) {
		logger.debug(format, arg);
	}

}
