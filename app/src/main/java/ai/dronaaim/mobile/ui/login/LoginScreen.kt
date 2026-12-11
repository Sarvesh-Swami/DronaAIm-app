package ai.dronaaim.mobile.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ai.dronaaim.mobile.R
import ai.dronaaim.mobile.ui.components.PrimaryButton
import ai.dronaaim.mobile.ui.theme.Drona
import ai.dronaaim.mobile.ui.theme.DronaType
import ai.dronaaim.mobile.ui.theme.Jakarta

@Composable
fun LoginScreen(onSignedIn: () -> Unit, vm: LoginViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    var showForgot by remember { mutableStateOf(false) }

    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Drona.Navy, Drona.Navy2, Drona.NavyGradientEnd))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp),
        ) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(29.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                buildAnnotatedString {
                    append("Drona")
                    withStyle(SpanStyle(color = Drona.LogoGreen)) { append("AI") }
                    append("m")
                },
                color = Color.White, fontFamily = Jakarta, fontWeight = FontWeight.Bold, fontSize = 26.sp,
            )
            Text(
                "Fleet risk intelligence",
                color = Color.White.copy(alpha = 0.8f), fontFamily = Jakarta, fontSize = 14.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(28.dp))

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.needsNewPassword) {
                    Text("Set a new password", style = DronaType.SheetTitle)
                    Text(
                        "This is your first sign-in, so choose a new password to replace the temporary one.",
                        style = DronaType.PageSub,
                    )
                    PasswordField("New password", state.newPassword, vm::onNewPassword, ImeAction.Next) {}
                    PasswordField("Confirm new password", state.confirmPassword, vm::onConfirmPassword, ImeAction.Done) { vm.submit() }
                } else {
                    LabeledField("Email") {
                        OutlinedTextField(
                            value = state.email,
                            onValueChange = vm::onEmail,
                            singleLine = true,
                            placeholder = { Text("name@company.com", style = DronaType.Body.copy(color = Drona.Muted)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors(),
                            textStyle = DronaType.Body.copy(fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PasswordField("Password", state.password, vm::onPassword, ImeAction.Done) { vm.submit() }
                }

                state.error?.let {
                    Text(it, style = DronaType.Small.copy(color = Drona.Red, fontSize = 12.sp))
                }

                PrimaryButton(
                    text = if (state.needsNewPassword) "Save and sign in" else "Sign in",
                    onClick = vm::submit,
                    enabled = state.canSubmit,
                    loading = state.busy,
                )
                if (!state.needsNewPassword) {
                    Text(
                        "Forgot password?",
                        style = DronaType.Link,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { showForgot = true }
                            .padding(8.dp),
                    )
                }
            }
        }
    }

    if (showForgot) {
        // Password reset on the web goes through a backend endpoint with a security check; not in the app yet.
        AlertDialog(
            onDismissRequest = { showForgot = false },
            confirmButton = { TextButton(onClick = { showForgot = false }) { Text("OK") } },
            title = { Text("Reset your password", style = DronaType.SheetTitle) },
            text = {
                Text(
                    "Password reset isn't in the app yet. Use \"Forgot password\" on the DronaAIm web portal, " +
                        "then sign in here with your new password. For help, contact hello@dronaaim.ai.",
                    style = DronaType.Body,
                )
            },
        )
    }
}

@Composable
private fun LabeledField(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = DronaType.SectionLabel, modifier = Modifier.padding(bottom = 5.dp))
        content()
    }
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit, ime: ImeAction, onDone: () -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LabeledField(label) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ime),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = Drona.Muted,
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors(),
            textStyle = DronaType.Body.copy(fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Drona.Blue,
    unfocusedBorderColor = Color(0xFFE3E8EE),
    cursorColor = Drona.Navy,
)
