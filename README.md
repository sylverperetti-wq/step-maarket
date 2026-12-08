# Step Market (NeoForge 21.1.264, Minecraft 1.21.1)

Walk around to earn money. Every color has a market percentage that changes every 30 seconds.

## Building the jar

This is a complete Gradle project pinned to NeoForge 21.1.264. You need Java 21.

    ./gradlew build        (Windows: gradlew.bat build)

The mod jar appears at `build/libs/stepmarket-1.1.0.jar`. Put it in the `mods` folder of a
Minecraft 1.21.1 + NeoForge 21.1.264 install (client, and the server too for multiplayer).

No Java? Push this folder to a GitHub repository. The included workflow
(`.github/workflows/build.yml`) builds the jar and attaches it to the run as a download.

To test without installing: `./gradlew runClient`.

## How it plays

- **Earning:** each time you step onto a new block you get money. Rarer / harder blocks pay more
  (grass $1, dirt $5, stone $20, wool about $9, obsidian about $1,660).
- **Colors, not blocks:** every block belongs to one of 16 colors. Grass and leaves are Green, dirt and
  wood are Brown, stone is Gray, sand is Yellow, and blocks named after a dye (green_wool,
  light_blue_concrete...) use that dye's color.
- **Market:** every 30 seconds one color rises and another falls, and all colors drift back toward 0%.
  A step pays `base x (1 + percent / 100)`. +1000% pays 11x, -100% pays nothing, and -1000% takes
  money away (so with Brown up and Green down, dirt adds money while grass subtracts it).
- **Volatility:** colors are picked for moves in proportion to how common their blocks are. Green
  (grass, leaves) moves far more often than Magenta. Hover a color in the graph to see its share.
- **Money never goes below $0.**
- **HUD:** top-left shows your balance, the last gain or loss, a countdown to the next change, and the
  biggest gainers and losers. A chat message announces each change.

## Menus (keys can be rebound in Options > Controls > Key Binds > Step Market)

- **M, Marketplace:** every buyable item, cheapest first, with search. Click to buy 1, Shift-click to
  buy a stack. Command blocks, structure blocks, spawners, spawn eggs, bedrock and other
  creative/command-only items are hidden and the server refuses them too.
- **G, Market Graph:** line graph of every color over the last 30 minutes. Click a color in the list
  to show or hide its line. The two menus have buttons to switch between them.

## Where to tweak things

| What | File |
| --- | --- |
| Market timing, percent limit | `StepMarketMod.java` |
| How much colors move, drift | `MarketData.java` |
| How often each color moves | `ColorWeights.java` |
| Money per block | `StepValues.java` |
| Which color a block counts as | `ColorMapper.java` |
| Prices, items not for sale | `Prices.java` |

## Not yet tested

Written without being able to compile against Minecraft or launch the game. If the build reports an
error, it is most likely a small API difference in one of the client classes.
