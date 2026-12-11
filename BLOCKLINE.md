# Blockline Android launcher

Blockline is an unofficial Android launcher UI built on [Starling](https://github.com/starling-client/starling) 0.9.0. Its game engine, preparation flow, and 26.3 compatibility come from that project. The launcher uses local offline profiles only. Microsoft authenticated servers require a future, separately registered sign-in integration.

The APK contains no Minecraft game files. Use your own legally obtained Minecraft: Java Edition files as described in the upstream README. Offline profiles can play single player, LAN, and servers that accept offline players.

The launcher offers every Minecraft version supported by this Rust game build: currently **26.3**. Its Install / Play action starts Starling's on-device preparation and downloads the required game files from Mojang. Other Java versions require a corresponding Rust engine and are not offered as if they could run.

The Mods page can import `.hmod` files and inspect a local Fabric, Quilt, Forge, or NeoForge `.jar` using Horizon's `horizon-port-pack` checker. If the checker finds portable content, Blockline creates a `.hmod`, shows what ports and what is skipped, and installs it only after the player chooses to proceed. Java bytecode is never run or translated into Rust; code-only jars are refused. Resource and shader pack `.zip` files use Starling's existing import inbox. The game still owns activation in its Options screens.

## Build

Follow Starling's build prerequisites in `README.md`: Rust 1.90+, the Android target and cargo-ndk, Android SDK platform 36/build-tools 35.0.0/NDK r28c, JDK 25, and Python 3.10+.

```sh
python packaging/android/build_apk.py
```

The output is `target/android/blockline-0.9.0-arm64-v8a.apk`. The build uses a separate Android application ID and storage folder, so it does not overwrite Starling. This fork does not use Starling's Microsoft app registration or release update feed.

Source and builds based on the Starling code remain subject to the repository's `LICENSE` and `THIRD_PARTY_NOTICES.md`. A public release must include its complete source under those terms and must remain free under the license's fork conditions. Blockline uses its own icon.
