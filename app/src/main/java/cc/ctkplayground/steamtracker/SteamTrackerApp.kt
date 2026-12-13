package cc.ctkplayground.steamtracker

import android.app.Application
import android.content.res.Resources
import cc.ctkplayground.steamtracker.data.AppContainer
import cc.ctkplayground.steamtracker.data.CopyOverrides
import cc.ctkplayground.steamtracker.data.CopyResources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SteamTrackerApp : Application() {
    lateinit var container: AppContainer
        private set

    private val copyResources = CopyResources.Holder()

    override fun getResources(): Resources = copyResources.wrap(super.getResources())

    override fun onCreate() {
        super.onCreate()
        CopyOverrides.load(this)
        container = AppContainer(this)
        // Fetch admin copy in the background; it applies from the next launch.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            CopyOverrides.refresh(this@SteamTrackerApp, container.apiClient.httpClient)
        }
    }
}
