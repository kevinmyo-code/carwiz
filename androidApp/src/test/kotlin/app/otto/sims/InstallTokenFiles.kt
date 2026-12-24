package app.otto.sims

import app.otto.backend.BackendRefused
import app.otto.backend.InstallRemoval
import app.otto.backend.TokenStore
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class InstallTokenFile(val file: File) : TokenStore {
    @Volatile
    private var token: String? = null

    override fun read(): String? = token

    override fun write(token: String) {
        this.token = token
        Files.createDirectories(file.absoluteFile.parentFile.toPath())
        file.writeText(token)
    }

    override fun clear() {
        token = null
    }
}

class InstallTokenFiles(private val folder: File) {
    fun of(phone: String) = InstallTokenFile(File(folder, "$phone$SUFFIX"))

    fun left(): List<File> = folder.listFiles { file -> file.name.endsWith(SUFFIX) }.orEmpty().sortedBy { it.name }

    suspend fun deleteInstalls(removal: InstallRemoval) = withContext(NonCancellable) { left().forEach { deleteInstall(it, removal) } }

    private suspend fun deleteInstall(file: File, removal: InstallRemoval) = try {
        removal.remove(file.readText())
        Files.delete(file.toPath())
        println("deleted the pretend phone of ${file.name}")
    } catch (refused: BackendRefused) {
        println(stillThere(file, refused.message))
    } catch (failed: IOException) {
        println(stillThere(file, failed::class.simpleName))
    }

    private fun stillThere(file: File, why: String?) =
        "PRETEND PHONE NOT DELETED: $why. It still counts as a user. Its token is in $file. Run ./gradlew :androidApp:talkToOtto \"-Potto.talk.forget=${file.parent}\""

    private companion object {
        const val SUFFIX = ".install-token"
    }
}
