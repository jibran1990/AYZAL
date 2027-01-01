package app.ayzal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import app.ayzal.ui.theme.AyzalTheme

/** The single activity for both the phone and TV flavors. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AyzalApplication).container
        setContent {
            AyzalTheme(isTv = BuildConfig.IS_TV) {
                AyzalApp(container = container, isTv = BuildConfig.IS_TV)
            }
        }
    }
}
