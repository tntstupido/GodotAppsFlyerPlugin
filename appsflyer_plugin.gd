@tool
extends EditorPlugin

const PLUGIN_NAME := "AppsFlyerPlugin"
const APPSFLYER_ANDROID_DEV_KEY := "ovc38S77cVuxPyxaq9ZSBg"
const APPSFLYER_APP_ID := ""

var export_plugin: AppsFlyerExportPlugin

func _enter_tree() -> void:
	export_plugin = AppsFlyerExportPlugin.new()
	add_export_plugin(export_plugin)

func _exit_tree() -> void:
	remove_export_plugin(export_plugin)
	export_plugin = null


# ---------------------------------------------------------------------------
# Export plugin
# ---------------------------------------------------------------------------
class AppsFlyerExportPlugin extends EditorExportPlugin:
	func _get_name() -> String:
		return PLUGIN_NAME

	func _supports_platform(platform: EditorExportPlatform) -> bool:
		return platform is EditorExportPlatformAndroid or _is_ios_platform(platform)

	func _get_android_libraries(platform: EditorExportPlatform, debug: bool) -> PackedStringArray:
		if debug:
			return PackedStringArray(["res://addons/appsflyer_plugin/AppsFlyerPlugin-debug.aar"])
		return PackedStringArray(["res://addons/appsflyer_plugin/AppsFlyerPlugin-release.aar"])

	func _get_android_dependencies(platform: EditorExportPlatform, debug: bool) -> PackedStringArray:
		return PackedStringArray([
			"com.appsflyer:af-android-sdk:6.15.1",
			"com.android.installreferrer:installreferrer:2.2"
		])

	func _get_android_maven_repos(platform: EditorExportPlatform, debug: bool) -> PackedStringArray:
		return PackedStringArray([
			"https://repo1.maven.org/maven2/"
		])

	func _get_android_manifest_application_element_contents(platform: EditorExportPlatform, debug: bool) -> String:
		var dev_key := _get_setting_with_fallback("appsflyer/android/dev_key", "", APPSFLYER_ANDROID_DEV_KEY)
		return (
			'\t\t<meta-data\n'
			+ '\t\t\tandroid:name="com.appsflyer.AFDevKey"\n'
			+ '\t\t\tandroid:value="' + dev_key + '" />\n'
		)

	func _get_android_permissions(platform: EditorExportPlatform, debug: bool) -> PackedStringArray:
		return PackedStringArray([
			"android.permission.INTERNET",
			"android.permission.ACCESS_NETWORK_STATE"
		])

	func _get_export_options(platform: EditorExportPlatform) -> Array[Dictionary]:
		return [
			{
				"option": {
					"name": "appsflyer/android/dev_key",
					"type": TYPE_STRING,
				},
				"default_value": APPSFLYER_ANDROID_DEV_KEY,
			},
			{
				"option": {
					"name": "appsflyer/app_id",
					"type": TYPE_STRING,
				},
				"default_value": APPSFLYER_APP_ID,
			},
		]

	func _is_ios_platform(platform: EditorExportPlatform) -> bool:
		return platform.get_class().contains("iOS")

	func _get_ios_plist(platform: EditorExportPlatform, debug: bool) -> PackedStringArray:
		return PackedStringArray([
			"<!-- AppsFlyer iOS framework will be added in future version -->"
		])

	func _get_setting_with_fallback(primary_setting: String, fallback_setting: String, default_value: String) -> String:
		var primary_value := _read_setting(primary_setting)
		if primary_value != "":
			return primary_value
		if fallback_setting != "":
			var fallback_value := _read_setting(fallback_setting)
			if fallback_value != "":
				return fallback_value
		return default_value

	func _read_setting(setting_name: String) -> String:
		if not ProjectSettings.has_setting(setting_name):
			return ""
		var configured := str(ProjectSettings.get_setting(setting_name))
		return configured.strip_edges()
