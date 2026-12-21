package app.arda.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

/** Phase 1 placeholder: proves Arda can be chosen as the TV's home screen. The tvOS UI arrives in phase 2. */
class HomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = Color.White,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    // Phase 1 has no app list yet: tell testers how to get out.
                    Text(text = stringResource(R.string.placeholder_hint), color = Color(0xFF8E8E93), fontSize = 20.sp)
                }
            }
        }
    }

    /** Home pressed while Arda is already in front: nothing to do yet (phase 2 scrolls back to the top). */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() = Unit
}
