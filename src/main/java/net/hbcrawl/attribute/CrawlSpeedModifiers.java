package net.hbcrawl.attribute;

import net.hbcrawl.config.HalfBlockCrawlConfig;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class CrawlSpeedModifiers {
    /**
     * Fixed identifier for the crawl speed penalty modifier.
     */
    public static final Identifier CRAWL_SPEED_MODIFIER_ID = Identifier.of("halfblockcrawl", "crawl_speed_penalty");

    private CrawlSpeedModifiers() {}

    /**
     * Calculates the ADD_MULTIPLIED_TOTAL value to reach the configured speed fraction.
     * e.g. 0.6 target => value = 0.6 - 1.0 = -0.4
     * The attribute system computes: base * (1 + value) = base * 0.6
     */
    private static double modifierValue() {
        return HalfBlockCrawlConfig.get().getValidatedSpeedMultiplier() - 1.0;
    }

    /**
     * Applies the crawl speed modifier to the given player.
     * Safe to call from both server-side (ServerPlayerEntity) and client-side (ClientPlayerEntity).
     */
    public static void apply(PlayerEntity player) {
        var attributeInstance = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attributeInstance != null && !attributeInstance.hasModifier(CRAWL_SPEED_MODIFIER_ID)) {
            attributeInstance.addTemporaryModifier(new EntityAttributeModifier(
                CRAWL_SPEED_MODIFIER_ID,
                modifierValue(),
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
        // Force sprint off when entering crawl mode
        player.setSprinting(false);
    }

    /**
     * Removes the crawl speed modifier from the given player.
     * Safe to call from both server-side (ServerPlayerEntity) and client-side (ClientPlayerEntity).
     */
    public static void remove(PlayerEntity player) {
        var attributeInstance = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attributeInstance != null) {
            attributeInstance.removeModifier(CRAWL_SPEED_MODIFIER_ID);
        }
    }
}
