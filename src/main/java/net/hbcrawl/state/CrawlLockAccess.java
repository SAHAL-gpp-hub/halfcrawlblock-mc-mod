package net.hbcrawl.state;

import net.minecraft.entity.EntityPose;

public interface CrawlLockAccess {
	boolean isCrawlLockRequested();
	void setCrawlLockRequested(boolean requested);
	boolean hbcrawl$canChangeIntoPose(EntityPose pose);
}
