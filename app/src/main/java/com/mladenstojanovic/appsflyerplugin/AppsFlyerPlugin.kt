package com.mladenstojanovic.appsflyerplugin

import android.app.Activity
import android.content.pm.PackageManager
import android.util.Log
import android.view.View
import com.appsflyer.AppsFlyerLib
import com.appsflyer.attribution.AppsFlyerRequestListener
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot

@Suppress("unused")
class AppsFlyerPlugin(godot: Godot) : GodotPlugin(godot) {

    companion object {
        private const val TAG = "AppsFlyerPlugin"
        private const val META_DEV_KEY = "com.appsflyer.AFDevKey"

        init {
            Log.d(TAG, "AppsFlyerPlugin class loaded (static init)")
        }
    }

    init {
        Log.d(TAG, "AppsFlyerPlugin instance created")
    }

    private var isInitialized = false
    private var appsFlyerLib: AppsFlyerLib? = null
    private var resolvedDevKey: String = ""

    override fun getPluginName(): String {
        return "AppsFlyerPlugin"
    }

    override fun getPluginSignals(): Set<SignalInfo> {
        return setOf(
            SignalInfo("init_success"),
            SignalInfo("init_failed", String::class.java),
            SignalInfo("attribution_loaded", String::class.java),
            SignalInfo("attribution_failed", String::class.java),
        )
    }

    override fun onMainCreate(activity: Activity?): View? {
        Log.d(TAG, "AppsFlyerPlugin onMainCreate called")
        if (activity == null) return null

        val devKey = resolveDevKey(activity)
        if (devKey.isEmpty()) {
            Log.w(TAG, "AppsFlyer dev key not found in manifest. Call init(devKey, appId) from GDScript.")
        } else {
            resolvedDevKey = devKey
            Log.d(TAG, "AppsFlyer dev key loaded from manifest")
        }

        return null
    }

    private fun resolveDevKey(activity: Activity): String {
        try {
            val appInfo = activity.packageManager.getApplicationInfo(activity.packageName, PackageManager.GET_META_DATA)
            val metadata = appInfo.metaData
            if (metadata != null && metadata.containsKey(META_DEV_KEY)) {
                return metadata.getString(META_DEV_KEY)?.trim().orEmpty()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read AppsFlyer dev key from manifest", e)
        }
        return ""
    }

    private fun emitSignalSafe(signalName: String, vararg args: Any?) {
        try {
            emitSignal(signalName, *args)
        } catch (e: Exception) {
            Log.e(TAG, "emitSignal failed for $signalName", e)
        }
    }

    @UsedByGodot
    fun init(devKey: String, appId: String) {
        Log.d(TAG, "AppsFlyer init called: devKey=${devKey.take(4)}****, appId=$appId")

        val activity = getActivity() ?: run {
            Log.e(TAG, "init failed: activity is null")
            emitSignalSafe("init_failed", "Activity not available")
            return
        }

        val effectiveDevKey = if (devKey.isNotEmpty()) devKey else resolvedDevKey
        if (effectiveDevKey.isEmpty()) {
            Log.e(TAG, "init failed: no dev key provided")
            emitSignalSafe("init_failed", "Dev key is required")
            return
        }

        if (isInitialized) {
            Log.w(TAG, "AppsFlyer already initialized")
            return
        }

        appsFlyerLib = AppsFlyerLib.getInstance()
        appsFlyerLib!!.init(effectiveDevKey, null, activity)
        appsFlyerLib!!.start(activity, effectiveDevKey, object : AppsFlyerRequestListener {
            override fun onSuccess() {
                Log.d(TAG, "AppsFlyer start succeeded")
                isInitialized = true
                activity.runOnUiThread {
                    emitSignalSafe("init_success")
                }
            }

            override fun onError(errorCode: Int, errorDesc: String) {
                Log.e(TAG, "AppsFlyer start failed: code=$errorCode, desc=$errorDesc")
                isInitialized = true
                activity.runOnUiThread {
                    emitSignalSafe("init_failed", "Code: $errorCode, $errorDesc")
                }
            }
        })
    }

    @UsedByGodot
    fun trackEvent(eventName: String, eventValues: String) {
        Log.d(TAG, "trackEvent called: eventName=$eventName")

        if (!isInitialized) {
            Log.w(TAG, "trackEvent ignored: AppsFlyer not initialized")
            return
        }

        val activity = getActivity() ?: run {
            Log.e(TAG, "trackEvent failed: activity is null")
            return
        }

        val values = if (eventValues.isNotEmpty()) {
            try {
                val json = org.json.JSONObject(eventValues)
                val map = mutableMapOf<String, Any>()
                json.keys().forEach { key ->
                    map[key] = json.get(key)
                }
                map
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse eventValues JSON, using empty map", e)
                emptyMap()
            }
        } else {
            emptyMap()
        }

        val act = getActivity() ?: return
        appsFlyerLib!!.logEvent(act, eventName, values, object : AppsFlyerRequestListener {
            override fun onSuccess() {
                Log.d(TAG, "logEvent success: $eventName")
            }

            override fun onError(errorCode: Int, errorDesc: String) {
                Log.e(TAG, "logEvent failed: $eventName, code=$errorCode, desc=$errorDesc")
            }
        })
    }

    @UsedByGodot
    fun getAppsFlyerUID(): String {
        val act = getActivity() ?: return ""
        return appsFlyerLib?.getAppsFlyerUID(act) ?: ""
    }

    @UsedByGodot
    fun stop(isStopped: Boolean) {
        Log.d(TAG, "stop called: isStopped=$isStopped")
        val act = getActivity() ?: return
        appsFlyerLib?.stop(isStopped, act)
    }

    @UsedByGodot
    fun setCustomerUserId(id: String) {
        Log.d(TAG, "setCustomerUserId called: $id")
        appsFlyerLib?.setCustomerUserId(id)
    }

    @UsedByGodot
    fun anonymizeUser(isAnonymized: Boolean) {
        Log.d(TAG, "anonymizeUser called: $isAnonymized")
        appsFlyerLib?.anonymizeUser(isAnonymized)
    }

    @UsedByGodot
    fun getConversionData() {
        Log.d(TAG, "getConversionData called")

        val activity = getActivity() ?: run {
            emitSignalSafe("attribution_failed", "Activity not available")
            return
        }

        appsFlyerLib?.registerConversionListener(activity, object : com.appsflyer.AppsFlyerConversionListener {
            override fun onConversionDataSuccess(data: MutableMap<String, Any>) {
                val status = data["af_status"]?.toString() ?: "unknown"
                if (status == "Non-organic") {
                    val mediaSource = data["media_source"]?.toString() ?: "unknown"
                    val campaign = data["campaign"]?.toString() ?: "unknown"
                    Log.d(TAG, "Attribution: media_source=$mediaSource, campaign=$campaign")
                } else {
                    Log.d(TAG, "Organic install")
                }

                val json = try {
                    val stringMap = data.mapValues { it.value.toString() }
                    org.json.JSONObject(stringMap).toString()
                } catch (e: Exception) {
                    "{}"
                }
                activity.runOnUiThread {
                    emitSignalSafe("attribution_loaded", json)
                }
            }

            override fun onConversionDataFail(error: String) {
                Log.e(TAG, "onConversionDataFail: $error")
                activity.runOnUiThread {
                    emitSignalSafe("attribution_failed", error)
                }
            }

            override fun onAppOpenAttribution(data: MutableMap<String, String>) {
                Log.d(TAG, "onAppOpenAttribution: $data")
            }

            override fun onAttributionFailure(error: String) {
                Log.e(TAG, "onAttributionFailure: $error")
            }
        })
    }
}
