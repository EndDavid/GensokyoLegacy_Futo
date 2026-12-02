package dev.xkmc.l2screentracker.screen.base;

import dev.xkmc.l2library.client.ClientProxy;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.l2screentracker.init.L2ScreenTracker;
import dev.xkmc.l2screentracker.screen.packets.RestoreMenuToServer;
import dev.xkmc.l2screentracker.screen.packets.ScreenType;
import dev.xkmc.l2screentracker.screen.track.TrackedEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;

public class ScreenTrackerClient {

	private static ScreenTracker getClient() {
		LocalPlayer player = ClientProxy.getPlayer();
		assert player != null;
		return ScreenTracker.get(player);
	}

	/**
	 * called when screen is about to close. Return true to prevent screen closure.
	 */
	public static boolean onClientClose(int wid) {
		ScreenTracker tracker = getClient();
		var result = onClientCloseImpl(tracker, wid);
		if (result == ClientCloseResult.REMAIN) {
			tracker.isWaiting = true;
			L2ScreenTracker.PACKET_HANDLER.toServer(new RestoreMenuToServer(wid));
			return true;
		}
		tracker.stack.clear();
		L2ScreenTracker.PACKET_HANDLER.toServer(new RestoreMenuToServer(result.id));
		return false;
	}

	public static void clientAddLayer(TrackedEntry<?> entry, int toRemove, int wid) {
		ScreenTracker tracker = getClient();
		for (int i = 0; i < toRemove; i++) {
			if (tracker.stack.size() > 0) {
				tracker.stack.pop();
			} else break;
		}
		tracker.wid = wid;
		tracker.stack.add(entry);
	}

	public static void clientClear(ScreenType type) {
		ScreenTracker tracker = getClient();
		tracker.isWaiting = false;
		tracker.stack.clear();
		type.perform();
	}

	private static ClientCloseResult onClientCloseImpl(ScreenTracker tracker, int wid) {
		if (Screen.hasShiftDown() || tracker.isWaiting) {
			// second exit: close screen
			tracker.isWaiting = false;
			return ClientCloseResult.POP_ALL;
		}
		if (tracker.stack.isEmpty()) return ClientCloseResult.FAIL;
		return tracker.wid == wid ? ClientCloseResult.REMAIN : ClientCloseResult.FAIL;
	}

	public static void clientPop(LayerPopType type, int wid) {
		ScreenTracker tracker = getClient();
		tracker.isWaiting = false;
		if (type == LayerPopType.REMAIN) {
			tracker.stack.pop();
		} else {
			tracker.stack.clear();
		}
		tracker.wid = wid;
	}

}
