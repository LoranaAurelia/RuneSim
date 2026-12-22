# RuneSim

Client-side SkyBlock rune simulation for Minecraft 26.1–26.3 (Fabric). One JAR covers all three versions. Effects are visible only on your client.

[Download the latest release](https://github.com/LoranaAurelia/RuneSim/releases/latest)

Install Java 25, Fabric Loader 0.19.5 or newer, [Fabric API](https://modrinth.com/mod/fabric-api) and [OneConfig 1.11.0+](https://modrinth.com/mod/oneconfig) for your Minecraft version. Put the RuneSim JAR in `mods` and remove any older RuneSim JAR.

## Controls

Open `/runesim` for OneConfig switches, sound previews, volume, detection radius and five-second visual previews. Close the menu to see the preview.

| Group | Command names |
| --- | --- |
| Weapon sounds | music, meow |
| Chestplate | searing, freezing, fear, enchant |
| Helmet | rainy, smitten, spellbound |

- `/runesim music on`, `/runesim music off` and `/runesim music test` work with any rune name.
- `/runesim radius 16` sets the nearby death radius in blocks (1–64).
- `/runesim third on` restricts auras to third person.
- `/runesim status` lists enabled runes. `/runesim off` disables all.

Music plays three vanilla harp tones. Nearby deaths may include other players' kills. Instant despawns without death information may be missed. Effects and melodies approximate the originals. Inspired by [xyntheria/Runes](https://github.com/xyntheria/Runes). No recorded audio is bundled.

## Building and releasing

Use JDK 25 and Python 3.11+. From the repository root, run the following in Bash on a fresh checkout.

```bash
python3 tools/prepare.py
for mc in 26.1 26.2 26.3; do
  java -cp gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain "-PtargetMc=$mc" build
done
python3 tools/verify.py
```

The preparation script checks the OneConfig SHA-512 digest before extracting compile dependencies. The universal JAR is in `build/release/26.1/libs/`.

Pushes to main and pull requests run the build. For a new release, update the version in both build.gradle and fabric.mod.json, commit and push, then push a matching tag such as `v1.3.1`. Actions compares classes and resources across all targets before publishing the JAR and SHA256SUMS.
