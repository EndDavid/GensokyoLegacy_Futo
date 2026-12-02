package dev.xkmc.l2serial.network;

import dev.xkmc.l2serial.serialization.codec.PacketCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraftforge.fml.DistExecutor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Forge's {@code SimpleChannel} replacement, written on Fabric's networking API.
 *
 * <p>The wire format is unchanged from upstream: a var-int packet id followed by whatever
 * the registered encoder writes, on one channel per handler. That keeps {@code l2serial}'s
 * codecs (and every packet class in the mod) untouched — only the transport moved.
 *
 * <p>Fabric dispatches packet handlers on the main thread already, so
 * {@link NetworkEvent.Context#enqueueWork(Runnable)} runs inline.
 */
@SuppressWarnings("unused")
public class BasePacketHandler {

	public final ResourceLocation CHANNEL_NAME;
	public final int NETWORK_VERSION;
	public final String NETWORK_VERSION_STR;

	private final Function<BasePacketHandler, LoadedPacket<?>>[] values;
	private final Map<Integer, LoadedPacket<?>> byId = new HashMap<>();

	private int index = 0;
	private boolean registered = false;

	/** Fabric API 0.92 exposes server lifecycle callbacks, not a "current server" hook. */
	private static MinecraftServer currentServer;

	static {
		ServerLifecycleEvents.SERVER_STARTED.register(server -> currentServer = server);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> currentServer = null);
	}

	/** Required to be registered manually */
	@SafeVarargs
	public BasePacketHandler(ResourceLocation id, int version, Function<BasePacketHandler, LoadedPacket<?>>... values) {
		CHANNEL_NAME = id;
		NETWORK_VERSION = version;
		NETWORK_VERSION_STR = String.valueOf(NETWORK_VERSION);
		this.values = values;
	}

	public <T extends SimplePacketBase> LoadedPacket<T> create(Class<T> type, Function<FriendlyByteBuf, T> factory,
															   NetworkDirection direction) {
		return new LoadedPacket<>(type, SimplePacketBase::write, factory, direction, SimplePacketBase::handle);
	}

	@SuppressWarnings("unchecked")
	public <T extends SerialPacketBase> LoadedPacket<T> create(Class<T> type, NetworkDirection direction) {
		Function<FriendlyByteBuf, T> decoder = buf -> SerialPacketBase.serial(type, buf);
		return new LoadedPacket<>(type, SimplePacketBase::write, decoder, direction, SimplePacketBase::handle);
	}

	@SuppressWarnings("unchecked")
	public <T extends RecordPacketBase> LoadedPacket<T> createRecord(Class<T> type, NetworkDirection direction) {
		Function<FriendlyByteBuf, T> decoder = buf -> (T) PacketCodec.from(buf, type, null);
		return new LoadedPacket<>(type, RecordPacketBase::write, decoder, direction, RecordPacketBase::handle);
	}

	// ------------------------------------------------------------------ sending

	public void toServer(SimplePacketBase packet) {
		sendToServer(packet);
	}

	public void toServer(RecordPacketBase packet) {
		sendToServer(packet);
	}

	public void toTrackingPlayers(SimplePacketBase packet, Entity e) {
		sendToTracking(packet, e);
	}

	public void toTrackingPlayers(RecordPacketBase packet, Entity e) {
		sendToTracking(packet, e);
	}

	public void toClientPlayer(SimplePacketBase packet, ServerPlayer e) {
		sendTo(packet, e);
	}

	public void toClientPlayer(RecordPacketBase packet, ServerPlayer e) {
		sendTo(packet, e);
	}

	public void toAllClient(SimplePacketBase packet) {
		sendToAll(packet);
	}

	public void toAllClient(RecordPacketBase packet) {
		sendToAll(packet);
	}

	public void sendToNear(Level world, BlockPos pos, int range, Object message) {
		if (!(world instanceof ServerLevel level)) return;
		if (!(message instanceof SimplePacketBase packet)) return;
		for (ServerPlayer player : PlayerLookup.around(level, pos, range))
			sendTo(packet, player);
	}

	private void sendToServer(Object packet) {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) return;
		if (System.getProperty("gl.packettrace") != null) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"packettrace send(client) {} via {}", packet.getClass().getSimpleName(), CHANNEL_NAME);
		}
		ClientPlayNetworking.send(CHANNEL_NAME, encode(packet));
	}

	private void sendTo(Object packet, ServerPlayer player) {
		if (System.getProperty("gl.packettrace") != null) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"packettrace send {} to {} via {}", packet.getClass().getSimpleName(), player, CHANNEL_NAME);
		}
		ServerPlayNetworking.send(player, CHANNEL_NAME, encode(packet));
	}

	private void sendToTracking(Object packet, Entity entity) {
		if (!(entity.level() instanceof ServerLevel)) return;
		for (ServerPlayer player : PlayerLookup.tracking(entity))
			sendTo(packet, player);
	}

	private void sendToAll(Object packet) {
		MinecraftServer server = currentServer;
		if (server == null) return;
		for (ServerPlayer player : server.getPlayerList().getPlayers())
			sendTo(packet, player);
	}

	private FriendlyByteBuf encode(Object packet) {
		LoadedPacket<?> loaded = null;
		for (LoadedPacket<?> candidate : byId.values()) {
			if (candidate.type.isInstance(packet)) {
				loaded = candidate;
				break;
			}
		}
		if (loaded == null)
			throw new IllegalStateException("Packet " + packet.getClass().getName() + " was never registered");
		FriendlyByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(loaded.id);
		loaded.write(packet, buf);
		return buf;
	}

	// --------------------------------------------------------------- receiving

	/** Call this in common setup event */
	public void registerPackets() {
		if (registered) return;
		registered = true;
		if (System.getProperty("gl.packettrace") != null) {
			org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
					"packettrace register {} side={} entries={}", CHANNEL_NAME,
					net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType(), values.length);
		}
		for (Function<BasePacketHandler, LoadedPacket<?>> packet : values)
			packet.apply(this).register();

		ServerPlayNetworking.registerGlobalReceiver(CHANNEL_NAME, (server, player, handler, buf, responder) -> {
			int id = buf.readVarInt();
			LoadedPacket<?> packet = byId.get(id);
			if (packet == null || packet.direction != NetworkDirection.PLAY_TO_SERVER) return;
			Object decoded = packet.decode(buf);
			server.execute(() -> packet.handleServerDecoded(decoded, player));
		});

		// The client half must not be linked on a dedicated server, so it lives behind a side check.
		DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () ->
				ClientPlayNetworking.registerGlobalReceiver(CHANNEL_NAME, (client, handler, buf, responder) -> {
					int id = buf.readVarInt();
					LoadedPacket<?> packet = byId.get(id);
					if (System.getProperty("gl.packettrace") != null) {
						org.apache.logging.log4j.LogManager.getLogger("gensokyolegacy").info(
								"packettrace recv id={} found={} known={}", id, packet != null, byId.size());
					}
					if (packet == null || packet.direction != NetworkDirection.PLAY_TO_CLIENT) return;
					Object decoded = packet.decode(buf);
					client.execute(() -> packet.handleClientDecoded(decoded));
				}));
	}

	public class LoadedPacket<T> {

		private final BiConsumer<T, FriendlyByteBuf> encoder;
		private final Function<FriendlyByteBuf, T> decoder;
		private final BiConsumer<T, Supplier<NetworkEvent.Context>> handler;
		private final Class<T> type;
		private final NetworkDirection direction;
		private final int id;

		private LoadedPacket(Class<T> type, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> factory,
							 NetworkDirection direction, BiConsumer<T, Supplier<NetworkEvent.Context>> handler) {
			this.encoder = encoder;
			decoder = factory;
			this.handler = handler;
			this.type = type;
			this.direction = direction;
			this.id = index++;
		}

		private void register() {
			byId.put(id, this);
		}

		@SuppressWarnings("unchecked")
		private void write(Object packet, FriendlyByteBuf buf) {
			encoder.accept((T) packet, buf);
		}

		private T decode(FriendlyByteBuf buf) {
			return decoder.apply(buf);
		}

		@SuppressWarnings("unchecked")
		private void handleServerDecoded(Object decoded, ServerPlayer sender) {
			NetworkEvent.Context ctx = new NetworkEvent.Context(NetworkDirection.PLAY_TO_SERVER, sender);
			handler.accept((T) decoded, () -> ctx);
		}

		@SuppressWarnings("unchecked")
		private void handleClientDecoded(Object decoded) {
			NetworkEvent.Context ctx = new NetworkEvent.Context(NetworkDirection.PLAY_TO_CLIENT, null);
			handler.accept((T) decoded, () -> ctx);
		}

	}

}
