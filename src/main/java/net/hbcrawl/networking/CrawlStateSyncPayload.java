package net.hbcrawl.networking;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CrawlStateSyncPayload(boolean crawlLocked) implements CustomPayload {
	public static final CustomPayload.Id<CrawlStateSyncPayload> ID = new CustomPayload.Id<>(Identifier.of("halfblockcrawl", "crawl_state_sync"));
	public static final PacketCodec<RegistryByteBuf, CrawlStateSyncPayload> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOL, CrawlStateSyncPayload::crawlLocked,
		CrawlStateSyncPayload::new
	);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
