package com.zoroplay.app

import android.app.Application
import androidx.room.Room
import com.zoroplay.app.data.auth.AuthManager
import com.zoroplay.app.data.db.ZoroPlayDatabase
import com.zoroplay.app.data.listen.ListenTogetherClient
import com.zoroplay.app.data.lyrics.LrcLibClient
import com.zoroplay.app.data.update.AppUpdateChecker
import com.zoroplay.app.player.OfflineDownloadManager
import com.zoroplay.app.player.StreamHeaderRegistry
import com.zoroplay.app.ui.theme.AppearancePreferences
import com.zoroplay.app.ui.theme.NotRecommendStore
import com.zoroplay.app.ui.theme.SearchHistoryStore
import com.zoroplay.innertube.InnerTube

class ZoroPlayApp : Application() {
    lateinit var database: ZoroPlayDatabase
        private set
    lateinit var authManager: AuthManager
        private set
    lateinit var appearancePrefs: AppearancePreferences
        private set
    lateinit var searchHistory: SearchHistoryStore
        private set
    lateinit var notRecommendStore: NotRecommendStore
        private set
    lateinit var innerTube: InnerTube
        private set
    lateinit var lrcLib: LrcLibClient
        private set
    lateinit var downloads: OfflineDownloadManager
        private set
    lateinit var listenClient: ListenTogetherClient
        private set
    lateinit var updateChecker: AppUpdateChecker
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            this,
            ZoroPlayDatabase::class.java,
            "zoroplay.db"
        )
            .addMigrations(ZoroPlayDatabase.MIGRATION_1_2)
            .build()

        authManager = AuthManager(this)
        appearancePrefs = AppearancePreferences(this)
        StreamHeaderRegistry.safePlaybackMode = appearancePrefs.state.value.safePlaybackMode
        searchHistory = SearchHistoryStore(this)
        notRecommendStore = NotRecommendStore(this)
        val initial = authManager.session.value

        innerTube = InnerTube().apply {
            cookie = initial.cookie
            visitorData = initial.visitorData
            poToken = initial.poToken
            authorizationProvider = { origin -> authManager.buildSapisidHash(origin) }
            onVisitorDataUpdated = { fresh -> authManager.updateVisitorData(fresh) }
        }

        lrcLib = LrcLibClient()
        downloads = OfflineDownloadManager(
            context = this,
            innerTube = innerTube,
            dao = database.musicDao()
        )
        listenClient = ListenTogetherClient()
        updateChecker = AppUpdateChecker()
    }
}
