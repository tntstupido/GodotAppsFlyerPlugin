# Godot AppsFlyer Plugin

AppsFlyer attribution SDK plugin for Godot 4.x. Supports Android (iOS planned).

## Features

- Install attribution tracking
- In-app event logging (`trackEvent`)
- Customer User ID support
- Conversion data retrieval (attribution source)
- Privacy controls (stop, anonymize)
- Automatic Install Referrer API integration

## Installation

### Android

1. Copy `addons/appsflyer_plugin/` into your Godot project
2. Enable the plugin: `Project Settings` → `Plugins` → Enable `AppsFlyerPlugin`
3. Set your dev key in export preset: `appsflyer/android/dev_key`

### Usage (GDScript)

```gdscript
func _ready():
    var appsflyer = Engine.get_singleton("AppsFlyerPlugin")
    appsflyer.init("YOUR_DEV_KEY", "com.your.package.name")

    # Optional: set customer user ID
    appsflyer.setCustomerUserId("player_12345")

    # Track custom events
    appsflyer.trackEvent("af_purchase", '{"af_revenue":"9.99","af_currency":"USD"}')

    # Get attribution data
    appsflyer.getConversionData()
    appsflyer.connect("attribution_loaded", func(json): print(json))
```

## Building the AAR

```bash
cd GodotAppsFlyerPlugin
./gradlew assembleDebug assembleRelease
cp app/build/outputs/aar/app-debug.aar AppsFlyerPlugin-debug.aar
cp app/build/outputs/aar/app-release.aar AppsFlyerPlugin-release.aar
```

## Requirements

- Godot 4.2+
- Android SDK 24+ (minSdk), 35 (compileSdk)
- Kotlin 2.1.0+
- AppsFlyer SDK 6.15.1

## iOS

iOS support is planned. See `iOS_PLAN.md` for implementation details.

## License

MIT
