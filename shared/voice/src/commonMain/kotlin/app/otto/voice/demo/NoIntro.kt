package app.otto.voice.demo

import app.otto.voice.IntroBook

object NoIntro : IntroBook {
    override suspend fun due(): Boolean = false

    override suspend fun introduced() = Unit
}
