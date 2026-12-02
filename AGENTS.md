# AGENTS.md

## Project

Void Salvage is a standalone, modpack-friendly Minecraft mod focused on collecting and processing resources from the void.

- Minecraft: 26.1.2
- Mod loader: NeoForge
- Java: 25
- Mod ID: `voidsalvage`

## Development Guidelines

- Follow existing project conventions and architecture.
- Keep implementations simple, maintainable and performant.
- Avoid unnecessary dependencies and unrelated refactoring.
- Preserve existing functionality unless explicitly requested otherwise.
- Support both singleplayer and dedicated multiplayer servers.
- Keep gameplay logic and inventory modifications server-authoritative.
- Never force-load chunks.
- Prevent item duplication and item loss.
- Keep JEI, Jade and other integrations optional.

## Modpack Compatibility

- Prefer data-driven recipes, loot tables and resource definitions.
- Expose relevant gameplay settings through configuration.
- Avoid hardcoded progression restrictions.
- Preserve datapack overrides and custom junk definitions.
- Use localized text for player-facing content.

## Validation

- Run the Gradle build after implementing changes.
- Resolve build errors introduced by your changes.
- Clearly distinguish automated validation from manual in-game testing.
- Report known limitations and remaining issues.
- Do not claim tests were performed if they were not.

## Git and Security

- Never commit directly to `main`.
- Use separate branches and pull requests for changes.
- Do not commit or push changes without explicit permission.
- Never commit credentials, tokens, secrets or personal information.
- Keep generated files, local development files and runtime data out of Git.
- Treat the repository as public, even while it is private.

## Scope

- Implement only what was requested.
- Ask before introducing significant architectural changes or new gameplay mechanics.
- Do not modify unrelated files.
