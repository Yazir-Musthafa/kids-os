#
# Kids OS x86_64 Emulator Product Configuration (Android 14 / AP2A)
#

# Inherit the AOSP 64-bit x86_64 emulator base product
$(call inherit-product, $(SRC_TARGET_DIR)/product/sdk_phone64_x86_64.mk)

# Kids OS Product Identity & Branding
PRODUCT_NAME := kidsos_x86_64
PRODUCT_DEVICE := kidsos_x86_64
PRODUCT_BRAND := KidsOS
PRODUCT_MODEL := Kids OS
PRODUCT_MANUFACTURER := KidsOS
PRODUCT_CHARACTERISTICS := default

# Brand ro.build.display.id as "KidsOS 1.0" and friendly system defaults
PRODUCT_BUILD_PROP_OVERRIDES += \
    BUILD_DISPLAY_ID="KidsOS 1.0"

PRODUCT_SYSTEM_PROPERTIES += \
    ro.kidsos.version=1.0 \
    ro.kidsos.name=Kids\ OS \
    ro.kidsos.launcher=com.kidsos.launcher \
    ro.kidsos.settings=com.kidsos.settings \
    ro.config.ringtone=KidsOS_Sunny.wav \
    ro.config.notification_sound=KidsOS_Chime.wav \
    ro.config.alarm_alert=KidsOS_Morning.wav \
    persist.sys.timezone=UTC

# Remove competing launchers and non-essential consumer apps from inherited packages
PRODUCT_PACKAGES := $(filter-out \
    Launcher3 \
    Launcher3QuickStep \
    Launcher3QuickStepGo \
    QuickStep \
    SearchLauncherQuickStep \
    ThemePicker \
    WallpaperPicker2 \
    Browser2 \
    QuickSearchBox \
    Messaging \
    Email \
    Music \
    Gallery2 \
    DeskClock \
    Calendar \
    Contacts \
    Dialer, \
    $(PRODUCT_PACKAGES))

# Install KidsLauncher (sole HOME) + KidsSettings (child settings) + KidVeo (offline videos) + Camera + Calculator + hidden Settings
PRODUCT_PACKAGES += \
    KidsLauncher \
    KidsSettings \
    KidVeo \
    Camera2 \
    ExactCalculator \
    Settings

# Custom Kids OS boot animation, OFL rounded fonts, and original friendly audio chimes
PRODUCT_COPY_FILES += \
    device/kids/kidsos_x86_64/bootanimation/bootanimation.zip:$(TARGET_COPY_OUT_SYSTEM)/media/bootanimation.zip \
    device/kids/kidsos_x86_64/fonts/Nunito-Regular.ttf:$(TARGET_COPY_OUT_SYSTEM)/fonts/Nunito-Regular.ttf \
    device/kids/kidsos_x86_64/fonts/Fredoka-Display.ttf:$(TARGET_COPY_OUT_SYSTEM)/fonts/Fredoka-Display.ttf \
    device/kids/kidsos_x86_64/fonts/fonts_kidsos.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/fonts_kidsos.xml \
    device/kids/kidsos_x86_64/media/audio/notifications/KidsOS_Chime.wav:$(TARGET_COPY_OUT_SYSTEM)/media/audio/notifications/KidsOS_Chime.wav \
    device/kids/kidsos_x86_64/media/audio/ringtones/KidsOS_Sunny.wav:$(TARGET_COPY_OUT_SYSTEM)/media/audio/ringtones/KidsOS_Sunny.wav \
    device/kids/kidsos_x86_64/media/audio/alarms/KidsOS_Morning.wav:$(TARGET_COPY_OUT_SYSTEM)/media/audio/alarms/KidsOS_Morning.wav

# Device resource overlay for Kids OS theme, squircle icon mask, default wallpaper, and SystemUI
PRODUCT_PACKAGE_OVERLAYS += device/kids/kidsos_x86_64/overlay
