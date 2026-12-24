# MiXiaoAn Android（米小安安卓镜像）

基于 [Redroid](https://github.com/remote-android/redroid-doc) Android 14 官方镜像构建、并在构建时注入 Intel Houdini 原生桥的米小安品牌化安卓容器镜像。镜像内置自行开发的轻量桌面 **米小安桌面**（`com.mixiaoan.launcher`），并默认设置为系统的 HOME 应用。项目通过 GitHub Actions 自动构建并同步推送到 Docker Hub：

```text
ccoke/mixiaoandroid:latest
```

米小安工作站（MiXiaoAn Workstation）在创建实例时从 Docker Hub 拉取最新官方镜像并按 digest 固定；已有实例由用户决定是否升级，形成“开源构建 -> 自动发布 -> 工作站拉取更新”的完整闭环。

## 特性

- **Android 14 x86_64 容器**：基于 `redroid/redroid:14.0.0-latest`，构建时注入 Houdini 14 原生桥（ARM 应用兼容），保留 Redroid 容器运行方式。
- **米小安桌面**：无第三方 UI 库、纯 Android Framework API 实现，包含：
  - 品牌渐变与浅色 / 深色 / 跟随系统三种主题，设置持久化；
  - 应用网格自动发现已安装可启动应用，支持横竖屏自适应与安全区避让；
  - 设备信息面板（型号、系统版本、桌面版本、内存、存储）；
  - 内置设置面板：刷新应用列表、打开系统设置、切换主题、重启模拟器；
  - 内置 WebView 打开米小安官网，支持返回键处理与加载失败重试；
  - 系统级 `REBOOT` 权限白名单，可直接在容器内重启 Android。
- **默认 HOME 接管**：首次开机完成后由 init 服务自动将 `com.mixiaoan.launcher` 设为默认桌面。
- **可复现构建**：固定基础镜像标签、Android 构建工具版本与 Houdini 归档校验值，GitHub Actions 自动推送多标签镜像。
- **可替换基础镜像**：通过 `REDROID_BASE_IMAGE` 构建参数切换到其他 Redroid 14 基础镜像（Houdini 仍会在构建时注入）。

## 快速开始

### 主机要求

Android 容器依赖宿主 Linux 内核的 Binder 等能力，且容器需要 `--privileged`。请先按 Redroid 官方文档完成宿主机准备（内核模块、binderfs、Docker 配置等）：

- <https://github.com/remote-android/redroid-doc>

### 启动容器

```bash
docker run -d \
  --name mixiaoandroid \
  --privileged \
  -p 5555:5555 \
  -v /path/to/mixiaoandroid-data:/data \
  ccoke/mixiaoandroid:latest \
  androidboot.redroid_width=1280 \
  androidboot.redroid_height=720 \
  androidboot.redroid_dpi=240 \
  androidboot.redroid_fps=30 \
  androidboot.redroid_gpu_mode=guest \
  androidboot.use_memfd=1 \
  ro.product.model=MiXiaoAn \
  ro.product.device=mixiaoan \
  ro.product.cpu.abilist=x86_64,arm64-v8a,x86,armeabi-v7a,armeabi \
  ro.product.cpu.abilist64=x86_64,arm64-v8a \
  ro.product.cpu.abilist32=x86,armeabi-v7a,armeabi \
  ro.dalvik.vm.isa.arm=x86 \
  ro.dalvik.vm.isa.arm64=x86_64 \
  ro.enable.native.bridge.exec=1 \
  ro.vendor.enable.native.bridge.exec=1 \
  ro.vendor.enable.native.bridge.exec64=1 \
  ro.dalvik.vm.native.bridge=libhoudini.so
```

> 说明：镜像的 Entrypoint 已包含 `/init qemu=1 androidboot.hardware=redroid`，上面的参数是传给内核/Android 的启动参数，其中 Houdini 相关属性用于启用 ARM 应用兼容。需要 GPU 直通时，可将 `androidboot.redroid_gpu_mode` 改为 `host` 并挂载 GPU 设备、追加 `androidboot.redroid_gpu_node=/dev/dri/renderD128`；米小安工作站会自动生成这些参数。不同宿主机内核可能需要额外参数，以 Redroid 文档为准。

连接 ADB（镜像内置 `adb secure=0`，仅用于调试/自动化，请勿暴露到不可信网络）：

```bash
adb connect 127.0.0.1:5555
adb shell getprop sys.boot_completed
```

桌面会在开机完成后成为 HOME 应用；设置面板中可切换主题、打开系统设置、重启 Android 或访问官网。

## 镜像标签

| 标签 | 说明 |
| --- | --- |
| `latest` | `main` 分支最新构建，或 semver 发布标签构建 |
| `14` | 最新 Android 14 稳定主线镜像，工作站默认使用 |
| `14.0.1` / `14.0` | 随 `v14.0.1` 等发布标签生成的版本标签 |
| `beta` | `main` 分支构建的测试标签 |
| `sha-<commit>` | 指定提交的不可变构建 |

推荐工作站或生产环境使用 `ccoke/mixiaoandroid:latest`，由 Worker 在拉取后解析并固定为 `ccoke/mixiaoandroid@sha256:...`，避免已创建实例被后续发布意外改变。

## 与米小安工作站的闭环

米小安工作站的默认实例镜像为 `ccoke/mixiaoandroid:latest`（可通过 `MIXIAOAN_WORKER_INSTANCE_IMAGE` 覆盖）：

1. **新建实例**：Worker 每次创建或克隆实例时尝试从 Docker Hub 拉取最新 `ccoke/mixiaoandroid:latest`；成功后将解析出的 `repo@sha256:...` digest 写入容器和实例 `docker-compose.yml`。
2. **离线回退**：Docker Hub 不可用时，若本地已有该镜像则继续使用本地副本；本地也不存在时返回明确错误。
3. **已有实例**：已创建实例保持创建时的镜像 digest，不会自动变化。用户可在工作站“设备操作 -> 升级系统镜像”中手动触发升级：先停止实例，Worker 拉取最新镜像并重建容器，`/data` 数据完整保留。
4. **旧实例迁移**：旧版本创建的 Redroid Houdini 实例也可通过“升级系统镜像”切换到最新的 `ccoke/mixiaoandroid` 官方镜像。

## 本地构建

### 依赖

- JDK 17（`javac` 可用）
- Android SDK：`platforms;android-34`、`build-tools;34.0.0`（可通过 `ANDROID_SDK_ROOT` 指定）
- Docker BuildKit（Docker 23+ 默认启用）
- `zip`、`aapt2`、`d8`、`zipalign`、`apksigner`（由 Android build-tools 提供）

> 首次构建镜像时，`Dockerfile` 会从 GitHub 下载固定版本的 Houdini 归档（约 75 MB）并校验 MD5，然后注入最终镜像；构建机需要能够访问 GitHub。

### 构建 APK

```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash scripts/build-launcher.sh
# 输出：dist/MiXiaoAnLauncher.apk
```

可通过 `ANDROID_BUILD_TOOLS_VERSION`、`ANDROID_PLATFORM_VERSION`、`OUT_DIR` 覆盖默认工具链版本与输出目录。脚本默认使用仓库内的公开测试签名 `launcher/keystore/mixiaoan.jks`（alias `mixiaoan`，口令 `mixiaoan`），便于开源构建复现；如需自有签名，可设置 `LAUNCHER_KEYSTORE`、`LAUNCHER_KEYSTORE_PASS`、`LAUNCHER_KEY_ALIAS`、`LAUNCHER_KEY_PASS`。

### 构建镜像

```bash
# 默认构建 ccoke/mixiaoandroid:latest
bash scripts/build-image.sh

# 自定义标签与基础镜像
IMAGE=ccoke/mixiaoandroid:dev \
VERSION=14.0.1 \
REDROID_BASE_IMAGE=redroid/redroid:14.0.0-latest \
bash scripts/build-image.sh
```

或使用 Makefile：

```bash
make apk
make image
make image IMAGE=ccoke/mixiaoandroid:dev VERSION=14.0.1
```

Windows 或非 Linux 构建机也可以通过 GitHub Actions 的 `workflow_dispatch` 手动触发构建。

## GitHub Actions 与 Docker Hub

工作流位于 `.github/workflows/docker-publish.yml`：

- 拉取请求：编译桌面 APK 并验证镜像构建，不推送到 Docker Hub；
- 推送到 `main`：推送 `latest`、`14`、`beta`、`sha-<commit>`；
- 推送 `v*` 标签（如 `v14.0.1`）：推送 `14.0.1`、`14.0`、`14`、`latest`、`sha-<commit>`。

需要在 GitHub 仓库 Settings -> Secrets and variables -> Actions 中配置：

| Secret | 说明 |
| --- | --- |
| `DOCKERHUB_USERNAME` | Docker Hub 用户名；未设置时回退为 `ccoke` |
| `DOCKERHUB_TOKEN` | Docker Hub Access Token（需有 `ccoke/mixiaoandroid` 推送权限） |

Fork 本项目后请同步修改工作流中的 `IMAGE_NAME`，并配置自己的凭据。`DOCKERHUB_TOKEN` 为空时，工作流仅构建不推送（例如 PR 或未配置凭据的 fork）。

## 目录结构

```text
.
├── .github/workflows/docker-publish.yml  # GitHub Actions 构建与 Docker Hub 推送
├── Dockerfile                            # Redroid 基础镜像 + Houdini 注入 + 桌面 APK + 配置
├── houdini/houdini.rc                    # Houdini 原生桥 init 配置
├── launcher/                             # 米小安桌面 Android 源码与资源
│   ├── AndroidManifest.xml
│   ├── java/com/mixiaoan/launcher/
│   ├── res/
│   └── keystore/                         # 开源构建用默认签名
├── rootfs/system/etc/
│   ├── init/mixiaoan-launcher.rc         # 开机后设置默认 HOME 的 init 服务
│   ├── mixiaoan/set-home.sh              # 设置默认桌面脚本
│   └── permissions/                      # 特权权限白名单（REBOOT）
├── scripts/
│   ├── build-launcher.sh                 # 无 Gradle 手动构建 APK
│   └── build-image.sh                    # 构建并标记 Docker 镜像
├── LICENSE                               # MIT（仅覆盖本仓库代码）
├── NOTICE
└── THIRD_PARTY_LICENSES.md               # 第三方组件与再分发说明
```

桌面核心实现位于 `launcher/java/com/mixiaoan/launcher/`：

- `LauncherActivity.java`：桌面主界面、应用列表、设置面板、官网 WebView、重启确认；
- `Palette.java` / `Ui.java` / `BrandLogoView.java` / `HomeBackgroundDrawable.java`：品牌配色与绘制工具；
- `AppEntry.java` / `AppListAdapter.java`：应用条目与网格适配器。

## 许可与第三方声明

- 本仓库源码、脚本与桌面 APK 采用 **MIT License**（见 [LICENSE](LICENSE)）。
- 最终镜像包含 Redroid、AOSP 以及构建时注入的 Intel Houdini 等第三方组件，它们受各自许可证与条款约束，**不属于本仓库 MIT 授权范围**。
- **Houdini 再分发提示**：镜像构建时会从公开第三方仓库下载 Houdini 二进制组件并注入镜像。公开再分发该镜像或商业使用前，请自行核实 Houdini 的再分发与商业许可条款。
- 详细清单与说明见 [NOTICE](NOTICE) 和 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md)。

## 路线图

- 增加更多桌面快捷入口与自定义图标/壁纸配置；
- 支持工作站批量升级实例系统镜像与更新提示；
- 增加官方镜像同步镜像源（如国内镜像仓库）与离线导入说明；
- 完善发布自动化与镜像签名/软件物料清单（SBOM）。
