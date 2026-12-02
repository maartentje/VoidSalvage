# Developer Guide

[Back to README](../README.md)

## Development

Import the Gradle project using Java 25. On Windows, run:

```powershell
.\gradlew.bat clean build
```

The mod JAR is generated in `build/libs/`. Use the `runClient` Gradle task for development testing. JEI and Jade development-runtime versions are configured in `gradle.properties`; neither is bundled.


Use Minecraft 26.1.2, NeoForge 26.1.2.130 and Java 25. For repository conventions see [AGENTS.md](../AGENTS.md). For customization see [Modpack Author Guide](modpack-customization.md).

## Hook diagnostics

Open Mods → Void Salvage → Config to edit the common settings, or edit `config/voidsalvage-common.toml` (for the development client, `run/config/voidsalvage-common.toml`). Set `enableHookDebug = true`. In Creative mode, hold the Crude Hook in your main hand and left-click empty space. Reports are private and limited to one per second. `allowedDimensions` defaults to `["minecraft:overworld"]`; the server's configuration determines whether a dimension is allowed. The configuration screen saves changes without a restart. In multiplayer it edits the local client configuration, not the remote dedicated server's file; an administrator must configure the server separately.

The diagnostic report samples 16 columns within an eight-block horizontal radius, at the player's block height. Spawn attempts separately sample up to eight randomized candidates at the tier's configured radius, 8–12 blocks below the player, and require a clear upward path. Each candidate must be in an already loaded chunk and entirely air down to the dimension's minimum build height. A platform, fluid, or any other non-air block in a sampled column rejects that candidate; an open column in otherwise normal terrain can pass. Sampling is not an exhaustive search or a world-type detector.

Each junk entity captures the spawning player's Y, the hook's warning-height offset, and the configured warning duration at spawn. It continues to rise during the warning and is then removed; the independent lifetime limit and obstructions can remove it earlier. Outlines are per viewer: white by default, yellow in the held hook's catch range, red during the server-synchronized warning, and green for the one locally targeted, unobstructed entity (green takes priority over red). Range is measured from the player's eyes to the entity's center. The debug report identifies its separate server-side targeting result; normal feedback is calculated locally and may differ slightly with latency.

Hook tooltips and local range feedback use settings sent by the server on joining and after changes. Before those values arrive, tooltips say they are unavailable rather than presenting local values as authoritative. The server remains authoritative for gameplay and debug validation.

