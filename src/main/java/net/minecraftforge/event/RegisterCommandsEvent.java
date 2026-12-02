package net.minecraftforge.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired so mods can add commands. Fabric has {@code CommandRegistrationCallback}; the bridge posts
 * this with the same dispatcher and build context.
 */
public class RegisterCommandsEvent extends Event {

	private final CommandDispatcher<CommandSourceStack> dispatcher;
	private final Commands.CommandSelection environment;
	private final CommandBuildContext context;

	public RegisterCommandsEvent(CommandDispatcher<CommandSourceStack> dispatcher,
								 Commands.CommandSelection environment, CommandBuildContext context) {
		this.dispatcher = dispatcher;
		this.environment = environment;
		this.context = context;
	}

	public CommandDispatcher<CommandSourceStack> getDispatcher() {
		return dispatcher;
	}

	public Commands.CommandSelection getEnvironment() {
		return environment;
	}

	public CommandBuildContext getBuildContext() {
		return context;
	}

}
