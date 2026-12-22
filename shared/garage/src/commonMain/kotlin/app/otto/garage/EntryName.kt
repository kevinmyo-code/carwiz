package app.otto.garage

import app.otto.model.ServiceEntry
import kotlin.jvm.JvmInline

@JvmInline
value class EntryName(val value: String)

val ServiceEntry.entryName: EntryName get() = EntryName(entryText(this))

val EntryName.entry: ServiceEntry?
    get() = try {
        recordJson.decodeFromString(ServiceEntryRecord.serializer(), value).entry()
    } catch (_: IllegalArgumentException) {
        null
    }
