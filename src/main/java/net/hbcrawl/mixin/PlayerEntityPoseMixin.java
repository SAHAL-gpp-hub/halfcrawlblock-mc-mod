package net.hbcrawl.mixin;

import net.hbcrawl.config.HalfBlockCrawlConfig;
import net.hbcrawl.state.CrawlLockAccess;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityPoseMixin extends LivingEntity implements CrawlLockAccess {

	@Shadow
	protected abstract boolean canChangeIntoPose(EntityPose pose);

	@Unique
	private boolean crawlLockRequested = false;

	protected PlayerEntityPoseMixin(EntityType<? extends LivingEntity> entityType, World world) {
		super(entityType, world);
	}

	@Override
	public boolean isCrawlLockRequested() {
		return this.crawlLockRequested;
	}

	@Override
	public void setCrawlLockRequested(boolean requested) {
		this.crawlLockRequested = requested;
		this.calculateDimensions();
	}

	@Override
	public boolean hbcrawl$canChangeIntoPose(EntityPose pose) {
		return this.canChangeIntoPose(pose);
	}

	@Unique
	private boolean hbcrawl$shouldForceCrawl() {
		return this.crawlLockRequested
			&& !this.isDead()
			&& !this.isSleeping()
			&& !this.hasVehicle()
			&& !this.isFallFlying()
			&& !this.isSpectator()
			&& !this.isSubmergedInWater()
			&& !this.isTouchingWater();
	}

	@Inject(method = "updatePose", at = @At("TAIL"))
	private void onUpdatePoseTail(CallbackInfo ci) {
		if (!HalfBlockCrawlConfig.get().compatibilityMode && hbcrawl$shouldForceCrawl()) {
			this.setPose(EntityPose.SWIMMING);
		}
	}

	@Inject(method = "getBaseDimensions", at = @At("RETURN"), cancellable = true)
	private void onGetBaseDimensions(EntityPose pose, CallbackInfoReturnable<EntityDimensions> cir) {
		if (!HalfBlockCrawlConfig.get().compatibilityMode && pose == EntityPose.SWIMMING && hbcrawl$shouldForceCrawl()) {
			cir.setReturnValue(EntityDimensions.changing(0.6f, 0.5f).withEyeHeight(0.4f));
		}
	}
}
