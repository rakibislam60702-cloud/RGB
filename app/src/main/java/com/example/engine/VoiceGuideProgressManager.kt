package com.example.engine

import android.content.Context

interface VoiceGuideProgressStorage {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getStringSet(key: String): Set<String>
    fun putStringSet(key: String, value: Set<String>)
}

class SharedPreferencesVoiceGuideProgressStorage(
    context: Context
) : VoiceGuideProgressStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        return runCatching { prefs.getBoolean(key, defaultValue) }.getOrDefault(defaultValue)
    }

    override fun putBoolean(key: String, value: Boolean) {
        runCatching { prefs.edit().putBoolean(key, value).apply() }
    }

    override fun getInt(key: String, defaultValue: Int): Int {
        return runCatching { prefs.getInt(key, defaultValue) }.getOrDefault(defaultValue)
    }

    override fun putInt(key: String, value: Int) {
        runCatching { prefs.edit().putInt(key, value).apply() }
    }

    override fun getStringSet(key: String): Set<String> {
        return runCatching { prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet() }.getOrDefault(emptySet())
    }

    override fun putStringSet(key: String, value: Set<String>) {
        runCatching { prefs.edit().putStringSet(key, value).apply() }
    }

    companion object {
        private const val PREFS_NAME = "zara_smart_voice_guide_progress"
    }
}

class InMemoryVoiceGuideProgressStorage : VoiceGuideProgressStorage {
    private val booleans = mutableMapOf<String, Boolean>()
    private val ints = mutableMapOf<String, Int>()
    private val sets = mutableMapOf<String, Set<String>>()

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = booleans[key] ?: defaultValue
    override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun getStringSet(key: String): Set<String> = sets[key]?.toSet() ?: emptySet()
    override fun putStringSet(key: String, value: Set<String>) { sets[key] = value.toSet() }
}

class VoiceGuideProgressManager(
    private val storage: VoiceGuideProgressStorage
) {
    constructor(context: Context) : this(SharedPreferencesVoiceGuideProgressStorage(context))

    fun isGuideCompleted(): Boolean {
        return storage.getBoolean(KEY_GUIDE_COMPLETED, false)
    }

    fun markStepVisited(step: VoiceGuideStep) {
        storage.putInt(KEY_LAST_STEP_INDEX, step.ordinal)
    }

    fun markStepCompleted(step: VoiceGuideStep) {
        val updated = storage.getStringSet(KEY_COMPLETED_STEPS).toMutableSet()
        updated.add(step.name)
        storage.putStringSet(KEY_COMPLETED_STEPS, updated)
    }

    fun completedStepNames(): Set<String> {
        return storage.getStringSet(KEY_COMPLETED_STEPS)
    }

    fun lastStepIndex(): Int {
        return storage.getInt(KEY_LAST_STEP_INDEX, 0).coerceIn(0, VoiceGuideStep.entries.lastIndex)
    }

    fun markGuideCompleted() {
        storage.putBoolean(KEY_GUIDE_COMPLETED, true)
    }

    fun clearActiveSessionProgressForReplay() {
        storage.putInt(KEY_LAST_STEP_INDEX, 0)
    }

    fun resetAllProgress() {
        storage.putBoolean(KEY_GUIDE_COMPLETED, false)
        storage.putInt(KEY_LAST_STEP_INDEX, 0)
        storage.putStringSet(KEY_COMPLETED_STEPS, emptySet())
    }

    companion object {
        private const val KEY_GUIDE_COMPLETED = "voice_guide_completed"
        private const val KEY_LAST_STEP_INDEX = "voice_guide_last_step_index"
        private const val KEY_COMPLETED_STEPS = "voice_guide_completed_steps"
    }
}
