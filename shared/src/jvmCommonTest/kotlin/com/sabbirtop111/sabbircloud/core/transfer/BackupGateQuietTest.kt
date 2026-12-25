package com.sabbirtop111.sabbircloud.core.transfer

import com.sabbirtop111.sabbircloud.core.network.NetworkStatus
import com.sabbirtop111.sabbircloud.domain.model.BackupHold
import com.sabbirtop111.sabbircloud.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupGateQuietTest {

    private fun quietPrefs(start: Int, end: Int) = UserPreferences(
        quietHoursEnabled = true,
        quietStartMinutes = start,
        quietEndMinutes = end
    )

    @Test
    fun `overnight window wraps past midnight`() {
        val prefs = quietPrefs(23 * 60, 7 * 60)
        assertTrue(BackupGate.isQuiet(prefs, 23 * 60))
        assertTrue(BackupGate.isQuiet(prefs, 0))
        assertTrue(BackupGate.isQuiet(prefs, 6 * 60 + 59))
        assertFalse(BackupGate.isQuiet(prefs, 7 * 60))
        assertFalse(BackupGate.isQuiet(prefs, 12 * 60))
    }

    @Test
    fun `same-day window works`() {
        val prefs = quietPrefs(13 * 60, 14 * 60)
        assertTrue(BackupGate.isQuiet(prefs, 13 * 60 + 30))
        assertFalse(BackupGate.isQuiet(prefs, 14 * 60))
    }

    @Test
    fun `equal start and end never quiet`() {
        val prefs = quietPrefs(600, 600)
        assertFalse(BackupGate.isQuiet(prefs, 600))
    }

    @Test
    fun `disabled quiet hours never hold`() {
        val prefs = UserPreferences(quietHoursEnabled = false)
        assertNull(BackupGate.hold(prefs, NetworkStatus.UNMETERED, charging = true, nowMinutes = 0))
    }

    @Test
    fun `quiet hold wins over charger and wifi holds`() {
        val prefs = quietPrefs(23 * 60, 7 * 60).copy(
            backupChargingOnly = true,
            backupWifiOnly = true
        )
        assertEquals(
            BackupHold.QUIET_HOURS,
            BackupGate.hold(prefs, NetworkStatus.METERED, charging = false, nowMinutes = 60)
        )
    }

    @Test
    fun `remaining minutes until quiet end`() {
        val prefs = quietPrefs(23 * 60, 7 * 60)
        assertEquals(60, BackupGate.quietRemainingMinutes(prefs, 6 * 60))
        assertEquals(7 * 60, BackupGate.quietRemainingMinutes(prefs, 0))
        assertEquals(0, BackupGate.quietRemainingMinutes(prefs, 12 * 60))
    }
}
