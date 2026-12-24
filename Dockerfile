# syntax=docker/dockerfile:1
#
# MiXiaoAn Android image: Redroid 14 + Houdini native bridge + MiXiaoAn launcher.
#
# The public Redroid base image does not include Houdini. We fetch the pinned
# Houdini archives at build time (same approach as redroid-script) and overlay
# them in a multi-stage build, so the source repository does not carry
# proprietary binaries.
#
# The Redroid base image does not have a usable /bin/sh at build time because
# Android's dynamic linker lives under /apex, which is only populated by /init
# at container runtime. We therefore use a static musl BusyBox as the build
# shell and remove it again before the final layer is committed.

ARG REDROID_BASE_IMAGE=redroid/redroid:14.0.0-latest

FROM alpine:3.22 AS houdini-tools
ARG HOUDINI_ARCHIVE_URL=https://github.com/rote66/vendor_intel_proprietary_houdini/archive/0c149b1e14d7bfd4b2af261afc6f2e80517dbd98.zip
ARG HOUDINI_ARCHIVE_MD5=d9703a9b1e674bb41c34e40823774e9f
ARG HOUDINI_HACK_ARCHIVE_URL=https://github.com/rote66/redroid_libhoudini_hack/archive/a2194c5e294cbbfdfe87e51eb9eddb4c3621d8c3.zip
ARG HOUDINI_HACK_ARCHIVE_MD5=8f71a58f3e54eca879a2f7de64dbed58
ARG HOUDINI_HACK_VERSION=14.0.0

RUN set -eu; \
    apk add --no-cache curl unzip; \
    mkdir -p /tmp/houdini/unpack /tmp/houdini/hack /houdini/system; \
    curl -fsSL --retry 3 -o /tmp/houdini/libhoudini.zip "$HOUDINI_ARCHIVE_URL"; \
    echo "${HOUDINI_ARCHIVE_MD5}  /tmp/houdini/libhoudini.zip" | md5sum -c -; \
    curl -fsSL --retry 3 -o /tmp/houdini/libhoudini_hack.zip "$HOUDINI_HACK_ARCHIVE_URL"; \
    echo "${HOUDINI_HACK_ARCHIVE_MD5}  /tmp/houdini/libhoudini_hack.zip" | md5sum -c -; \
    unzip -q /tmp/houdini/libhoudini.zip -d /tmp/houdini/unpack; \
    unzip -q /tmp/houdini/libhoudini_hack.zip -d /tmp/houdini/hack; \
    houdini_dir="$(find /tmp/houdini/unpack -mindepth 1 -maxdepth 1 -type d | head -n 1)"; \
    hack_dir="$(find /tmp/houdini/hack -mindepth 1 -maxdepth 1 -type d | head -n 1)"; \
    cp -a "$houdini_dir/prebuilts/." /houdini/system/; \
    cp -a "$hack_dir/${HOUDINI_HACK_VERSION}/." /houdini/system/; \
    chmod -R 0755 /houdini/system; \
    chmod 0644 /houdini/system/etc/init/hw/init.rc

COPY --chmod=0644 houdini/houdini.rc /houdini/system/etc/init/houdini.rc

FROM busybox:1.36.1-musl AS busybox-tools

FROM ${REDROID_BASE_IMAGE}
ARG MIXIAOAN_VERSION=14.0.1

LABEL org.opencontainers.image.title="mixiaoandroid" \
      org.opencontainers.image.description="MiXiaoAn Android 14 emulator image based on Redroid with a branded launcher" \
      org.opencontainers.image.source="https://github.com/ccoke/mixiaoandroid" \
      org.opencontainers.image.version="${MIXIAOAN_VERSION}" \
      org.opencontainers.image.licenses="MIT"

COPY --from=houdini-tools /houdini/ /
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
