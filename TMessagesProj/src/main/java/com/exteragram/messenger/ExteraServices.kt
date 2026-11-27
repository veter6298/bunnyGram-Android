/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

@file:JvmName("ExteraServices")

package app.bunnygram.messenger

import app.bunnygram.messenger.adblock.backend.AdBlockManager
import app.bunnygram.messenger.api.ApiController
import app.bunnygram.messenger.icons.IconManager
import app.bunnygram.messenger.plugins.PluginsConstants
import app.bunnygram.messenger.plugins.PluginsController
import app.bunnygram.messenger.utils.network.RemoteUtils
import org.telegram.messenger.ApplicationLoader
import java.util.concurrent.atomic.AtomicBoolean

private val servicesStarted = AtomicBoolean(false)

internal fun startServices() {
    if (!servicesStarted.compareAndSet(false, true)) return
    ApiController.init()
    RemoteUtils.init()
    PluginsController.getInstance().init(pluginsSafeMode) {
        PluginsController.getInstance().executeOnAppEvent(PluginsConstants.APP_START)
        if (!ApplicationLoader.mainInterfacePaused) {
            PluginsController.getInstance().executeOnAppEvent(PluginsConstants.APP_RESUME)
        }
    }
    AdBlockManager.preload()
    IconManager.prefetchCustomPacks()
}
