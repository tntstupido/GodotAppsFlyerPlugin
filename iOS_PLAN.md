# AppsFlyer iOS Plugin Plan

## Status: NOT YET IMPLEMENTED

## What's Needed

### 1. AppsFlyer iOS SDK
- SDK: `AppsFlyerFramework` (Swift Package or CocoaPods)
- Minimum iOS: 12.0 (align with Godot iOS export)
- Current version: 6.15.x (match Android)

### 2. Godot iOS Plugin Structure
Godot 4 iOS plugins use:
- `.xcframework` bundle with native Swift/Objective-C code
- Godot plugin registration via `GDExtension` or legacy plugin system
- iOS plugins are bundled into the Xcode export

### 3. Implementation Steps

#### a. Create Xcode Framework Project
```
GodotAppsFlyerPlugin/ios/
  AppsFlyerPlugin.xcodeproj
  Sources/
    AppsFlyerPlugin.swift
  Framework/
    AppsFlyerPlugin.xcframework
```

#### b. Swift Plugin Code
```swift
import Godot
import AppsFlyerLib

@GodotPlugin
class AppsFlyerPlugin: Plugin {
    func init(devKey: String, appId: String)
    func trackEvent(eventName: String, eventValues: String)
    func getAppsFlyerUID() -> String
    func getConversionData()
    // Same API as Android
}
```

#### c. Dependencies
- AppsFlyer SDK via SPM: `https://github.com/AppsFlyerSDK/AppsFlyerFramework`
- Add to Xcode project's Frameworks

#### d. Godot Export Integration
- Update `appsflyer_plugin.gd` `_get_ios_plist()` for Info.plist entries:
  - `AppsFlyerDevKey`
  - `appleAppID`
  - `UIApplicationSceneManifest` (if needed)
- Add xcframework to export via `_get_ios_frameworks()`

### 4. Build Process
```bash
# On macOS with Xcode installed
cd ios/
xcodebuild -project AppsFlyerPlugin.xcodeproj -scheme AppsFlyerPlugin -configuration Release -destination 'generic/platform=iOS' archive
xcodebuild -create-xcframework -output AppsFlyerPlugin.xcframework
```

### 5. Info.plist Entries (injected at export)
```xml
<key>AppsFlyerDevKey</key>
<string>$(APPSFLYER_DEV_KEY)</string>
<key>appleAppID</key>
<string>$(APPLE_APP_ID)</string>
<key>ATTTrackingEnabled</key>
<true/> <!-- If using ATT -->
```

### 6. ATT (App Tracking Transparency)
- iOS 14.5+ requires ATT prompt before IDFA access
- AppsFlyer can handle ATT automatically or manually
- Add `NSUserTrackingUsageDescription` to Info.plist

## Blockers
- Requires macOS + Xcode for build
- Godot 4 iOS plugin API is less mature than Android
- May need to use Godot's native iOS plugin bridge

## Next Steps
1. Decide on Godot iOS plugin approach (GDExtension vs legacy)
2. Create Xcode project on macOS
3. Implement Swift wrapper
4. Build xcframework
5. Update export plugin GDScript
6. Test on iOS device
