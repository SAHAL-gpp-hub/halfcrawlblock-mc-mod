package net.hbcrawl.networking;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CrawlTogglePayload(boolean crawlRequested) implements CustomPayload {
	public static final CustomPayload.Id<CrawlTogglePayload> ID = new CustomPayload.Id<>(Identifier.of("halfblockcrawl", "crawl_toggle"));
	public static final PacketCodec<RegistryByteBuf, CrawlTogglePayload> CODEC = PacketCodec.tuple(
		PacketCodecs.BOOL, CrawlTogglePayload::crawlRequested,
		CrawlTogglePayload::new
	);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
