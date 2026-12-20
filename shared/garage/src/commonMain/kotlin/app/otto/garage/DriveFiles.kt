package app.otto.garage

const val DRIVE_FOLDER = "drives"

interface DriveFiles {
    suspend fun names(): List<String>

    suspend fun read(name: String): String?

    suspend fun write(name: String, text: String)

    suspend fun delete(name: String)
}
