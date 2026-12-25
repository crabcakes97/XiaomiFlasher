# Xiaomi Flasher 0.7 Preview / 小米刷机工具
CRONCH Labs — chicken friend king / 炸鸡之王 (crabcakes97)

Experimental Android prototype adapted from the standard fastboot tooling of Moto Flasher 2.0.30 (upstream commit 0db1b6cbf258cd961e6df636410aa112b761982b). AArch64 rooted Android host + OTG cable required. Separate QA app identity com.cronch.xiaomiflasher.qa; installs beside 0.5.
- Moto Flasher-inspired dark dashboard, Xiaomi orange accent, Home / ROM / Flash / Logs / USB / ADB / BROM / EDL tabs. Read-only product, slot and mode identification; no preset device label.
- Direct ZIP and gzip-compressed TAR inspection, limited metadata memory, on-screen progress and cancellation. No extraction or execution. Image type, file length and SHA-256 scanner.
- Read-only fastboot partition/slot queries, separate ADB USB authorized-device diagnostics. ADB accepts only one recognized USB target for model and Android firmware properties; the standard device authorization is required.
- USB host descriptors identify possible Qualcomm EDL, MediaTek BROM/preloader, and fastboot. Enumeration only; neither EDL nor BROM flashing is included.
- Select an already extracted Xiaomi fastboot ROM root with images/ and flash_all.bat. Vendor script is parsed as text, never run. Reports image references/sizes, model match and unsupported/state-changing commands. Full ROM flashing remains disabled.
- Single-image experimental recovery installer: requires a verified write profile (currently Xiaomi 15 Pro / haotian); other models are supported for read-only identification and package inspection only. Already-unlocked target in bootloader fastboot (not fastbootd). Requires explicit readable product, unlock, slot and dedicated partition-size results; any missing or mismatched check refuses. Image must match the known 100 MiB kernel-less Android v4 recovery format. Stages and hashes the user-selected file; confirmation names serial, current recovery slot and SHA-256; reruns all checks before one write to that same recovery slot. No wipe or reboot. Does not prove supplied image's OEM authenticity, HyperOS compatibility, or hardware boot.
- No EDL, unlock/relock, partition-table changes, verification bypass, root acquisition, bootloader patches, arbitrary shell entry, or automatic retries.
- Back up recovery before use. Retain known-good recovery on the other slot. Never proceed with an unfamiliar image. A failed or timed-out flash may be incomplete. Do not treat a fastboot success as proof that recovery boots.
- Tests are isolated/mock only. No physical hardware was written or tested. Do not claim full ROM support.

Source and licenses: derived from crabcakes97/Moto-Flasher-; retain upstream Apache-2.0 LICENSE and upstream AGPL-3.0 text (LICENSE.penumbra) for licensing continuity. No Antumbra code or binary is included. Bundled Android fastboot and libraries come from the same upstream Termux android-tools package; see FASTBOOT-PROVENANCE.md and ADB-PROVENANCE.md. Service-mode writes (Qualcomm EDL and MediaTek BROM) are not included; a supported manufacturer-authorized implementation would be required. No authorization bypass or exploit is included.

Build requires Android SDK platform 34/build-tools 34.0.0 and JDK 21 (compiler module), zip. Set ANDROID_HOME, JAVA_HOME, KEYSTORE, KS_PASS; run ./build.sh. Preview 0.4 reuses the 0.3 local development key; no production key shipped. If updating an earlier preview signed with a different development key, uninstall that preview before installation.

Tests:
- java src/com/cronch/xiaomiflasher/RomPlan.java
- mkdir -p tests/classes && java -m jdk.compiler/com.sun.tools.javac.Main -d tests/classes src/com/cronch/xiaomiflasher/RecoveryPlan{,Test}.java && java -cp tests/classes com.cronch.xiaomiflasher.RecoveryPlanTest

## Service-mode preparation
BROM and EDL each have a dedicated tab. MediaTek scatter files and Qualcomm rawprogram XML files are inspected offline; DA, authentication and programmer files can be hashed locally. No programmers are executed, no service mode flashing is enabled. The candidate Antumbra upstream revision f20a43cac9beb0b8a8138aa6a50c3bb266c1ea70 still identifies itself as 2.0.0; its default CLI build explicitly enables the upstream exploit feature. This preview does not bundle that binary. A separately reviewed manufacturer-authorized backend is needed for actual writes. SHA-256 is not verification of an OEM signature.

## 0.6 Qualcomm diagnostics
Adds bounded offline Sahara/Firehose text-log summary, including authorization, disconnect and timeout mentions, without echoing raw logs. USB scan reports Qualcomm interface and bulk-endpoint counts without opening a USB connection. These are preparation and diagnostics, not a Sahara or Firehose transport implementation.

This QA build uses a separate development signing key because the original preview key password was not available. No private keys are included in the source archive.

## 0.7 ADB toolbox and BROM preflight
Adds fixed ADB battery, storage and recent crash-log commands with one authorized USB target, explicit confirmation and target recheck for system/recovery/bootloader reboot. BROM shows whether all three user-provided DA/auth/scatter inputs have been read; this does not establish authenticity or authorize a service operation. Actual Antumbra/Sahara/Firehose backend is not included.

### Qualcomm Android-port research boundaries
- Android USB host discovery and consent: https://developer.android.com/develop/connectivity/usb/host
- Qualcomm's development resources and verified-company access process: https://www.qualcomm.com/support/working-with-qualcomm
- A development-board workflow is not evidence of Xiaomi handset compatibility. An OEM-supported, authenticated handset service backend is necessary before any actual service-mode writes can be validated. Current Qualcomm support is descriptor and offline log review only.
