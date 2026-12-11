# HalfBlockCrawl

Minecraft `1.21.1` Fabric mod applying a `0.6 × 0.5` crawl hitbox (`0.4` eye height) with server-side overhead clearance validation.

**Status:** `PROTOTYPE` (JDK 25 CI passing) · **Licence:** All rights reserved *(not governed by Fabric template CC0)*

## Overview
HalfBlockCrawl enables players in Minecraft Java Edition `1.21.1` to toggle a half-block crawl pose (`0.6 × 0.5` hitbox, `0.4` eye height) under `0.55`-block gaps where vanilla `EntityPose.SWIMMING` (`0.6 × 0.6`) cannot fit. The client applies a `100 ms` debounced toggle (`CrawlTogglePayload`) optimistically while standing exit waits for server-side `canChangeIntoPose(STANDING)` clearance verification. Prior art (`Crawl`, `GoProne`) exists in the ecosystem; this implementation focuses on minimal Mixin bounds and server-authoritative stand checks.

## Key Capabilities
- **Pose hitbox Mixin:** [`PlayerEntityPoseMixin.java#L60-L71`](https://github.com/SAHAL-gpp-hub/halfcrawlblock-mc-mod/blob/e32e1ab/src/main/java/net/hbcrawl/mixin/PlayerEntityPoseMixin.java#L60-L71) sets `EntityPose.SWIMMING` to `0.6 × 0.5` (`0.4` eye height).
- **Server-authoritative stand & speed clamp:** [`HalfBlockCrawl.java#L46-L86`](https://github.com/SAHAL-gpp-hub/halfcrawlblock-mc-mod/blob/e32e1ab/src/main/java/net/hbcrawl/HalfBlockCrawl.java#L46-L86) and [`HalfBlockCrawlConfig.java#L52-L54`](https://github.com/SAHAL-gpp-hub/halfcrawlblock-mc-mod/blob/e32e1ab/src/main/java/net/hbcrawl/config/HalfBlockCrawlConfig.java#L52-L54) clamp the `0.6` speed multiplier to `[0.01, 1.0]` and gate uncrawling on `canChangeIntoPose(STANDING)`.
- **Debounced client sync:** [`HalfBlockCrawlClient.java#L73-L99`](https://github.com/SAHAL-gpp-hub/halfcrawlblock-mc-mod/blob/e32e1ab/src/client/java/net/hbcrawl/client/HalfBlockCrawlClient.java#L73-L99) debounces `CrawlTogglePayload` / `CrawlStateSyncPayload` at `100 ms`.

## Architecture
```mermaid
flowchart LR
  K["Keybind Toggle (100 ms debounce)"] --> C["HalfBlockCrawlClient (0.6x0.5 optimistic)"]
  C -->|"CrawlTogglePayload"| S["Server canChangeIntoPose(STANDING) + Speed Clamp [0.01, 1.0]"]
  S -->|"CrawlStateSyncPayload"| C
```

## Stack
- **Platform:** Minecraft `1.21.1`, Java `21`, Fabric Loader `0.19.3`, Fabric API `0.116.13+1.21.1`
- **CI:** `.github/workflows/build.yml` passing on JDK `25` (`e32e1ab`)

## Visuals & Demo
- Hitbox comparator schematic (Vanilla `0.6 × 0.6` vs Mod `0.6 × 0.5`) published in the portfolio showcase.

## Run It
- **Prerequisites:** Java `21+`, Gradle wrapper (`./gradlew`).
- **Build:** `./gradlew build` (passes in JDK 25 CI run `29393531253`).

## Project Structure
- `src/main/java/net/hbcrawl/` — Server entrypoint, config (`HalfBlockCrawlConfig.java`), Mixin (`PlayerEntityPoseMixin.java`)
- `src/client/java/net/hbcrawl/client/` — Client keybind & payload sync
- `src/main/resources/fabric.mod.json` — Fabric metadata

## Status and Known Limitations
- In-game screenshots/video footage and live dedicated-server smoke tests are pending.
- `scratch/*.java` decompiled reference files are not part of the mod distribution.

## Licence
All rights reserved (mod code does not adopt the Fabric example template CC0 notice).

Last verified: 2026-12-11
