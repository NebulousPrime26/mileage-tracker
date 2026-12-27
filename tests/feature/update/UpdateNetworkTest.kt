package com.nebulousprime26.mileage_tracker.feature.update

import android.net.NetworkCapabilities
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [28])
class UpdateNetworkTest {
    @Test
    fun `manual checks accept validated Wi-Fi and mobile data`() {
        assertTrue(wifi().hasValidatedInternet())
        val cellular = wifi().removeTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
        assertTrue(cellular.hasValidatedInternet())
    }

    @Test
    fun `manual checks skip missing and unvalidated connections`() {
        val offline: NetworkCapabilities? = null
        assertFalse(offline.hasValidatedInternet())
        assertFalse(wifi().removeCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED).hasValidatedInternet())
        assertFalse(wifi().removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).hasValidatedInternet())
    }

    @Test
    fun `automatic check requires validated Wi-Fi internet`() {
        assertTrue(wifi().hasWifiInternet())
    }

    @Test
    fun `offline and unvalidated Wi-Fi skip automatic checks`() {
        val offline: NetworkCapabilities? = null
        assertFalse(offline.hasWifiInternet())
        assertFalse(
            wifi().removeCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                .hasWifiInternet()
        )
        assertFalse(
            wifi().removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .hasWifiInternet()
        )
    }

    @Test
    fun `cellular is never used for automatic checks`() {
        assertFalse(
            wifi().removeTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .hasWifiInternet()
        )
        assertFalse(
            wifi().addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .hasWifiInternet()
        )
    }

    private fun wifi() = NetworkCapabilities()
        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
