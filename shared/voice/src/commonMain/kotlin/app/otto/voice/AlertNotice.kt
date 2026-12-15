package app.otto.voice

fun interface AlertNotice {
    fun repost(why: AlertUnsaid)

    fun joined(newer: AlertNotice): AlertNotice = newer
}
