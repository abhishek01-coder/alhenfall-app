package com.alhenfall.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.alhenfall.app.core.AppTheme
import com.alhenfall.app.features.auth.AuthGate
import com.alhenfall.app.core.CosmicBackground

private enum class Tab(val label: String, val icon: Int) {
    Home("Home", R.drawable.ic_home),
    Explore("Explore", R.drawable.ic_explore),
    Create("Create", R.drawable.ic_create),
    Notifications("Notifications", R.drawable.ic_notifications),
    Profile("Profile", R.drawable.ic_profile),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { AuthGate { signOut -> AppShell(signOut) } } }
    }
}

@Composable
private fun AppShell(signOut: () -> Unit) {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    Box(Modifier.fillMaxSize().background(CosmicBackground)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.name,
                            onClick = {
                                nav.navigate(tab.name) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = Tab.Home.name, Modifier.padding(padding)) {
                Tab.entries.forEach { tab ->
                    composable(tab.name) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (tab == Tab.Profile) Button(onClick = signOut) { Text("Log out") }
                            else Text("${tab.label}: not built yet")
                        }
                    }
                }
            }
        }
    }
}
