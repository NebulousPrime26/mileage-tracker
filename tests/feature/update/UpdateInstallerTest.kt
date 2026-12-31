package com.nebulousprime26.mileage_tracker.feature.update

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class UpdateInstallerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @After
    fun clearStatus() {
        UpdateInstaller.publishStatus(null)
    }

    @Test
    fun `opening Android confirmation closes the Mileage update dialog`() {
        val viewModel = UpdateViewModel(app, SavedStateHandle())
        viewModel.openUpdateDialog()
        assertTrue(viewModel.dialogVisible.value)
        val confirmation = Intent("android.intent.action.CONFIRM_INSTALL")
        val callback = result(PackageInstaller.STATUS_PENDING_USER_ACTION).putExtra(
            Intent.EXTRA_INTENT,
            confirmation,
        )

        UpdateInstallReceiver().onReceive(app, callback)
        shadowOf(Looper.getMainLooper()).idle()

        assertIs<InstallationStatus.ConfirmationRequired>(UpdateInstaller.status.value)
        val launched = assertNotNull(shadowOf(app).nextStartedActivity)
        assertEquals(confirmation.action, launched.action)
        assertTrue(launched.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertFalse(viewModel.dialogVisible.value)
    }

    @Test
    fun `unable to open Android confirmation leaves the update error visible`() {
        val viewModel = UpdateViewModel(app, SavedStateHandle())
        viewModel.openUpdateDialog()
        val context = object : ContextWrapper(app) {
            override fun startActivity(intent: Intent) {
                throw ActivityNotFoundException("No installer available")
            }
        }
        val callback = result(PackageInstaller.STATUS_PENDING_USER_ACTION)
            .putExtra(Intent.EXTRA_INTENT, Intent("android.intent.action.CONFIRM_INSTALL"))

        UpdateInstallReceiver().onReceive(context, callback)
        shadowOf(Looper.getMainLooper()).idle()

        val error = assertIs<UpdateState.Failed>(viewModel.state.value)
        assertEquals("No installer available", error.diagnostic)
        assertTrue(viewModel.dialogVisible.value)
    }

    @Test
    fun `missing confirmation is reported as an invalid installation`() {
        UpdateInstallReceiver().onReceive(
            app,
            result(PackageInstaller.STATUS_PENDING_USER_ACTION),
        )

        val failure = assertIs<InstallationStatus.Failed>(UpdateInstaller.status.value)
        assertEquals(PackageInstaller.STATUS_FAILURE_INVALID, failure.code)
        assertEquals("Installer confirmation intent is missing", failure.diagnostic)
    }

    @Test
    fun `cancelled installation replaces pending confirmation with its failure`() {
        UpdateInstaller.publishStatus(
            InstallationStatus.ConfirmationRequired(Intent("confirm"))
        )

        UpdateInstallReceiver().onReceive(
            app,
            result(PackageInstaller.STATUS_FAILURE_ABORTED).putExtra(
                PackageInstaller.EXTRA_STATUS_MESSAGE,
                "Installation cancelled",
            ),
        )

        val failure = assertIs<InstallationStatus.Failed>(UpdateInstaller.status.value)
        assertEquals(PackageInstaller.STATUS_FAILURE_ABORTED, failure.code)
        assertEquals("Installation cancelled", failure.diagnostic)
    }

    @Test
    fun `installer failure after handoff shows the reason until dismissed`() {
        val viewModel = UpdateViewModel(app, SavedStateHandle())
        UpdateInstaller.publishStatus(InstallationStatus.ConfirmationRequired(Intent("confirm")))
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(viewModel.dialogVisible.value)

        UpdateInstallReceiver().onReceive(
            app,
            result(PackageInstaller.STATUS_FAILURE_STORAGE).putExtra(
                PackageInstaller.EXTRA_STATUS_MESSAGE, "Not enough storage",
            ),
        )
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(viewModel.dialogVisible.value)
        assertEquals("Not enough storage", assertIs<UpdateState.Failed>(viewModel.state.value).diagnostic)
        viewModel.dismissUpdateDialog()
        assertFalse(viewModel.dialogVisible.value)
        assertNull(UpdateInstaller.status.value)
    }

    @Test
    fun `successful installation replaces pending confirmation`() {
        UpdateInstaller.publishStatus(
            InstallationStatus.ConfirmationRequired(Intent("confirm"))
        )

        UpdateInstallReceiver().onReceive(
            app,
            result(PackageInstaller.STATUS_SUCCESS),
        )

        assertEquals(InstallationStatus.Installed, UpdateInstaller.status.value)
    }

    @Test
    fun `callback without a status cannot report success`() {
        val failure = assertIs<InstallationStatus.Failed>(
            UpdateInstaller.readStatus(Intent())
        )

        assertEquals(PackageInstaller.STATUS_FAILURE, failure.code)
        assertTrue(failure.diagnostic.isNotBlank())
    }

    private fun result(status: Int) =
        Intent().putExtra(PackageInstaller.EXTRA_STATUS, status)
}
