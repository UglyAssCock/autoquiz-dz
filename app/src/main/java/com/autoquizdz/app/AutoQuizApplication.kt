package com.autoquizdz.app

import android.app.Application
import com.autoquizdz.app.ads.AdManager
import com.autoquizdz.app.data.local.AutoQuizDatabase
import com.autoquizdz.app.data.preferences.UserPreferencesRepository
import com.autoquizdz.app.data.repository.AutoQuizRepository
import com.autoquizdz.app.notifications.ReminderScheduler
import com.autoquizdz.app.voice.VoiceLearningController

class AutoQuizApplication : Application() {

    lateinit var database: AutoQuizDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var repository: AutoQuizRepository
        private set

    lateinit var adManager: AdManager
        private set

    lateinit var voiceController: VoiceLearningController
        private set

    override fun onCreate() {
        super.onCreate()
        database = AutoQuizDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        repository = AutoQuizRepository(
            appContext = this,
            dao = database.appDao(),
            prefs = preferencesRepository,
        )
        adManager = AdManager(this).also {
            it.registerLifecycleHooks()
        }
        voiceController = VoiceLearningController(this)
        ReminderScheduler.ensureChannel(this)
    }

    override fun onTerminate() {
        voiceController.shutdown()
        super.onTerminate()
    }
}
