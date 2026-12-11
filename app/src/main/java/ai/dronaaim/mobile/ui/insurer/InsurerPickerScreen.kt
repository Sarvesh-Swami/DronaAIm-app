package ai.dronaaim.mobile.ui.insurer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ai.dronaaim.mobile.domain.InsurerOrg
import ai.dronaaim.mobile.ui.components.ErrorBox
import ai.dronaaim.mobile.ui.components.LoadingBox
import ai.dronaaim.mobile.ui.components.Pill
import ai.dronaaim.mobile.ui.components.PillTone
import ai.dronaaim.mobile.ui.components.PrimaryButton
import ai.dronaaim.mobile.ui.components.softShadow
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType

@Composable
fun InsurerPickerScreen(
    onPicked: () -> Unit,
    onSignedOut: () -> Unit,
    vm: InsurerPickerViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.done) { if (state.done) onPicked() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    LaunchedEffect(state.sessionExpired) { if (state.sessionExpired) vm.signOut() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Drona.Bg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 24.dp),
    ) {
        Text("Choose an insurer", style = DronaType.PageTitle)
        val name = state.profile?.fullName
        Text(
            if (name != null) "Signed in as $name. Pick the insurer whose dashboard you want to open."
            else "Pick the insurer whose dashboard you want to open.",
            style = DronaType.PageSub,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
        )

        when {
            state.loading -> LoadingBox()
            state.error != null -> ErrorBox(state.error!!, onRetry = vm::load)
            state.orgs.isEmpty() -> NoSuperInsurerAccess(onSignOut = vm::signOut)
            else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.orgs.forEach { org -> InsurerRow(org) { vm.select(org) } }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Sign out",
            style = DronaType.Link,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = vm::signOut)
                .padding(8.dp),
        )
    }
}

@Composable
private fun InsurerRow(org: InsurerOrg, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .softShadow(shape)
            .clip(shape)
            .background(Drona.Card)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Drona.Sky),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Business, contentDescription = null, tint = Drona.Blue, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(org.name, style = DronaType.BodyBold.copy(color = Drona.Navy), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${org.id} · Super Insurer", style = DronaType.Small, modifier = Modifier.padding(top = 2.dp))
        }
        if (!org.active) Pill("INACTIVE", PillTone.Mute)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Drona.Muted)
    }
}

@Composable
private fun NoSuperInsurerAccess(onSignOut: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Drona.Card).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("This app is for Super Insurer accounts", style = DronaType.SheetTitle)
        Text(
            "Your account doesn't have the Super Insurer role for any insurer, so there's no dashboard to show yet. " +
                "Fleet Manager and Insurer views are coming in later versions. Use the web portal for now.",
            style = DronaType.Body.copy(color = Drona.Muted, fontWeight = FontWeight.Normal),
        )
        PrimaryButton("Sign out", onClick = onSignOut)
    }
}
