# Inherit standard AOSP 64-bit x86_64 emulator board configuration
_EMULATOR_BOARD_CONFIG := $(firstword $(wildcard \
    build/make/target/board/emulator64_x86_64/BoardConfig.mk \
    build/make/target/board/emulator_x86_64/BoardConfig.mk \
    device/generic/goldfish/board/x86_64/BoardConfig.mk))

ifeq ($(_EMULATOR_BOARD_CONFIG),)
$(error Could not locate upstream AOSP x86_64 emulator BoardConfig.mk)
endif

include $(_EMULATOR_BOARD_CONFIG)

# Kids OS device resource overlays
DEVICE_PACKAGE_OVERLAYS += device/kids/kidsos_x86_64/overlay
