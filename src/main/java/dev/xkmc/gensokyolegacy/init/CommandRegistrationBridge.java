package dev.xkmc.gensokyolegacy.init;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;

/**
 * Posts Forge's {@link RegisterCommandsEvent} from Fabric's command callback.
 *
 * <p>Nothing posted it in the port, so every mod command was missing — {@code /gensokyo} and the
 * l2damagetracker helper never appeared in the dispatcher. It is a game event, not an
 * {@code IModBusEvent}, so it goes to the global bus where the handlers were registered.
 */
public final class CommandRegistrationBridge {

	private CommandRegistrationBridge() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
				MinecraftForge.EVENT_BUS.post(
						new RegisterCommandsEvent(dispatcher, environment, context)));
	}

}
