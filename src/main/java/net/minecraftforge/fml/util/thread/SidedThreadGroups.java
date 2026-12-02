package net.minecraftforge.fml.util.thread;

/**
 * Forge's thread-group markers, used to ask "am I on the server thread?". Fabric answers that
 * with {@code MinecraftServer#isSameThread}, so the constants exist only for source compatibility.
 */
public final class SidedThreadGroups {

	public static final ThreadGroup SERVER = new ThreadGroup("Server");
	public static final ThreadGroup CLIENT = new ThreadGroup("Client");

	private SidedThreadGroups() {
	}

}
