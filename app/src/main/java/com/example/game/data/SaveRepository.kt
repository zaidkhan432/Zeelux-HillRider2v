package com.example.game.data

import android.content.Context
import com.example.game.model.GameSaveData
import com.example.game.model.UpgradeType
import org.json.JSONArray
import org.json.JSONObject

class SaveRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameSaveData {
        val raw = prefs.getString(KEY_SAVE_JSON, null) ?: return GameSaveData()
        return runCatching {
            val obj = JSONObject(raw)
            val unlockedVehicles = buildSet {
                val arr = obj.optJSONArray("unlockedVehicles")
                if (arr != null) {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
                add("dirt_bike")
                add("offroad_jeep")
            }
            val unlockedWorlds = buildSet {
                val arr = obj.optJSONArray("unlockedWorldIds")
                if (arr != null) {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
                add("green_hills")
            }
            val upgradesMap = mutableMapOf<String, Map<UpgradeType, Int>>()
            obj.optJSONObject("upgrades")?.let { upObj ->
                val vKeys = upObj.keys()
                while (vKeys.hasNext()) {
                    val vid = vKeys.next()
                    val vObj = upObj.optJSONObject(vid) ?: continue
                    val inner = mutableMapOf<UpgradeType, Int>()
                    UpgradeType.entries.forEach { t ->
                        val lvl = vObj.optInt(t.name, 0)
                        if (lvl > 0) inner[t] = lvl
                    }
                    if (inner.isNotEmpty()) upgradesMap[vid] = inner
                }
            }
            val completedMap = mutableMapOf<String, Int>()
            obj.optJSONObject("completedLevels")?.let { cObj ->
                val keys = cObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    completedMap[k] = cObj.optInt(k, 0)
                }
            }
            val bestDistMap = mutableMapOf<String, Int>()
            obj.optJSONObject("bestDistances")?.let { dObj ->
                val keys = dObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    bestDistMap[k] = dObj.optInt(k, 0)
                }
            }
            val highScoresMap = mutableMapOf<String, Int>()
            obj.optJSONObject("highScores")?.let { hObj ->
                val keys = hObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    highScoresMap[k] = hObj.optInt(k, 0)
                }
            }

            GameSaveData(
                coins = obj.optInt("coins", 1200).coerceAtLeast(0),
                unlockedVehicles = unlockedVehicles,
                selectedVehicleId = obj.optString("selectedVehicleId", "offroad_jeep"),
                upgrades = upgradesMap,
                completedLevels = completedMap,
                bestDistances = bestDistMap,
                highScores = highScoresMap,
                unlockedWorldIds = unlockedWorlds,
                musicVolume = obj.optDouble("musicVolume", 0.45).toFloat().coerceIn(0f, 1f),
                sfxVolume = obj.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                tiltControlsEnabled = obj.optBoolean("tiltControlsEnabled", false),
                tiltSensitivity = obj.optDouble("tiltSensitivity", 1.0).toFloat().coerceIn(0.4f, 1.8f),
                showAirButtons = obj.optBoolean("showAirButtons", true)
            )
        }.getOrElse { GameSaveData() }
    }

    fun save(data: GameSaveData) {
        val obj = JSONObject().apply {
            put("coins", data.coins)
            put("unlockedVehicles", JSONArray(data.unlockedVehicles.toList()))
            put("selectedVehicleId", data.selectedVehicleId)
            put("unlockedWorldIds", JSONArray(data.unlockedWorldIds.toList()))
            put("musicVolume", data.musicVolume.toDouble())
            put("sfxVolume", data.sfxVolume.toDouble())
            put("tiltControlsEnabled", data.tiltControlsEnabled)
            put("tiltSensitivity", data.tiltSensitivity.toDouble())
            put("showAirButtons", data.showAirButtons)

            val upObj = JSONObject()
            data.upgrades.forEach { (vid, map) ->
                val inner = JSONObject()
                map.forEach { (t, lvl) -> inner.put(t.name, lvl) }
                upObj.put(vid, inner)
            }
            put("upgrades", upObj)

            val compObj = JSONObject()
            data.completedLevels.forEach { (k, v) -> compObj.put(k, v) }
            put("completedLevels", compObj)

            val distObj = JSONObject()
            data.bestDistances.forEach { (k, v) -> distObj.put(k, v) }
            put("bestDistances", distObj)

            val hiObj = JSONObject()
            data.highScores.forEach { (k, v) -> hiObj.put(k, v) }
            put("highScores", hiObj)
        }
        prefs.edit().putString(KEY_SAVE_JSON, obj.toString()).apply()
    }

    fun reset(): GameSaveData {
        prefs.edit().remove(KEY_SAVE_JSON).apply()
        return GameSaveData()
    }

    companion object {
        private const val PREFS_NAME = "zeelux_hillrider_save"
        private const val KEY_SAVE_JSON = "save_v1"
    }
}
