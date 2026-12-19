# BETTER RANKS 1.0.0

Custom plugin for Paper 1.20.1 / Java 17.

## Build
The GitHub Actions workflow builds the plugin with Maven on every push to `main`.
Open the repository's **Actions** tab, select **Build BETTER RANKS**, then download the
`BetterRanks-Paper-1.20.1` artifact from a successful run.

For a local build:

```bash
mvn clean package
```

The JAR is written to `target/BetterRanks-1.0.0.jar`.

## Included in this source
- Ruble balance storage in the plugin config.
- `/rubles`, `/bal`, `/pay`, `/eco`.
- Shop GUI with eight PDC-tagged magical snowballs.
- Three case GUI entries and weighted prize selection.

## Current limitations
- Rank-case and kit-case results are currently announced, not automatically applied.
- LuckPerms and EssentialsX kits integration is not implemented yet.
- This plugin does not include the medieval spawn world or configure external plugins.
- Case prices and ball effects are the initial implementation and should be tested on a staging server before production use.
