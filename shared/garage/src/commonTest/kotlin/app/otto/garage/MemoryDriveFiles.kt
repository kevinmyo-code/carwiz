package app.otto.garage

class MemoryDriveFiles : DriveFiles {
    val texts = mutableMapOf<String, String>()
    var writes = 0

    override suspend fun names(): List<String> = texts.keys.toList()

    override suspend fun read(name: String): String? = texts[name]

    override suspend fun write(name: String, text: String) {
        writes++
        texts[name] = text
    }

    override suspend fun delete(name: String) {
        texts.remove(name)
    }
}
