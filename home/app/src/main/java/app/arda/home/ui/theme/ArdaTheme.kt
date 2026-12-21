package app.arda.home.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.arda.home.R

/** Which kind of focusable: app tiles grow less than content cards, as on tvOS. */
enum class FocusKind { TILE, CARD }

/** tvOS-like motion values, taken from the tvOS 27 reference videos. */
object ArdaMotion {
    const val TILE_FOCUS_SCALE = 1.08f
    const val CARD_FOCUS_SCALE = 1.10f
    const val HERO_CROSSFADE_MS = 600
    const val SPRING_DAMPING = 0.75f
    const val SPRING_STIFFNESS = 380f

    fun focusScale(kind: FocusKind, focused: Boolean): Float = when {
        !focused -> 1f
        kind == FocusKind.TILE -> TILE_FOCUS_SCALE
        else -> CARD_FOCUS_SCALE
    }
}

object ArdaColors {
    val Background = Color(0xFF000000)
    val Primary = Color(0xFFFFFFFF)
    val Secondary = Color(0x99EBEBF5)
    val GlassFill = Color(0x24FFFFFF)
    /** A panel over the home screen: nearly opaque, as nothing behind it is blurred. */
    val Panel = Color(0xF0222226)
    val AvatarFallback = Color(0xFF48484A)
    val GlassStroke = Color(0x38FFFFFF)
    val FocusedPill = Color(0xFFFFFFFF)
    val OnFocusedPill = Color(0xFF000000)
    val Progress = Color(0xFFFFFFFF)
    val ProgressTrack = Color(0x4DFFFFFF)
}

/** Inter stands in for SF Pro (which can't ship in an Android app). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** tvOS's sizes, for a 1920-wide screen (see ArdaScreen). */
object ArdaType {
    val HeroTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 76.sp, letterSpacing = (-0.5).sp)
    val HeroMeta = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 29.sp)
    val RowTitle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 31.sp)
    val Caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 25.sp)
    val Clock = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 31.sp)
    val Body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 29.sp)
    val Title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 57.sp)
}

object ArdaShapes {
    val Tile = RoundedCornerShape(20.dp)
    val Card = RoundedCornerShape(20.dp)
    val Dock = RoundedCornerShape(40.dp)
    val Pill = RoundedCornerShape(50)
}
