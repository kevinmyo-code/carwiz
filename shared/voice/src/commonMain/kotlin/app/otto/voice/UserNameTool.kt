package app.otto.voice

import app.otto.model.UserName
import kotlin.coroutines.cancellation.CancellationException

class UserNameTool(private val book: NameBook, private val log: VoiceLog) {
    suspend fun facts(): String? = line(read())

    suspend fun answer(arguments: Map<String, String>): String {
        val name = heard(arguments) ?: return NOT_UNDERSTOOD
        return try {
            book.save(name)
            if (name is UserName.Known) "Saved the user's name as ${name.text}." else "Saved that the user would rather not say. Never ask again."
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failed: Exception) {
            log.write("user name not saved: ${failed::class.simpleName}")
            NOT_SAVED
        }
    }

    suspend fun read(): UserName? = try {
        book.name()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failed: Exception) {
        log.write("user name not read: ${failed::class.simpleName}")
        null
    }

    private fun heard(arguments: Map<String, String>): UserName? = when {
        arguments[DECLINED]?.trim() == "true" -> UserName.Declined
        else -> arguments[NAME]?.let(UserName::heard)
    }

    companion object {
        const val NAME = "name"
        const val DECLINED = "declined"

        fun line(name: UserName?): String? = when (name) {
            is UserName.Known -> "- The user's name: ${name.text}."
            UserName.NotAsked -> NOT_SAVED_YET
            UserName.Declined, null -> null
        }

        private val NOT_SAVED_YET =
            "- The user's name: not saved yet. The app asks for it at the start of the call. When the user gives a name or " +
                "says they would rather not, call ${OttoTool.SaveUserName.toolName} in that same reply, even when they also ask " +
                "about the car or you still need a car detail. If you greet the user by a name they just gave, you must also " +
                "call ${OttoTool.SaveUserName.toolName} with it: a reply can call the tool and answer the car question together."

        val parameters = listOf(
            ToolParameter(NAME, ParameterType.Text, "The name the user wants you to call them, as they said it.", required = false),
            ToolParameter(DECLINED, ParameterType.YesNo, "True when the user would rather not give a name.", required = false),
        )

        private val NOT_UNDERSTOOD =
            "Not saved: send the name the user gave, at most ${UserName.MOST_CHARS} characters, or declined true when they would rather not say."

        private const val NOT_SAVED = "Not saved: the phone could not save it. Use the name in this call, and do not ask for it again in this call."
    }
}
