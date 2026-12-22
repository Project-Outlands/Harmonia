# Paulscode ABI Baseline

This directory contains the test-only ABI baseline used by `:legacy-api`.

The baseline jars are intentionally not tracked by Git and are not runtime dependencies of Harmonia. Normal project builds do not require them. Only the explicit API baseline and japicmp tasks need these files.

## Providing baseline jars

Developers may provide the jars in either of these layouts.

### Flat directory

Place the five jars directly in:

```text
gradle/baseline/lib/
```

This directory is ignored by Git.

### Minecraft libraries directory

Point Gradle at any Minecraft `libraries` directory with the standard Maven layout:

```bash
./gradlew apiBaseline -PpaulscodeBaselineDir=/path/to/minecraft/libraries
```

The expected paths are:

```text
com/paulscode/soundsystem/20120107/soundsystem-20120107.jar
com/paulscode/librarylwjglopenal/20100824/librarylwjglopenal-20100824.jar
com/paulscode/libraryjavasound/20101123/libraryjavasound-20101123.jar
com/paulscode/codecjorbis/20101023/codecjorbis-20101023.jar
com/paulscode/codewav/20101023/codewav-20101023.jar
```

No launcher-specific installation is assumed.

## Expected artifacts

| Jar | Version | Reference SHA-256 |
|---|---|---|
| `soundsystem-20120107.jar` | 20120107 | `2882d64550240dd0c026724da664d9f97ef205c91d6a85273d10790d88608f34` |
| `librarylwjglopenal-20100824.jar` | 20100824 | `107d11509f6af59b8c2ba23df828bc5d3c4e067b58f3d858c7deb90ca5308f84` |
| `libraryjavasound-20101123.jar` | 20101123 | `333bbefeff5eb1722dc9b8d2e26c38bc69c1efa07d0ca870480f29d8858aa336` |
| `codecjorbis-20101023.jar` | 20101023 | `6c4b4e50e608763564afa1bde2d25ece9dd715e7c9129540faa1faded4896506` |
| `codewav-20101023.jar` | 20101023 | `a3e87914285a4c961ed45dfc954e9b3df12b93633183b2d79c47874856b1d52d` |

The first four hashes are from the original Minecraft 1.12.2 library artifacts.

The original `codewav-20101023.jar` URL referenced by the Minecraft version metadata currently returns `BlobNotFound`. The committed signature baseline was generated with a reconstructed jar containing only the public `CodecWav` class. Its public/protected signature is included in `paulscode-api.txt`.

Reconstruction source:

```text
https://github.com/NullNoname/Paulscode-SoundSystem/blob/3cc484b7a9d18d3cda4d27be5c85bd4786360222/src/main/java/paulscode/sound/codecs/CodecWav.java
```

Original metadata for the missing artifact:

```text
SHA-1: 12f031cfe88fef5c1dd36c563c0a3a69bd7261da
Size:  5618 bytes
```

## Committed generated files

- `paulscode-api.txt`: deterministic `javap -protected -constants -s` output for all `paulscode.*` classes.
- `paulscode-class-list.txt`: sorted list of the 34 public/protected classes in the baseline.
- `LICENSE-Paulscode.txt`: original SoundSystem license.

The API export intentionally excludes private and package-private members. It includes public classes that are historical implementation details so that Phase 1 can make an explicit keep/drop decision instead of accidentally preserving them.

## Compatibility tiers

### Required compatibility surface

These types are directly used by Minecraft or known audio mods and are the primary wrapper targets:

```text
paulscode.sound.SoundSystem
paulscode.sound.SoundSystemConfig
paulscode.sound.SoundSystemLogger
paulscode.sound.Library
paulscode.sound.Source
paulscode.sound.Channel
paulscode.sound.SoundBuffer
paulscode.sound.FilenameURL
paulscode.sound.Vector3D
paulscode.sound.ListenerData
paulscode.sound.CommandObject
paulscode.sound.ICodec
paulscode.sound.IStreamListener
paulscode.sound.SoundSystemException
```

Public fields on these types are part of the de-facto contract, including:

```text
SoundSystem.randomNumberGenerator
SoundSystemConfig.THREAD_SYNC
Source.sourcename
Source.filenameURL
Source.sourceVolume
Source.position
Source.attModel
Source.distOrRoll
Source.toStream
Source.toLoop
Source.channel
Source.removed
SoundBuffer.audioData
SoundBuffer.audioFormat
```

### Explicit review required

These public backend/codec classes may need façades or compatibility stubs, but they should not drag the old implementation into Harmonia:

```text
paulscode.sound.codecs.CodecJOrbis
paulscode.sound.codecs.CodecWav
paulscode.sound.libraries.LibraryLWJGLOpenAL
paulscode.sound.libraries.SourceLWJGLOpenAL
paulscode.sound.libraries.ChannelLWJGLOpenAL
paulscode.sound.libraries.LibraryJavaSound
paulscode.sound.libraries.SourceJavaSound
paulscode.sound.libraries.ChannelJavaSound
```

### Historical implementation classes

These are public only because the old library did not use package-private visibility. They are not compatibility targets unless a concrete mod requirement is found:

```text
paulscode.sound.CommandThread
paulscode.sound.StreamThread
paulscode.sound.SimpleThread
paulscode.sound.MidiChannel
```

## Gradle tasks

Normal build, without baseline jars:

```bash
./gradlew build
```

Regenerate the signature baseline:

```bash
./gradlew :legacy-api:generatePaulscodeApiBaseline
```

Generate the current compatibility report:

```bash
./gradlew :legacy-api:legacyJapicmp
```

Run both through the root task:

```bash
./gradlew apiBaseline
```

If the jars are not in `gradle/baseline/lib`, add the developer-provided libraries directory:

```bash
./gradlew apiBaseline -PpaulscodeBaselineDir=/path/to/minecraft/libraries
```

Phase 0 is report-only because `legacy-api` intentionally contains no implementation yet. Once the wrapper skeleton lands, CI should run the strict binary-compatibility task:

```bash
./gradlew :legacy-api:checkLegacyAbi -PpaulscodeBaselineDir=/path/to/minecraft/libraries
```

The strict task uses `onlyBinaryIncompatibleModified`, so expected changes such as a newer class-file version do not fail the build.

Reports are written to:

```text
legacy-api/build/reports/japicmp/legacy-api.txt
legacy-api/build/reports/japicmp/legacy-api.xml
legacy-api/build/reports/japicmp/legacy-api.html
legacy-api/build/reports/japicmp/legacy-abi-check.txt
legacy-api/build/reports/japicmp/legacy-abi-check.xml
legacy-api/build/reports/japicmp/legacy-abi-check.html
```

## Legal boundary

The baseline jars are used only for compatibility verification. Harmonia's modern implementation is clean-room. If any original Paulscode source or bytecode is copied into `legacy-api`, the SoundSystem license and a change notice must be retained.
