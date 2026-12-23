# syntax=docker/dockerfile:1
#
# MiXiaoAn Android image: Redroid 14 (Houdini) + MiXiaoAn branded launcher.
#
# The Redroid base image does not have a usable /bin/sh at build time because
# Android's dynamic linker lives under /apex, which is only populated by /init
# at container runtime. We therefore use a static musl BusyBox as the build
# shell and remove it again before the final layer is committed.

ARG REDROID_BASE_IMAGE=redroid/redroid:14.0.0_houdini

FROM busybox:1.36.1-musl AS busybox-tools

FROM ${REDROID_BASE_IMAGE}
ARG MIXIAOAN_VERSION=14.0.1

LABEL org.opencontainers.image.title="mixiaoandroid" \
      org.opencontainers.image.description="MiXiaoAn Android 14 emulator image based on Redroid with a branded launcher" \
      org.opencontainers.image.source="https://github.com/ccoke/mixiaoandroid" \
      org.opencontainers.image.version="${MIXIAOAN_VERSION}" \
      org.opencontainers.image.licenses="MIT"

COPY --from=busybox-tools /bin/busybox /system/bin/busybox
SHELL ["/system/bin/busybox", "sh", "-c"]

COPY rootfs/system/ /system/
COPY dist/MiXiaoAnLauncher.apk /system/priv-app/MiXiaoAnLauncher/MiXiaoAnLauncher.apk

RUN set -eu; \
    /system/bin/busybox mkdir -p /system/priv-app/MiXiaoAnLauncher /system/etc/mixiaoan; \
    /system/bin/busybox chmod 0755 \
        /system \
        /system/etc \
        /system/etc/init \
        /system/etc/mixiaoan \
        /system/etc/permissions \
        /system/priv-app \
        /system/priv-app/MiXiaoAnLauncher \
        /system/bin/busybox \
        /system/etc/mixiaoan/set-home.sh; \
    /system/bin/busybox chmod 0644 \
        /system/etc/init/mixiaoan-launcher.rc \
        /system/etc/permissions/privapp-permissions-com.mixiaoan.launcher.xml \
        /system/priv-app/MiXiaoAnLauncher/MiXiaoAnLauncher.apk; \
    echo "${MIXIAOAN_VERSION}" > /system/etc/mixiaoan/version; \
    /system/bin/busybox chmod 0644 /system/etc/mixiaoan/version; \
    /system/bin/busybox rm -f /system/bin/busybox
