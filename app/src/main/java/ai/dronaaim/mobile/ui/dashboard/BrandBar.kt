package ai.dronaaim.mobile.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import ai.dronaaim.mobile.R
import ai.dronaaim.mobile.core.time.ApiTimeZone
import ai.dronaaim.mobile.domain.InsurerOrg
import ai.dronaaim.mobile.domain.UserProfile
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import ai.dronaaim.mobile.ui.theme.Jakarta

/** The navy header of the prototype's brand screens: logo, bell, avatar, then the org and time-zone chips. */
@Composable
fun BrandBar(
    profile: UserProfile?,
    insurer: InsurerOrg?,
    timeZone: ApiTimeZone,
    onSelectInsurer: (InsurerOrg) -> Unit,
    onSelectTimeZone: (ApiTimeZone) -> Unit,
    onBell: () -> Unit,
    onAvatar: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(Drona.Navy, Drona.Navy2, Drona.NavyGradientEnd)))
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Text(
                    buildAnnotatedString {
                        append("Drona")
                        withStyle(SpanStyle(color = Drona.LogoGreen)) { append("AI") }
                        append("m")
                    },
                    color = Color.White, fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                )
            }
            // No unread-count API yet, so the bell has no dot.
            IconButton(onClick = onBell) {
                Icon(Icons.Outlined.NotificationsNone, contentDescription = "Notifications", tint = Color.White)
            }
            Avatar(profile, onAvatar)
        }

        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrgChip(profile, insurer, onSelectInsurer, Modifier.weight(1f))
            TimeZoneChip(timeZone, onSelectTimeZone)
        }
    }
}

@Composable
private fun Avatar(profile: UserProfile?, onClick: () -> Unit) {
    val initials = profile?.initials ?: ""
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFFCFE0F0))
            .clickable(role = Role.Button, onClickLabel = "Profile", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val photo = profile?.photoUrl
        if (photo != null) {
            SubcomposeAsyncImage(
                model = photo,
                contentDescription = "Profile",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(32.dp).clip(CircleShape),
                error = { InitialsText(initials) },
                loading = { InitialsText(initials) },
            )
        } else {
            InitialsText(initials)
        }
    }
}

@Composable
private fun InitialsText(initials: String) {
    Text(initials, color = Drona.Navy, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = Jakarta)
}

private val chipShape = RoundedCornerShape(16.dp)

private fun Modifier.headerChip() = this
    .clip(chipShape)
    .background(Color.White.copy(alpha = 0.12f))
    .border(1.dp, Color.White.copy(alpha = 0.18f), chipShape)

@Composable
private fun OrgChip(profile: UserProfile?, insurer: InsurerOrg?, onSelect: (InsurerOrg) -> Unit, modifier: Modifier) {
    var open by remember { mutableStateOf(false) }
    val orgs = profile?.superInsurerOrgs.orEmpty()
    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .headerChip()
                .background(if (open) Color.White.copy(alpha = 0.12f) else Color.Transparent)
                .clickable(enabled = orgs.size > 1, role = Role.DropdownList, onClickLabel = "Switch insurer") { open = true }
                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.Business, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    insurer?.name ?: " ",
                    color = Color.White, fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text("Super Insurer", color = Drona.RoleGreen, fontFamily = Jakarta, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            }
            if (orgs.size > 1) {
                Icon(
                    Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(14.dp).rotate(if (open) 180f else 0f),
                )
            }
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
        ) {
            Text("Switch insurer", style = DronaType.Small.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 4.dp))
            orgs.forEach { org ->
                val selected = org.id == insurer?.id
                DropdownMenuItem(
                    modifier = Modifier.width(280.dp).background(if (selected) Drona.Sky else Color.Transparent),
                    leadingIcon = {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (selected) Color.White else Drona.Bg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Business, contentDescription = null, tint = Drona.Navy, modifier = Modifier.size(16.dp))
                        }
                    },
                    text = {
                        Column {
                            Text(org.name, style = DronaType.BodyBold.copy(color = Drona.Navy, fontSize = 13.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Super Insurer · ${org.id}", style = DronaType.Small)
                        }
                    },
                    trailingIcon = { if (selected) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Drona.Blue, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        open = false
                        if (!selected) onSelect(org)
                    },
                )
            }
        }
    }
}

@Composable
private fun TimeZoneChip(tz: ApiTimeZone, onSelect: (ApiTimeZone) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .headerChip()
                .clickable(role = Role.DropdownList, onClickLabel = "Change time zone") { open = true }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Text(tz.short, color = Color.White, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Icon(
                Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(12.dp).rotate(if (open) 180f else 0f),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, shape = RoundedCornerShape(16.dp), containerColor = Color.White) {
            ApiTimeZone.entries.forEach { z ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(z.short, style = DronaType.BodyBold.copy(color = Drona.Navy, fontSize = 12.sp))
                            Text(z.label, style = DronaType.Small.copy(fontSize = 11.sp))
                        }
                    },
                    trailingIcon = { if (z == tz) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Drona.Blue, modifier = Modifier.size(13.dp)) },
                    onClick = {
                        open = false
                        if (z != tz) onSelect(z)
                    },
                )
            }
        }
    }
}
