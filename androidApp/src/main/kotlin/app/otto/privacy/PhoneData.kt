package app.otto.privacy

fun interface PhoneData {
    suspend fun delete(): Boolean
}
