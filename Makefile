IMAGE ?= ccoke/mixiaoandroid:latest
VERSION ?= 14.0.1
REDROID_BASE_IMAGE ?= redroid/redroid:14.0.0-latest

.PHONY: apk image clean

apk:
	bash scripts/build-launcher.sh

image:
	IMAGE="$(IMAGE)" VERSION="$(VERSION)" REDROID_BASE_IMAGE="$(REDROID_BASE_IMAGE)" bash scripts/build-image.sh

clean:
	rm -rf build dist
