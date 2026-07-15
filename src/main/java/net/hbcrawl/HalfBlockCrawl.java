package net.hbcrawl;

import net.fabricmc.api.ModInitializer;

import net.minecraft.util.Identifier;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.hbcrawl.networking.CrawlTogglePayload;
import net.hbcrawl.networking.CrawlStateSyncPayload;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.EntityPose;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.hbcrawl.state.CrawlLockAccess;
import net.hbcrawl.attribute.CrawlSpeedModifiers;
import net.hbcrawl.config.HalfBlockCrawlConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.WeakHashMap;

public class HalfBlockCrawl implements ModInitializer {
	public static final String MOD_ID = "halfblockcrawl";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// Weak map to store the last toggle time for each player (debounce)
	private static final Map<ServerPlayerEntity, Long> LAST_TOGGLE_TIMES = new WeakHashMap<>();

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing HalfBlockCrawl...");
		HalfBlockCrawlConfig config = HalfBlockCrawlConfig.get();
		if (config.compatibilityMode) {
			LOGGER.warn("HalfBlockCrawl: compatibilityMode is enabled — pose mixin will be bypassed!");
		}

		// Register play packets
		PayloadTypeRegistry.playC2S().register(CrawlTogglePayload.ID, CrawlTogglePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CrawlStateSyncPayload.ID, CrawlStateSyncPayload.CODEC);

		// Register server receiver
		ServerPlayNetworking.registerGlobalReceiver(CrawlTogglePayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			boolean requested = payload.crawlRequested();

			// Run on main server thread for safety
			context.server().execute(() -> {
				long now = System.currentTimeMillis();
				long lastTime = LAST_TOGGLE_TIMES.getOrDefault(player, 0L);
				if (now - lastTime < 100) {
					return;
				}
				LAST_TOGGLE_TIMES.put(player, now);

				CrawlLockAccess access = (CrawlLockAccess) player;
				if (requested) {
					// Toggle-on checks: reject if dead, sleeping, riding, spectating, elytra-flying
					if (!player.isDead() && !player.isSleeping() && !player.hasVehicle() && !player.isSpectator() && !player.isFallFlying()) {
						// no-op if genuinely swimming
						if (player.isSubmergedInWater() || player.isTouchingWater()) {
							ServerPlayNetworking.send(player, new CrawlStateSyncPayload(false));
							return;
						}
						access.setCrawlLockRequested(true);
						CrawlSpeedModifiers.apply(player);
					}
				} else {
					// Toggle-off checks: room check (canChangeIntoPose(STANDING))
					if (access.hbcrawl$canChangeIntoPose(EntityPose.STANDING)) {
						access.setCrawlLockRequested(false);
						CrawlSpeedModifiers.remove(player);
					} else {
						// Deny + action-bar message (respects config)
						if (HalfBlockCrawlConfig.get().actionBarMessages) {
							player.sendMessage(Text.literal("Cannot stand up here!").formatted(Formatting.RED), true);
						}
					}
				}

				// Always sync state back to client
				ServerPlayNetworking.send(player, new CrawlStateSyncPayload(access.isCrawlLockRequested()));
			});
		});

		// Clean up maps on disconnect
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			LAST_TOGGLE_TIMES.remove(handler.player);
		});

		// Force clear and sync on death/respawn
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			CrawlLockAccess newAccess = (CrawlLockAccess) newPlayer;
			newAccess.setCrawlLockRequested(false);
			CrawlSpeedModifiers.remove(newPlayer);
			ServerPlayNetworking.send(newPlayer, new CrawlStateSyncPayload(false));
		});

		LOGGER.info("HalfBlockCrawl initialized!");
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
