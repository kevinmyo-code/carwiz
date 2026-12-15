package app.otto.voice

class RaisedAlert(val alert: CarAlert, private val repost: (AlertUnsaid) -> Unit) {
    fun unsaid(why: AlertUnsaid) = repost(why)
}
