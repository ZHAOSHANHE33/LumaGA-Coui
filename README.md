# LumaGA · COUI Edition

<p align="center">
  <img src="docs/logo.png" width="128" alt="LumaGA logo">
</p>

**English** | [简体中文](README.zh-CN.md)

Android port of [MNGA](https://github.com/BugenZhao/MNGA), an NGA (bbs.nga.cn)
client. Built with Jetpack Compose, on top of the same Rust `logic` backend
MNGA uses, linked in as `liblogic.so` over JNI.

This is a personal fork of [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA)
that replaces the visual layer with **COUI-Kit (ColorOS 17)** styling. The
`-coui` version suffix distinguishes it from the upstream build. Requires
Android 16 (API 36) or above.

## Screenshots

Home | Topic list | Topic detail | Topic detail
--- | --- | --- | ---
![Home](docs/screenshots/mnga_home.jpg) | ![Topic list](docs/screenshots/lumaga_list.jpg) | ![Topic detail](docs/screenshots/lumaga_post.jpg) | ![Topic detail](docs/screenshots/lumaga_post_2.jpg)

## What's different from upstream

- **In-app self-update** pointing at this repository's Releases, with multi-source
  acceleration (ghfast.top / ghproxy.net / gh-proxy.com / moeyy.xyz + direct
  GitHub fallback): mirrors are probed in parallel and ranked by measured
  throughput, slow sources are switched automatically, and partial downloads
  resume from `.part`.
- **Material You dynamic color** toggle — wallpaper-derived colors when on,
  the manually chosen theme color when off; the two are mutually exclusive.
- **COUI visual layer** — Scaffold, TopAppBar, dialogs, bottom sheets, switches
  and settings groups all use COUI components on a ColorOS 17 neutral palette.
- **Fixes** — login/settings dialog crashes on COUI `Primary` actions, FAB
  placement, APK size (dex recompressed, arm64 only).
- See [README.zh-CN.md](README.zh-CN.md) for the full changelog and
  [COUI-PORT.md](COUI-PORT.md) for the technical details.

## Usage

- Download the latest APK from this repository's [Releases](https://github.com/ZHAOSHANHE33/LumaGA-Coui/releases) page:
  - `app-release.apk` — signed release build (recommended)
  - CI artifacts — built by GitHub Actions on every push
- Install and sign in with your NGA account on first launch.
- `mnga://` deep links are supported, e.g. `mnga://forum/f/722` opens a forum
  directly; links copied to the clipboard are also detected and opened
  automatically when the app comes to the foreground.

## Layout

- `app/` — Compose UI, ported from the MNGA SwiftUI app.
- `logic/` — Android library module wrapping `liblogic.so` plus the generated
  protobuf Java/Kotlin sources.
- `rust/` — the Rust workspace `liblogic.so` is built from, vendored from MNGA.
  See [rust/README.md](rust/README.md).

## Build

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`. JDK 17 required.

Gradle does not build the Rust side. `liblogic.so` is committed under
`logic/src/main/jniLibs/`, so a plain Gradle build needs no NDK or Rust
toolchain. After changing anything under `rust/`, rebuild and commit the
libraries:

```bash
rust/build-jni-libs.sh      # liblogic.so for arm64-v8a, x86_64, x86
rust/gen-kotlin-protos.sh   # only when rust/protos/ changed
```

Both need `protoc`; the first also needs `cargo-ndk` and an Android NDK.

## CI

- [ci.yml](.github/workflows/ci.yml) builds the debug APK on every push/PR to
  `main` and uploads it as an artifact.
- [rust.yml](.github/workflows/rust.yml) rebuilds `liblogic.so` for all three
  ABIs and runs the Rust unit tests, on changes under `rust/` or on demand.

## Attribution

This project is a fork of [Duzc01/LumaGA](https://github.com/Duzc01/LumaGA),
which is itself an Android port of [MNGA](https://github.com/BugenZhao/MNGA).
Thanks to the original authors **Duzc01** and **BugenZhao**, and all upstream
contributors — this project would not exist without their work. The visual
layer is built on [COUI-Kit](https://github.com/itoseo/coui).

MNGA ships without a LICENSE file and its README reserves all rights, so this
port — including the Rust sources vendored under `rust/` — is not
redistributable without permission from its author. Vendored sled keeps its own
MIT/Apache-2.0 license files in `rust/logic/sled/`. This project is for study
and personal use only; please follow NGA's terms of service.
