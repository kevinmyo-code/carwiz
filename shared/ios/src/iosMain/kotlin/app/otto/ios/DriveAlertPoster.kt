package app.otto.ios

interface DriveAlertPoster {
    fun post(notice: DriveAlertNotice)

    fun takeDown(slot: String)
}
