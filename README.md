# Void Salvage

A NeoForge mod for Minecraft 26.1.2. Holding a Salvage Hook can attract floating junk in suitable void locations.

Use Java 25 and import the Gradle project in IntelliJ IDEA. Run `gradlew.bat build` to build or use the `runClient` Gradle task to launch the development client.

By default, each player receives one Crude Hook the first time they join a world or server. Disable `general.giveStarterHook` in the common config or General Settings to turn this off. Disabling it does not mark players as having received one; they remain eligible if it is enabled before a later login. The server controls this setting in multiplayer.

JEI and Jade are optional development-runtime tools, with versions in `gradle.properties`. Refresh the Gradle project in IntelliJ after changing dependencies. Neither is bundled or required by Void Salvage. When JEI is installed, Void Salvage provides a Void Salvaging category.

## License

Void Salvage is licensed under the terms in [LICENSE.txt](LICENSE.txt). The NeoForge template files retain their MIT license notice in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt).

## Hook diagnostics

Open Mods → Void Salvage → Config to edit the common settings, or edit `config/voidsalvage-common.toml` (for the development client, `run/config/voidsalvage-common.toml`). Set `enableHookDebug = true`. In Creative mode, hold the Crude Hook in your main hand and left-click empty space. Reports are private and limited to one per second. `allowedDimensions` defaults to `["minecraft:overworld"]`; the server's configuration determines whether a dimension is allowed. The configuration screen saves changes without a restart. In multiplayer it edits the local client configuration, not the remote dedicated server's file; an administrator must configure the server separately.

The diagnostic report samples 16 columns within an eight-block horizontal radius, at the player's block height. Spawn attempts separately sample up to eight randomized candidates at the tier's configured radius, 8–12 blocks below the player, and require a clear upward path. Each candidate must be in an already loaded chunk and entirely air down to the dimension's minimum build height. A platform, fluid, or any other non-air block in a sampled column rejects that candidate; an open column in otherwise normal terrain can pass. Sampling is not an exhaustive search or a world-type detector.

Each junk entity captures the spawning player's Y, the hook's warning-height offset, and the configured warning duration at spawn. It continues to rise during the warning and is then removed; the independent lifetime limit and obstructions can remove it earlier. Outlines are per viewer: white by default, yellow in the held hook's catch range, red during the server-synchronized warning, and green for the one locally targeted, unobstructed entity (green takes priority over red). Range is measured from the player's eyes to the entity's center. The debug report identifies its separate server-side targeting result; normal feedback is calculated locally and may differ slightly with latency.

Hook tooltips and local range feedback use settings sent by the server on joining and after changes. Before those values arrive, tooltips say they are unavailable rather than presenting local values as authoritative. The server remains authoritative for gameplay and debug validation.

## Manual retrieval

Aim at an available green-outlined piece of junk and hold right-click. The white connection suspends it; the green connection pulls it towards you. Keep holding until the item is awarded, then release before starting another retrieval. Releasing, switching hooks, leaving range, or obstructing the connection cancels the attempt. A lock pauses the warning countdown while the maximum lifetime continues to elapse; if that lifetime has expired, cancelling removes the junk immediately. Each lock also has a timeout. Its owner is not exclusive: any player may retrieve it, but only one player can lock it at a time.

The former `golden_hook` and `diamond_hook` IDs have been replaced by `reinforced_hook` and `superior_hook`. Existing development-world items using the old IDs may be missing. The old `golden` and `diamond` config categories are not migrated; copy any customized values to the new categories.

## Salvage Net

Place the controller with an empty block directly below it; the hanging part is placed automatically. Right-click either part to open its output-only inventory and statistics. The net needs the configured number of consecutive air blocks beneath the hanging part and an allowed dimension. Its default randomized interval is 60–1200 ticks, with longer waits favored; the default clearance is five blocks. Change these in the common config or the Mods configuration screen. Saved config values override defaults.

The net runs only while its controller is loaded. It uses the controller's Y with the same datapack junk definitions and rarity settings as hooks, without spawning junk entities. It pauses for obstructions, invalid settings, or a full output. If a selected item does not fit, it is retained until space is available. Compatible item transport can extract from the controller but cannot insert. A vanilla hopper directly below the hanging part obstructs the required air clearance and therefore pauses collection.

For manual checks, compare a normal Overworld with a Void Superflat world with a small elevated platform, and place a block beneath one sampled column to see a blocked-column rejection. Test in the End for invalid-dimension rejections. Verify that Creative mode with debugging disabled and Survival mode with it enabled produce no report, and that normal attacks and block breaking still work. Multiplayer tests should use the server's config and confirm reports are visible only to the requester.

## Salvage Receiver

The Salvage Receiver manually scans already-loaded chunks for Salvage Net controllers in a circular horizontal radius, ignoring height. Press Scan again to discover newly placed nets. Saved connections remain when chunks unload and resume when they load; removed or out-of-range nets are pruned. Every 20 ticks the Receiver attempts to transfer an existing stack, rotating among connected nets. It never loads chunks or generates items. Its inventory remains output-only for players and automation. Multiple Receivers can share a net.

`receiver.horizontalRange` in Receiver Settings defaults to 16 blocks (range 1–256); the open GUI uses the server's setting. The collection rate is theoretical and assumes loaded nets can run continuously. The range button toggles a local circular outline and closes the GUI when enabling it; it clears on disconnect, dimension change, Receiver removal or moving away. The Receiver has a shaped crafting recipe.

## Salvager

The Salvager processes one item at a time from the leftmost valid input slot, without fuel or power. Each output is rolled independently, so multiple outputs or none can succeed. Completed rolls are saved while waiting for room; removing the active item or changing its recipe pauses a completed roll until the original item and recipe are restored. Breaking the block drops the inventory, not uncommitted outputs. The Salvager runs only while its chunk is loaded. Collecting an item does not necessarily mean it can be processed.

Add recipes using standard datapack recipe resources, for example `data/example/recipe/salvaging/example.json`:

```json
{
  "type": "voidsalvage:salvaging",
  "ingredient": "minecraft:flint",
  "outputs": [
    { "id": "minecraft:gravel", "count": 2, "chance": 0.75 },
    { "id": "minecraft:stick", "count": 1, "chance": 0.25 }
  ]
}
```

`ingredient` uses the normal Minecraft/NeoForge ingredient format, including item tags (for example `"#minecraft:planks"`) and custom ingredients. Outputs use `id`, `count`, optional item `components`, and `chance` from 0 to 1; omitted chance defaults to 1. The non-empty `outputs` array rolls each entry independently. The global Salvager Settings processing duration applies to all recipes; it defaults to 40 ticks. The legacy `duration` recipe field is still accepted but does not control processing speed. Each operation consumes exactly one input, even if all rolls fail. Override a built-in recipe using a higher-priority datapack resource at the same path, such as `data/voidsalvage/recipe/salvaging/copper_gear.json`; `/reload` applies changes. Before rolling, changing or removing the selected recipe resets progress without consumption. Existing inputs that no longer match a recipe remain removable. Hoppers and compatible item transports can insert valid inputs and extract outputs but cannot extract inputs or insert outputs.

Manual recipes are ordinary shapeless recipes at `data/voidsalvage/recipe/manual_salvaging/<junk>.json`; override or disable them using standard datapacks. Salvager recipes are at `data/voidsalvage/recipe/salvaging/<junk>.json`. Datapacks can add new resources or replace existing paths, including modded item IDs. JEI's Salvager category uses the server's recipe and duration snapshot and splits large output lists across pages. Repeated reloads hide old JEI entries; like the existing Void Salvaging integration, hidden entries may remain in JEI memory until disconnect.

For in-game validation, try all 14 scrap and debris inputs, plus Copper Nugget, a Supply Crate and an unrelated vanilla item; only recipe inputs should insert, including via shift-click. Check successive stacks, inserting a new earlier slot mid-operation, removing the active item, and the 40-tick progress bar. Fill all 27 output slots, verify progress pauses and no input disappears, then make room and check resumption. Save and reload during processing and break a loaded Salvager to check inventory/progress persistence and drops. Add and override recipes with a datapack, including multiple outputs and tags; reload while processing, and verify changed or removed recipes reset safely and invalid inputs remain accessible. Also test multiple-output recipes with only partial space to verify no partial insertion or loss.

## Supply Crates

Right-click a Supply Crate in either hand to consume one and put its loot in your inventory. Overflow is dropped nearby. Opening is performed by the server; a missing or disabled loot table leaves the crate untouched and reports an error. Each of the nine built-in tables uses one weighted pool with 3–5 independent rolls. On each roll, entry weights are relative to the other available entries; the same entry can be chosen more than once. Entry functions determine the quantity for that roll.

When JEI is installed, use a crate or look up a reward to open the Supply Crate Rewards category. It lists possible items from the server's currently loaded tables and refreshes after `/reload`. For simple tables, tooltips show base weights and per-roll quantity ranges, and the layout shows the roll count. `?` means the value cannot be determined from the table structure. These are not guarantees: conditions, luck and loot functions affect actual results, and custom entries or functions may not be fully representable. Larger lists appear on multiple pages.

The built-in table paths are `data/voidsalvage/loot_table/crates/{forest,desert,jungle,ocean,frozen,swamp,farm,nether,end}.json`. To customize one, place a JSON file at the same path in a higher-priority datapack and run `/reload`. Standard loot-table entries, conditions, functions, modded item IDs, weights, counts and roll providers work as usual. For example, a replacement at `data/voidsalvage/loot_table/crates/forest.json` could be:

```json
{
  "type": "minecraft:chest",
  "pools": [{
    "rolls": { "type": "minecraft:uniform", "min": 2, "max": 4 },
    "entries": [
      { "type": "minecraft:item", "name": "minecraft:oak_planks", "weight": 3,
        "functions": [{ "function": "minecraft:set_count", "count": { "type": "minecraft:uniform", "min": 2, "max": 6 } }] },
      { "type": "minecraft:item", "name": "minecraft:apple", "weight": 1 }
    ]
  }]
}
```

For in-game checks, open stacked and single crates of each type in both hands, including with a full inventory and on a multiplayer server. Confirm one crate is consumed and overflow drops without duplication, and check the End Crate can yield Ender Pearls but not Eyes of Ender. Override a table, run `/reload`, and verify the replacement takes effect; test a missing or invalid table to confirm the crate is not consumed.

## Junk definitions and rarity

Each datapack resource at `data/<namespace>/junk/<name>.json` defines one item and rarity. For example, `data/mypack/junk/control_circuit.json`:

```json
{ "item": "mekanism:basic_control_circuit", "rarity": "rare" }
```

Vanilla items work too. The built-in `data/voidsalvage/junk/copper_nugget.json` contains:

```json
{ "item": "minecraft:copper_nugget", "rarity": "common" }
```

Rarities are `common`, `uncommon`, `rare`, and `epic`. Any registered item can be used. To override a built-in definition, place a file at the same path in a higher-priority datapack (for example `data/voidsalvage/junk/copper_gear.json`). To disable it, override that path with `{ "disabled": true }`. Run `/reload` after changing datapacks. Missing optional items and malformed definitions are logged and skipped. An item can occur only once: if multiple resource IDs define it, the first in sorted resource-ID order wins and later duplicates are logged and skipped. To move a default item to a new definition path, disable its original first.

Server-side configuration can additionally override the resulting datapack pool using the optional `config/voidsalvage/junk_overrides.json` file. For example:

```json
{
  "overrides": [
    { "item": "minecraft:iron_nugget", "rarity": "common" },
    { "item": "voidsalvage:copper_gear", "rarity": "uncommon" }
  ],
  "disabledItems": ["voidsalvage:forest_crate"]
}
```

Overrides add items or replace their datapack rarity; disabled items are removed without modifying datapacks. Remove an entry to restore its datapack state. The file is optional and is never rewritten by the loader, so entries for unavailable mods are preserved. Duplicate or conflicting IDs after the first are ignored with a warning. Invalid files leave datapack definitions unchanged. Edit the server's file and run `/reload`, or restart the server; clients cannot change the remote server's pool by editing their own files. To distribute settings, include the relative `config/voidsalvage/junk_overrides.json` path in the modpack export or copy it to the server's config directory.

There is not yet an in-game junk item editor. To add Iron Nugget, use the example override above; to restore all datapack definitions, remove the override file or empty both arrays and reload. The file is instance-level, not world-specific.

### JEI and multiplayer

Void Salvaging shows one entry per non-empty configured junk rarity, with additional pages for pools larger than 24 items. Each displayed item is an individual JEI output: for example, press R on Copper Nugget and choose Void Salvaging to see its Common pool alongside its normal acquisition recipes. The three hooks and Salvage Net are category catalysts. These are display entries, not Minecraft crafting recipes; the displayed rarity is the configured junk rarity, not the item's intrinsic rarity. Chances depend on height and server settings.

The server sends its effective pool to clients on joining and when it changes, including after `/reload`. JEI refreshes the entries using its runtime API; the client copy is only for display and is cleared on disconnect. The server continues to control collection. The current JEI API hides old entries rather than deleting them, so repeated reloads can retain hidden entries in JEI until the world is left.

For in-game validation, check all four default rarity entries and their output tooltips, R on Copper Nugget and Driftwood, and usage navigation from each hook and the net. Add Iron Nugget as Common in the override file, `/reload`, then move it to Rare and remove it, checking JEI lookup and actual hook/net collection each time. Also test a pool of more than 24 items, an empty rarity, remote multiplayer reload and disconnect, and launching without JEI or Jade and on a dedicated server. These checks require running Minecraft and have not been automated by the Gradle build.

The common configuration provides shallow and deep relative rarity weights and the `shallowY` and `deepY` endpoints. The server interpolates weights using the player's current Y, clamps above and below the endpoints, excludes empty rarity pools, and normalizes the remaining weights. It chooses the rarity first, then uniformly chooses one item within that rarity. Empty or all-zero distributions produce no junk. `shallowY` must exceed `deepY`; invalid thresholds disable selection and produce a warning. Config values must be finite and non-negative. Existing hooks share the same selection rules.

The default endpoints are `junk.shallowY = 128` and `junk.deepY = -59`. At or above Y=128 the default weights are 75/20/4/1 (common through epic), interpolating towards 25/30/30/15 at or below Y=-59. Nets use their controller's Y. Existing config files retain their saved values: change `shallowY` under `[junk]` in `config/voidsalvage-common.toml` to `128` manually if desired; the development file is `run/config/voidsalvage-common.toml`.

Built-in junk items have vanilla name colors matching their default rarity. This display is fixed at registration; datapack overrides affect gameplay rarity but do not change item name colors. Vanilla or third-party items keep their original display rarity. The old `junk_pools/default.json` format is no longer used.

Floating junk is transient: it is not saved on chunk unload or server restart. Player limits apply across dimensions; the configurable area limit counts loaded junk within 32 blocks, and a fixed server-wide limit of 512 provides an additional safety cap.
