package app.arda.homebutton

/**
 * Tells a single Home press from a double one. A second press whose key-down comes less than [doublePressMs] after
 * the previous press's key-up opens Recents (as the TV does without Arda); anything else opens Arda.
 */
class HomePressDetector(private val doublePressMs: Long = 450) {
    enum class Action { OPEN_HOME, OPEN_RECENTS }

    private var lastHomeUp = 0L

    fun onHomeUp(downTime: Long, eventTime: Long): Action =
        if (lastHomeUp != 0L && downTime - lastHomeUp < doublePressMs) {
            lastHomeUp = 0L
            Action.OPEN_RECENTS
        } else {
            lastHomeUp = eventTime
            Action.OPEN_HOME
        }
}
