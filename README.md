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

The complete 0.7 QA source is unpacked at the repository root: [src/](src/), [assets/](assets/), [res/](res/), AndroidManifest.xml, build script and dependency licenses.

Build requires Android SDK platform 34/build-tools 34.0.0, JDK 21 (compiler module), and zip. Set ANDROID_HOME, JAVA_HOME, KEYSTORE, KS_PASS; run ./build.sh. The distributed 0.7 QA build installs beside 0.5 and updates the same-signed 0.6 QA build. Use your own signing key when building from source; no private signing keys are included.

Tests:
- java src/com/cronch/xiaomiflasher/RomPlan.java
- mkdir -p tests/classes && java -m jdk.compiler/com.sun.tools.javac.Main -d tests/classes src/com/cronch/xiaomiflasher/RecoveryPlan{,Test}.java && java -cp tests/classes com.cronch.xiaomiflasher.RecoveryPlanTest

## Service-mode preparation
BROM and EDL each have a dedicated tab. MediaTek scatter files and Qualcomm rawprogram XML files are inspected offline; DA, authentication and programmer files can be hashed locally. No programmers are executed, no service mode flashing is enabled. The candidate Antumbra upstream revision f20a43cac9beb0b8a8138aa6a50c3bb266c1ea70 still identifies itself as 2.0.0; its default CLI build explicitly enables the upstream exploit feature. This preview does not bundle that binary. A separately reviewed manufacturer-authorized backend is needed for actual writes. SHA-256 is not verification of an OEM signature.

## 0.6 Qualcomm diagnostics
Adds bounded offline Sahara/Firehose text-log summary, including authorization, disconnect and timeout mentions, without echoing raw logs. USB scan reports Qualcomm interface and bulk-endpoint counts without opening a USB connection. These are preparation and diagnostics, not a Sahara or Firehose transport implementation.

This QA build uses a separate development signing key because the original preview key password was not available. No private keys are included in the source repository.

## 0.7 ADB toolbox and BROM preflight
Adds fixed ADB battery, storage and recent crash-log commands with one authorized USB target, explicit confirmation and target recheck for system/recovery/bootloader reboot. BROM shows whether all three user-provided DA/auth/scatter inputs have been read; this does not establish authenticity or authorize a service operation. Actual Antumbra/Sahara/Firehose backend is not included.

### Qualcomm Android-port research boundaries
- Android USB host discovery and consent: https://developer.android.com/develop/connectivity/usb/host
- Qualcomm's development resources and verified-company access process: https://www.qualcomm.com/support/working-with-qualcomm
- A development-board workflow is not evidence of Xiaomi handset compatibility. An OEM-supported, authenticated handset service backend is necessary before any actual service-mode writes can be validated. Current Qualcomm support is descriptor and offline log review only.


---

## 简体中文 / Xiaomi Flasher 0.7 预览版

**CRONCH Labs 🐔 | 炸鸡之王（crabcakes97）**

Xiaomi Flasher 是基于 Moto Flasher 2.0.30 标准 Fastboot 工具开发的实验性安卓对安卓刷机工具。需要已获得 root 权限的 AArch64 安卓主机和 USB OTG 数据线。QA 版包名为 `com.cronch.xiaomiflasher.qa`，可与 0.5 版共存，并覆盖安装同签名的 0.6 QA 版。

### 已实现功能

- **界面：** 深色主题、小米橙色点缀，包含首页、ROM、刷机、日志、USB、ADB、BROM、EDL 页面。
- **固件检查：** 直接读取 ZIP/TGZ，支持进度显示、取消、镜像类型、文件大小及 SHA-256 校验；不执行固件包中的脚本。
- **Fastboot：** 只读查询设备型号、分区、当前槽位和运行模式。可解析已解压的小米 Fastboot ROM，检查镜像引用、大小及型号，不执行厂商脚本。
- **ADB：** 针对一台已授权的 USB 设备读取型号、系统版本、电池状态、存储使用情况及近期崩溃日志；重启至系统、Recovery 或 Bootloader 前须确认并重新核对目标。
- **USB：** 通过 USB 描述符识别可能的 Qualcomm EDL、MediaTek BROM/Preloader 及 Fastboot 设备。Qualcomm 页面可查看接口和端点数量，并离线分析 Sahara/Firehose 文本日志。
- **实验性 Recovery 安装：** 目前仅支持已解锁的小米 15 Pro（haotian），必须处于 Bootloader Fastboot 模式。检查型号、解锁状态、槽位和 Recovery 分区大小，以及镜像结构和 SHA-256；仅写入确认的当前 Recovery 槽位，不清除数据或自动重启。其他机型为只读识别和固件检查。

### BROM 与 EDL 的当前状态

MediaTek 页面可检查用户提供的厂商 DA、授权文件（auth）及 scatter 清单；Qualcomm 页面可离线检查 programmer 文件、rawprogram XML 及现有服务工具日志。

**当前版本尚未实现实际 Antumbra、Sahara 或 Firehose 通信引擎，不支持实际 BROM/EDL 刷写或完整 ROM 刷写。** 文件哈希不代表 OEM 签名或设备授权。实际服务模式写入需要适用于对应机型、能够执行厂商授权检查的后端。当前版本不包含验证绕过或漏洞利用。

### 编译与测试

完整 0.7 QA 源码已展开到仓库根目录，包含 [src/](src/)、[assets/](assets/)、[res/](res/)、AndroidManifest.xml、构建脚本及依赖许可证。

编译需要 Android SDK Platform 34、Build Tools 34.0.0、JDK 21 和 zip 工具。设置 `ANDROID_HOME`、`JAVA_HOME`、`KEYSTORE`、`KS_PASS` 后执行 `./build.sh`。请使用自己的签名密钥；源码未包含任何私有密钥。

本版本已通过编译、签名验证和离线模拟测试。尚未独立验证真实手机 USB OTG、Recovery 启动或服务模式写入。使用前请备份 Recovery，保留已知正常的恢复镜像；Fastboot 写入成功不代表 Recovery 一定能启动。若失败或超时，请勿盲目重试。

### 来源与许可证

基于 crabcakes97/Moto-Flasher- 的标准工具开发。仓库包含 Apache-2.0 许可证及上游 AGPL-3.0 许可证文本（LICENSE.penumbra）；本版本未包含 Antumbra 代码或二进制文件。ADB/Fastboot 依赖来源请参阅仓库根目录中的 ADB-PROVENANCE.md 与 FASTBOOT-PROVENANCE.md。

官方资料：[Android USB Host](https://developer.android.com/develop/connectivity/usb/host) · [Qualcomm 开发者支持](https://www.qualcomm.com/support/working-with-qualcomm)。
