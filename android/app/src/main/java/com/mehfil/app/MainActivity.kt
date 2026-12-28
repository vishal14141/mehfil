package com.mehfil.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mehfil.app.core.designsystem.MehfilTheme
import com.mehfil.app.core.designsystem.Navy
import com.mehfil.app.data.local.SessionStore
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.data.remote.RoomSocket
import com.mehfil.app.feature.adda.AddaDetailScreen
import com.mehfil.app.feature.adda.CreateAddaScreen
import com.mehfil.app.feature.adda.DiscoverScreen
import com.mehfil.app.feature.auth.AuthViewModel
import com.mehfil.app.feature.auth.LoginScreen
import com.mehfil.app.feature.economy.EffectsScreen
import com.mehfil.app.feature.economy.LeaderboardScreen
import com.mehfil.app.feature.economy.ManageScreen
import com.mehfil.app.feature.economy.RewardsScreen
import com.mehfil.app.feature.economy.ShopScreen
import com.mehfil.app.feature.economy.VipScreen
import com.mehfil.app.feature.home.HomeScreen
import com.mehfil.app.feature.profile.EditProfileScreen
import com.mehfil.app.feature.profile.ProfileScreen
import com.mehfil.app.feature.profile.SettingsScreen
import com.mehfil.app.feature.profile.SetupProfileScreen
import com.mehfil.app.feature.room.RoomScreen
import com.mehfil.app.feature.social.FriendsScreen
import com.mehfil.app.feature.social.InboxScreen
import com.mehfil.app.navigation.Routes
import com.mehfil.app.services.VoiceEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var api: MehfilApi
    @Inject lateinit var socket: RoomSocket
    @Inject lateinit var sessionStore: SessionStore
    @Inject lateinit var voice: VoiceEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MehfilTheme {
                val auth: AuthViewModel = hiltViewModel()
                val state by auth.state.collectAsState()
                val scope = rememberCoroutineScope()
                var apiUrl by remember { mutableStateOf(BuildConfig.API_BASE_URL) }
                LaunchedEffect(Unit) { apiUrl = sessionStore.apiUrl.first() }
                val nav = rememberNavController()
                val backStack by nav.currentBackStackEntryAsState()
                val route = backStack?.destination?.route
                val tabs = listOf(Routes.Home, Routes.Discover, Routes.Create, Routes.Inbox, Routes.Profile)
                when {
                    state.loading -> Text("Opening MEHFIL…")
                    state.user == null -> LoginScreen(
                        state = state,
                        apiUrl = apiUrl,
                        onApiUrlChange = { value ->
                            apiUrl = value
                            scope.launch { sessionStore.saveApiUrl(value) }
                        },
                    ) { uid, email, name -> auth.loginDev(uid, email, name) }
                    state.needsProfile -> SetupProfileScreen(state.user!!, api) { auth.refresh() }
                    else -> Scaffold(
                        containerColor = Navy,
                        bottomBar = {
                            if (route in tabs) {
                                NavigationBar(containerColor = Color(0xFF071E66)) {
                                    NavigationBarItem(route == Routes.Home, { nav.navigate(Routes.Home) }, { Icon(Icons.Outlined.Home, null) }, label = { Text("Home") })
                                    NavigationBarItem(route == Routes.Discover, { nav.navigate(Routes.Discover) }, { Icon(Icons.Outlined.Explore, null) }, label = { Text("Discover") })
                                    NavigationBarItem(route == Routes.Create, { nav.navigate(Routes.Create) }, { Icon(Icons.Outlined.AddCircle, null) }, label = { Text("Create") })
                                    NavigationBarItem(route == Routes.Inbox, { nav.navigate(Routes.Inbox) }, { Icon(Icons.Outlined.Mail, null) }, label = { Text("Inbox") })
                                    NavigationBarItem(route == Routes.Profile, { nav.navigate(Routes.Profile) }, { Icon(Icons.Outlined.Person, null) }, label = { Text("Profile") })
                                }
                            }
                        },
                    ) { padding ->
                        NavHost(nav, Routes.Home, Modifier.padding(padding)) {
                            composable(Routes.Home) {
                                HomeScreen(
                                    user = state.user!!,
                                    api = api,
                                    onOpenAdda = { nav.navigate(Routes.adda(it)) },
                                    onDiscover = { nav.navigate(Routes.Discover) },
                                    onCreate = { nav.navigate(Routes.Create) },
                                    onRewards = { nav.navigate(Routes.Rewards) },
                                    onVip = { nav.navigate(Routes.Vip) },
                                    onInbox = { nav.navigate(Routes.Inbox) },
                                    onFriends = { nav.navigate(Routes.Friends) },
                                )
                            }
                            composable(Routes.Discover) { DiscoverScreen(api) { nav.navigate(Routes.adda(it)) } }
                            composable(Routes.Create) { CreateAddaScreen(api, onBack = { nav.navigate(Routes.Home) }) { nav.navigate(Routes.adda(it)) } }
                            composable(Routes.Inbox) { InboxScreen(api) { nav.navigate(Routes.adda(it)) } }
                            composable(Routes.Profile) {
                                ProfileScreen(
                                    user = state.user!!,
                                    api = api,
                                    onEdit = { nav.navigate("edit") },
                                    onEffects = { nav.navigate(Routes.Effects) },
                                    onFriends = { nav.navigate(Routes.Friends) },
                                    onSettings = { nav.navigate(Routes.Settings) },
                                    onLogout = { auth.logout() },
                                )
                            }
                            composable("edit") { EditProfileScreen(state.user!!, api, { auth.refresh(); nav.popBackStack() }, { nav.popBackStack() }) }
                            composable(Routes.Friends) { FriendsScreen(api) { nav.popBackStack() } }
                            composable("invite/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
                                FriendsScreen(api, addaId = it.arguments?.getString("id")) { nav.popBackStack() }
                            }
                            composable(Routes.Rewards) { RewardsScreen(api) { nav.popBackStack() } }
                            composable(Routes.Vip) { VipScreen(api) { nav.popBackStack() } }
                            composable(Routes.Effects) { EffectsScreen(api) { nav.popBackStack() } }
                            composable(Routes.Settings) { SettingsScreen(api) { nav.popBackStack() } }
                            composable(Routes.Adda, listOf(navArgument("id") { type = NavType.StringType })) {
                                val id = it.arguments?.getString("id").orEmpty()
                                AddaDetailScreen(
                                    id,
                                    api,
                                    { nav.popBackStack() },
                                    { nav.navigate(Routes.room(id)) },
                                    { nav.navigate(Routes.manage(id)) },
                                    { nav.navigate(Routes.shop(id)) },
                                    { nav.navigate(Routes.leaderboard(id)) },
                                ) { addaId ->
                                    scope.launch {
                                        val token = sessionStore.token.first().orEmpty()
                                        val serverUrl = sessionStore.apiUrl.first()
                                        socket.connect(token, serverUrl) {
                                            socket.emit("leave_adda", org.json.JSONObject().put("addaId", addaId))
                                        }
                                        nav.popBackStack()
                                    }
                                }
                            }
                            composable(Routes.Room, listOf(navArgument("id") { type = NavType.StringType })) {
                                val id = it.arguments?.getString("id").orEmpty()
                                RoomScreen(id, state.user!!, api, socket, sessionStore, voice, { nav.popBackStack() }, { nav.navigate(Routes.shop(id)) }, { nav.navigate("invite/$id") })
                            }
                            composable(Routes.Manage, listOf(navArgument("id") { type = NavType.StringType })) {
                                ManageScreen(it.arguments?.getString("id").orEmpty(), api) { nav.popBackStack() }
                            }
                            composable(Routes.Shop, listOf(navArgument("id") { type = NavType.StringType })) {
                                ShopScreen(it.arguments?.getString("id").orEmpty(), api) { nav.popBackStack() }
                            }
                            composable(Routes.Leaderboard, listOf(navArgument("id") { type = NavType.StringType })) {
                                LeaderboardScreen(it.arguments?.getString("id").orEmpty(), api) { nav.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}
