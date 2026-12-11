package ai.dronaaim.mobile.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.dronaaim.mobile.ui.components.softShadow
import ai.dronaaim.mobile.ui.dashboard.DashboardScreen
import ai.dronaaim.mobile.ui.dashboard.DashboardTarget
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import ai.dronaaim.mobile.ui.theme.Jakarta

enum class Tab(val label: String, val icon: ImageVector) {
    Dashboard("Dashboard", Icons.Outlined.Dashboard),
    Fleets("Fleets", Icons.Outlined.LocalShipping),
    Fnol("FNOL", Icons.Outlined.WarningAmber),
    Trips("Trips", Icons.Outlined.Route),
    More("More", Icons.Outlined.MoreHoriz),
}

/** Insurer portal shell: content plus the prototype's floating tab bar. Only Dashboard is built so far. */
@Composable
fun MainScreen(onSignedOut: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.Dashboard) }
    var placeholder by rememberSaveable { mutableStateOf<String?>(null) }

    // Back closes a placeholder screen, then returns to the Dashboard tab, then leaves the app.
    BackHandler(enabled = placeholder != null || tab != Tab.Dashboard) {
        if (placeholder != null) placeholder = null else tab = Tab.Dashboard
    }

    Box(Modifier.fillMaxSize().background(Drona.Bg)) {
        val current = placeholder
        when {
            current != null -> ComingSoon(current, onBack = { placeholder = null })
            tab == Tab.Dashboard -> DashboardScreen(
                onNavigate = { target ->
                    when (target) {
                        DashboardTarget.Fleets -> tab = Tab.Fleets
                        DashboardTarget.Devices -> placeholder = "Devices"
                        DashboardTarget.Notifications -> placeholder = "Notifications"
                        is DashboardTarget.Fleet -> placeholder = "Fleet: ${target.fleet.name}"
                        is DashboardTarget.Alert -> placeholder = "FNOL alert ${target.alert.eventId}"
                    }
                },
                onSignedOut = onSignedOut,
                bottomPadding = TAB_BAR_SPACE,
            )
            else -> ComingSoon(tab.label, onBack = null)
        }

        if (current == null) {
            TabBar(tab, onSelect = { tab = it }, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

private val TAB_BAR_SPACE = 84.dp

@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            .fillMaxWidth()
            .softShadow(shape, elevation = 12.dp)
            .clip(shape)
            .background(Color.White)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Tab.entries.forEach { t ->
            val on = t == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Tab) { onSelect(t) }
                    .semantics { this.selected = on }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(if (on) Drona.Sky else Color.Transparent).padding(horizontal = 14.dp, vertical = 3.dp),
                ) {
                    Icon(t.icon, contentDescription = null, tint = if (on) Drona.Navy else Color(0xFF8A97A6), modifier = Modifier.size(20.dp))
                }
                Text(
                    t.label,
                    color = if (on) Drona.Navy else Color(0xFF8A97A6),
                    fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
    }
}

/** Stand-in for screens that come after the dashboard. */
@Composable
private fun ComingSoon(title: String, onBack: (() -> Unit)?) {
    Column(
        Modifier.fillMaxSize().background(Drona.Bg).statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = DronaType.PageTitle, textAlign = TextAlign.Center)
        Text(
            "This screen is coming in a later version. The dashboard is the first screen built.",
            style = DronaType.PageSub, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
        )
        if (onBack != null) {
            Text(
                "‹ Back to dashboard",
                style = DronaType.Link,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onBack).padding(8.dp),
            )
        }
    }
}
