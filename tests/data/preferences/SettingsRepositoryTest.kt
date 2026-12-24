package com.nebulousprime26.mileage_tracker.data.preferences

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class SettingsRepositoryTest {
    @Test
    fun `automatic update checks default on and retain the saved choice`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = SettingsRepository(context)

        assertTrue(repository.automaticUpdateChecks.first())
        try {
            repository.setAutomaticUpdateChecks(false)
            assertFalse(SettingsRepository(context).automaticUpdateChecks.first())

            repository.setAutomaticUpdateChecks(true)
            assertTrue(SettingsRepository(context).automaticUpdateChecks.first())
        } finally {
            repository.setAutomaticUpdateChecks(true)
        }
    }
}
