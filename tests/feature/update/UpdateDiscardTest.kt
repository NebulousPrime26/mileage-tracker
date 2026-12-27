package com.nebulousprime26.mileage_tracker.feature.update

import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateDiscardTest {
    @get:Rule val cache = TemporaryFolder()
    private val release = UpdateRelease(6, "0.0.6", "v0.0.6", "", 1, "")

    @Test
    fun `discard removes only the finished APK even if cleanup is repeated`() = runBlocking {
        val apk = cache.newFile("finished.apk")
        val other = cache.newFile("other.apk")
        val update = DownloadedUpdate(release, apk)

        update.discard()
        update.discard()

        assertFalse(apk.exists())
        assertTrue(other.exists())
    }

    @Test
    fun `dismissal discards a pending install but leaves active transfers and installs alone`() {
        val update = DownloadedUpdate(release, cache.newFile())

        assertEquals(update, UpdateState.Ready(update).downloadToDiscard)
        assertEquals(update, UpdateState.InstallPermissionRequired(update).downloadToDiscard)
        assertEquals(update, UpdateState.DiscardFailed(update).downloadToDiscard)
        assertNull(UpdateState.Downloading(release, 0).downloadToDiscard)
        assertNull(UpdateState.Installing.downloadToDiscard)
        assertNull(UpdateState.Discarding(update).downloadToDiscard)
    }
}
