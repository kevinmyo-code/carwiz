package app.otto.voice

data class UserTurn(val count: Int, val said: String?, val ottoSpoke: Boolean, val lines: List<String>)
