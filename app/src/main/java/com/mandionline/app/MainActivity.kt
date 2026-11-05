package com.mandionline.app

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.mandionline.app.ui.AppViewModel
import com.mandionline.app.ui.Screen
import com.mandionline.app.ui.screens.ConsentScreen
import com.mandionline.app.ui.screens.DetailScreen
import com.mandionline.app.ui.screens.HomeScreen
import com.mandionline.app.ui.screens.LanguageScreen
import com.mandionline.app.ui.screens.MyAccountScreen
import com.mandionline.app.ui.screens.PlacePickerScreen
import com.mandionline.app.ui.screens.ProfileScreen
import com.mandionline.app.ui.screens.ResultsScreen
import com.mandionline.app.ui.screens.SellScreen
import com.mandionline.app.ui.screens.SignInScreen
import com.mandionline.app.ui.theme.MandiTheme

class MainActivity : AppCompatActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MandiTheme {
                val snackbar = remember { SnackbarHostState() }
                BackHandler { if (!vm.back()) finish() }

                val msg = vm.message
                LaunchedEffect(msg) {
                    if (msg != null) {
                        // Clear only after it is shown: clearing first would restart this effect and hide it.
                        snackbar.showSnackbar(getString(msg))
                        vm.message = null
                    }
                }

                when (val s = vm.screen) {
                    is Screen.Language -> LanguageScreen(vm, s.fromSettings)
                    Screen.Consent -> ConsentScreen(vm)
                    Screen.Home -> HomeScreen(vm, snackbar)
                    is Screen.PlacePicker -> PlacePickerScreen(vm, s.forSelling)
                    Screen.Results -> ResultsScreen(vm)
                    is Screen.Detail -> DetailScreen(vm, s.listingId, snackbar)
                    is Screen.SignIn -> SignInScreen(vm, s.next, snackbar)
                    is Screen.ProfileEdit -> ProfileScreen(vm, s.next, snackbar)
                    Screen.Sell -> SellScreen(vm, snackbar)
                    Screen.MyAccount -> MyAccountScreen(vm, snackbar)
                }
            }
        }
    }
}
