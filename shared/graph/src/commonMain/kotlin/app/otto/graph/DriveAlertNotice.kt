package app.otto.graph

import app.otto.garage.DriveAlert
import app.otto.voice.AlertNotice
import app.otto.voice.AlertUnsaid

internal class DriveAlertNotice(val alert: DriveAlert, private val post: (DriveAlert, AlertUnsaid) -> Unit) : AlertNotice {
    override fun repost(why: AlertUnsaid) = post(alert, why)

    override fun joined(newer: AlertNotice): AlertNotice {
        if (newer !is DriveAlertNotice || alert !is DriveAlert.NewCodes || newer.alert !is DriveAlert.NewCodes) return newer
        val renewed = newer.alert.codes.map { it.code }.toSet()
        return DriveAlertNotice(DriveAlert.NewCodes(alert.codes.filterNot { it.code in renewed } + newer.alert.codes), post)
    }
}
