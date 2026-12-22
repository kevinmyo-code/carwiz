package app.otto.voice

fun ModelRequest.latestUserWords(): String = conversation.filterIsInstance<ModelMessage.UserSaid>().last().text
