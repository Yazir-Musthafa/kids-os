package com.kidsos.launcher

import android.app.Application
import com.kidsos.launcher.data.preferences.KidsPrefsStore
import com.kidsos.launcher.data.repository.CuratedContentRepository
import com.kidsos.launcher.data.repository.LocalAssignmentRepository
import com.kidsos.launcher.domain.repository.AssignmentRepository
import com.kidsos.launcher.system.SystemEnforcer

class KidsLauncherApp : Application() {

    lateinit var prefsStore: KidsPrefsStore
        private set
    lateinit var assignmentRepository: AssignmentRepository
        private set
    lateinit var curatedContentRepository: CuratedContentRepository
        private set
    lateinit var systemEnforcer: SystemEnforcer
        private set

    override fun onCreate() {
        super.onCreate()
        prefsStore = KidsPrefsStore(this)
        assignmentRepository = LocalAssignmentRepository(this)
        curatedContentRepository = CuratedContentRepository(this)
        systemEnforcer = SystemEnforcer(this, prefsStore)
        systemEnforcer.ensureSystemProvisioning()
    }
}
