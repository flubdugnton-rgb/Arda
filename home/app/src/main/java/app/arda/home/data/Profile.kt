package app.arda.home.data

/** A Nuvio profile, as the player app [pkg] shares it. [color] is "#RRGGBB"; [avatar] a URL. */
data class Profile(
    val pkg: String,
    val id: Int,
    val name: String,
    val color: String?,
    val avatar: String?,
    val active: Boolean,
    val hasPin: Boolean,
) {
    val initial: String
        get() = name.trim().let { n -> if (n.isEmpty()) "?" else n.substring(0, n.offsetByCodePoints(0, 1)).uppercase() }

    companion object {
        fun parse(pkg: String, row: Map<String, String?>): Profile? = Profile(
            pkg = pkg,
            id = row["_id"]?.toIntOrNull() ?: return null,
            name = row["name"].orEmpty().trim(),
            color = row["color"]?.takeIf { COLOR.matches(it) },
            avatar = row["avatar_uri"]?.takeIf { it.startsWith("http") },
            active = row["is_active"] == "1",
            hasPin = row["has_pin"] == "1",
        )

        private val COLOR = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
    }
}

enum class SwitchResult {
    OK, PIN_REQUIRED, FAILED;

    companion object {
        fun from(answer: String?): SwitchResult = when (answer) {
            "ok" -> OK
            "pin_required" -> PIN_REQUIRED
            else -> FAILED
        }
    }
}
