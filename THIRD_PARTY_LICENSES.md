# Third-party components and redistribution notes

The MIT License in this repository applies only to the files in this repository.
The container image produced by this project is built from a third-party Redroid
base image and contains third-party software. You are responsible for reviewing
and complying with the licenses and terms of every component in the image and
base image you distribute or use.

## Components in the published image

### Redroid

The image uses Redroid as the Android container runtime. Redroid provides the
Android 14 system image and `/init` entrypoint used by `redroid/redroid` images.
See the upstream Redroid project and documentation for the exact version,
source, and license terms:

- https://github.com/remote-android
- https://github.com/remote-android/redroid-doc

### Android Open Source Project (AOSP)

The Redroid base image includes Android 14 AOSP components, which are made
available primarily under the Apache License 2.0 and other open-source licenses.
Android is a trademark of Google LLC. This project includes no proprietary
Google Mobile Services (GMS) or Google Play apps.

### Intel Houdini (default Houdini base image)

The default `REDROID_BASE_IMAGE` is `redroid/redroid:14.0.0_houdini`, which ships
the Houdini native bridge (`libhoudini.so` and related binaries) for ARM
translation on x86_64. Houdini is a third-party binary component included in
that base image; it is not authored or licensed by this repository.

**Important:** Houdini's redistribution and commercial-use terms are separate
from this repository's MIT License. Before publicly redistributing images based
on the Houdini variant, or using them commercially, verify the applicable terms
directly with the rights holder (or your own legal counsel). Do not assume that
this repository's open-source license grants rights to Houdini.

If you do not need Houdini, or your redistribution terms require a different
base, override the base image at build time:

```bash
REDROID_BASE_IMAGE=redroid/redroid:14.0.0-latest bash scripts/build-image.sh
```

The MiXiaoAn launcher itself does not depend on Houdini. However, MiXiaoAn
Workstation configures Redroid instances with Houdini native-bridge properties
by default; adjust those instance arguments if you use a non-Houdini base.

### BusyBox (build-time only)

`Dockerfile` uses `busybox:1.36.1-musl` as a build-time shell because Android's
dynamic linker is not available while the image is being built. The BusyBox
binary is removed from the final image before the layer is committed. BusyBox is
distributed under GPLv2; see the upstream BusyBox project for details.

### Launcher application

The MiXiaoAn launcher (`com.mixiaoan.launcher`) is implemented using only Android
framework APIs and contains no bundled third-party libraries. It is licensed
under the repository's MIT License.

## Trademarks

Android and Google are trademarks of Google LLC. Intel and Houdini are
trademarks of Intel Corporation. Redroid and Docker are trademarks of their
respective owners. This project is independent and is not endorsed by or
affiliated with those organizations.

## No legal advice

This document is a technical inventory provided for convenience, not legal
advice. The maintainers make no representation that redistribution of a
particular base image or binary component is permitted in your jurisdiction or
for your intended use.
