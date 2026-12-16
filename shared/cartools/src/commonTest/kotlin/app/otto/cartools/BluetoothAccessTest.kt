package app.otto.cartools

import app.otto.garage.RadioPermission
import kotlin.test.Test
import kotlin.test.assertEquals

class BluetoothAccessTest {
    @Test
    fun aRefusedPermissionCanOnlyBeGivenInSettings() {
        assertEquals(BluetoothAccess.InSettings, bluetoothAccess(RadioPermission.Refused))
    }

    @Test
    fun anAllowedPermissionIsAllowed() {
        assertEquals(BluetoothAccess.Allowed, bluetoothAccess(RadioPermission.Allowed))
    }

    @Test
    fun aPermissionNotAskedYetCanBeAskedAgain() {
        assertEquals(BluetoothAccess.AskAgain, bluetoothAccess(RadioPermission.NotAsked))
    }
}
