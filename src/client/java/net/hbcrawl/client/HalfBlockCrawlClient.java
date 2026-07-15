package net.hbcrawl.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.hbcrawl.attribute.CrawlSpeedModifiers;
import net.hbcrawl.networking.CrawlStateSyncPayload;
import net.hbcrawl.networking.CrawlTogglePayload;
import net.hbcrawl.state.CrawlLockAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class HalfBlockCrawlClient implements ClientModInitializer {

	private static KeyBinding crawlKey;

	/** Last time the client sent a toggle packet (ms). Used for 100ms debounce. */
	private static long lastSentTime = 0L;

	@Override
	public void onInitializeClient() {
		// Register keybind (default: Z)
		crawlKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.halfblockcrawl.crawl",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_Z,
			"key.categories.halfblockcrawl"
		));

		// Register S2C receiver: server confirms the final crawl state
		ClientPlayNetworking.registerGlobalReceiver(CrawlStateSyncPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				ClientPlayerEntity player = context.client().player;
				if (player == null) return;

				boolean confirmed = payload.crawlLocked();
				CrawlLockAccess access = (CrawlLockAccess) player;
				boolean wasLocked = access.isCrawlLockRequested();

				// Write confirmed value
				access.setCrawlLockRequested(confirmed);

				// When server writes false (toggle-off confirmed, or toggle-on rejected):
				// explicitly remove the speed modifier so we don't rely on attribute-sync order.
				if (!confirmed) {
					CrawlSpeedModifiers.remove(player);
				}
			});
		});

		// Tick handler: check key press each client tick
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.world == null) return;
			if (client.currentScreen != null) return; // don't fire when a screen is open

			// Edge-trigger: check wasPressed() to get one event per press
			while (crawlKey.wasPressed()) {
				handleKeyPress(client);
			}
		});
	}

	private static void handleKeyPress(MinecraftClient client) {
		// Check channel support first — on vanilla/unmodded servers do nothing
		if (!ClientPlayNetworking.canSend(CrawlTogglePayload.ID)) {
			return;
		}

		// Client-side 100ms debounce gate
		long now = System.currentTimeMillis();
		if (now - lastSentTime < 100) {
			return;
		}

		ClientPlayerEntity player = client.player;
		if (player == null) return;

		CrawlLockAccess access = (CrawlLockAccess) player;
		boolean currentlyLocked = access.isCrawlLockRequested();

		if (!currentlyLocked) {
			// === Toggle-ON send path (optimistic) ===
			lastSentTime = now;
			ClientPlayNetworking.send(new CrawlTogglePayload(true));

			// Immediately write true locally before the server reply
			access.setCrawlLockRequested(true);
			// Apply speed penalty in lockstep with pose change
			CrawlSpeedModifiers.apply(player);
		} else {
			// === Toggle-OFF send path (server-authoritative) ===
			// Do NOT touch local mirror or speed modifier — wait for CrawlStateSyncPayload
			lastSentTime = now;
			ClientPlayNetworking.send(new CrawlTogglePayload(false));
		}
	}
}