package com.hfremovalsadelaide.invoices.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.ui.theme.DeepInk
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.ForestSoftTint
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.GoldDeep
import com.hfremovalsadelaide.invoices.ui.theme.GoldShimmer
import com.hfremovalsadelaide.invoices.ui.theme.GoldSoftTint
import com.hfremovalsadelaide.invoices.ui.theme.MutedSage
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import com.hfremovalsadelaide.invoices.ui.theme.WarmWhite
import com.hfremovalsadelaide.invoices.ui.validation.FormValidators

enum class AuthMode(val label: String) {
    STAFF("Staff Sign-In"),
    ADMIN("Owner / Admin"),
    ACCEPT_INVITE("Accept Invite"),
    RESET_PASSWORD("Reset Password")
}

@Composable
fun BrandedSignInScreen(
    busy: Boolean,
    error: String?,
    onLoginStaff: (email: String, password: String) -> Unit,
    onLoginAdmin: (password: String) -> Unit,
    onAcceptInvite: (token: String, password: String) -> Unit,
    onResetPassword: (token: String, newPassword: String) -> Unit,
    onUseLegacyWebLogin: () -> Unit = {},
    checkingSession: Boolean = false,
    onEnterDemoMode: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.3f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ForestCanopy, ForestGreen, Color(0xFF0C4D3A))))
    ) {
        // Subtle architectural champagne-gold arcs on the refined forest backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = GoldAccent.copy(alpha = 0.14f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.90f, size.height * 0.09f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
                color = GoldShimmer.copy(alpha = 0.08f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.90f, size.height * 0.09f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = GoldAccent.copy(alpha = 0.10f),
                radius = size.minDimension * 0.56f,
                center = Offset(size.width * 0.06f, size.height * 0.94f),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Prominent High-Clarity Brand Crest above the Sign-In Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
                    .testTag("sign_in_brand_header")
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PureWhite,
                    border = BorderStroke(2.dp, GoldAccent),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(82.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hf_logo),
                        contentDescription = "HF Removals Adelaide Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }

                Text(
                    text = "HF Removals Adelaide",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = PureWhite.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "OPERATIONS · DISPATCH · FINANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = GoldShimmer,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            // High-Contrast Sign-In Card (Warm Ivory in Light Mode, Crisp Lifted Charcoal-Jade in Dark Mode)
            val cardColor = if (isDarkSurface) Color(0xFF1A2823) else WarmWhite
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = if (isDarkSurface) 0.7f else 0.85f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .testTag("sign_in_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Champagne-gold crown accent line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(GoldAccent.copy(alpha = 0.45f), GoldAccent, GoldShimmer, GoldAccent.copy(alpha = 0.45f))
                                )
                            )
                    )
                    SignInFormContent(
                        busy = busy,
                        error = error,
                        checkingSession = checkingSession,
                        showCompactHeader = false,
                        isDarkSurface = isDarkSurface,
                        onLoginStaff = onLoginStaff,
                        onLoginAdmin = onLoginAdmin,
                        onAcceptInvite = onAcceptInvite,
                        onResetPassword = onResetPassword,
                        onUseLegacyWebLogin = onUseLegacyWebLogin,
                        onEnterDemoMode = onEnterDemoMode,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInModalSheet(
    busy: Boolean,
    error: String?,
    onLoginStaff: (email: String, password: String) -> Unit,
    onLoginAdmin: (password: String) -> Unit,
    onAcceptInvite: (token: String, password: String) -> Unit,
    onResetPassword: (token: String, newPassword: String) -> Unit,
    onUseLegacyWebLogin: (() -> Unit)? = null,
    onEnterDemoMode: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDarkSurface) Color(0xFF1A2823) else WarmWhite
    ) {
        SignInFormContent(
            busy = busy,
            error = error,
            checkingSession = false,
            showCompactHeader = true,
            isDarkSurface = isDarkSurface,
            onLoginStaff = onLoginStaff,
            onLoginAdmin = onLoginAdmin,
            onAcceptInvite = onAcceptInvite,
            onResetPassword = onResetPassword,
            onUseLegacyWebLogin = onUseLegacyWebLogin,
            onEnterDemoMode = onEnterDemoMode,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun SignInFormContent(
    busy: Boolean,
    error: String?,
    checkingSession: Boolean,
    showCompactHeader: Boolean,
    isDarkSurface: Boolean,
    onLoginStaff: (email: String, password: String) -> Unit,
    onLoginAdmin: (password: String) -> Unit,
    onAcceptInvite: (token: String, password: String) -> Unit,
    onResetPassword: (token: String, newPassword: String) -> Unit,
    onUseLegacyWebLogin: (() -> Unit)? = null,
    onEnterDemoMode: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var mode by rememberSaveable { mutableStateOf(AuthMode.STAFF) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var token by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var localValidationError by rememberSaveable { mutableStateOf<String?>(null) }

    val headingColor = if (isDarkSurface) Color(0xFFF4F7F5) else ForestGreen
    val bodyTextColor = if (isDarkSurface) Color(0xFFD5E0DA) else DeepInk
    val mutedTextColor = if (isDarkSurface) Color(0xFFB3C4BC) else MutedSage
    val fieldFillColor = if (isDarkSurface) Color(0xFF23342E) else PureWhite
    val fieldBorderColor = if (isDarkSurface) Color(0xFF496258) else Color(0xFFC5C0B2)
    val focusedBorderColor = if (isDarkSurface) GoldAccent else ForestGreen
    val ctaContainerColor = if (isDarkSurface) ForestActive else ForestGreen

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = bodyTextColor,
        unfocusedTextColor = bodyTextColor,
        focusedContainerColor = fieldFillColor,
        unfocusedContainerColor = fieldFillColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = fieldBorderColor,
        focusedLabelColor = if (isDarkSurface) GoldShimmer else ForestGreen,
        unfocusedLabelColor = mutedTextColor,
        focusedLeadingIconColor = if (isDarkSurface) GoldAccent else ForestGreen,
        unfocusedLeadingIconColor = mutedTextColor,
        focusedTrailingIconColor = if (isDarkSurface) GoldShimmer else ForestGreen,
        unfocusedTrailingIconColor = mutedTextColor,
        cursorColor = GoldAccent,
        errorBorderColor = MaterialTheme.colorScheme.error,
        errorLabelColor = MaterialTheme.colorScheme.error
    )

    fun attemptSubmit() {
        focusManager.clearFocus()
        when (mode) {
            AuthMode.STAFF -> {
                val emailErr = FormValidators.validateEmail(email, required = true)
                if (emailErr != null) {
                    localValidationError = emailErr
                    return
                }
                if (password.isBlank()) {
                    localValidationError = "Please enter your password."
                    return
                }
                localValidationError = null
                onLoginStaff(email.trim(), password)
            }
            AuthMode.ADMIN -> {
                if (password.isBlank()) {
                    localValidationError = "Please enter the administrator password."
                    return
                }
                localValidationError = null
                onLoginAdmin(password)
            }
            AuthMode.ACCEPT_INVITE -> {
                if (token.trim().isEmpty()) {
                    localValidationError = "Please paste your invitation token."
                    return
                }
                if (password.length < 10) {
                    localValidationError = "New password must be at least 10 characters."
                    return
                }
                localValidationError = null
                onAcceptInvite(token.trim(), password)
            }
            AuthMode.RESET_PASSWORD -> {
                if (token.trim().isEmpty()) {
                    localValidationError = "Please enter your password reset token."
                    return
                }
                if (password.length < 10) {
                    localValidationError = "New password must be at least 10 characters."
                    return
                }
                localValidationError = null
                onResetPassword(token.trim(), password)
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showCompactHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, GoldAccent),
                    color = PureWhite,
                    shadowElevation = 2.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hf_logo),
                        contentDescription = "HF Removals Adelaide",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(54.dp)
                            .padding(5.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HF Removals Adelaide",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = headingColor
                    )
                    Text(
                        text = "Operations, Dispatch & Finance Suite",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedTextColor
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when (mode) {
                        AuthMode.STAFF -> "Staff Workspace Sign-In"
                        AuthMode.ADMIN -> "Owner & Admin Access"
                        AuthMode.ACCEPT_INVITE -> "Activate Staff Account"
                        AuthMode.RESET_PASSWORD -> "Reset Account Password"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = headingColor
                )
                Text(
                    text = "Secure access to live bookings, fleet dispatch, and billing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor
                )
            }
        }

        if (checkingSession) {
            Surface(
                color = if (isDarkSurface) Color(0xFF22372F) else ForestSoftTint,
                border = BorderStroke(1.dp, (if (isDarkSurface) GoldAccent else ForestGreen).copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = if (isDarkSurface) GoldAccent else ForestGreen
                    )
                    Text(
                        text = "Checking saved session…",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = bodyTextColor
                    )
                }
            }
        }

        // Primary Staff vs Owner/Admin Segmented Switcher
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDarkSurface) Color(0xFF121C18) else Color(0xFFEEEAE0),
            border = BorderStroke(1.dp, fieldBorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                PrimaryAuthSegmentButton(
                    label = AuthMode.STAFF.label,
                    icon = Icons.Rounded.Badge,
                    selected = mode == AuthMode.STAFF,
                    isDarkSurface = isDarkSurface,
                    onClick = {
                        mode = AuthMode.STAFF
                        localValidationError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_staff")
                )
                PrimaryAuthSegmentButton(
                    label = AuthMode.ADMIN.label,
                    icon = Icons.Rounded.AdminPanelSettings,
                    selected = mode == AuthMode.ADMIN,
                    isDarkSurface = isDarkSurface,
                    onClick = {
                        mode = AuthMode.ADMIN
                        localValidationError = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_admin")
                )
            }
        }

        // Secondary Account Recovery & Invitation Options
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SecondaryAuthModePill(
                label = AuthMode.ACCEPT_INVITE.label,
                selected = mode == AuthMode.ACCEPT_INVITE,
                isDarkSurface = isDarkSurface,
                onClick = {
                    mode = AuthMode.ACCEPT_INVITE
                    localValidationError = null
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_mode_accept_invite")
            )
            SecondaryAuthModePill(
                label = AuthMode.RESET_PASSWORD.label,
                selected = mode == AuthMode.RESET_PASSWORD,
                isDarkSurface = isDarkSurface,
                onClick = {
                    mode = AuthMode.RESET_PASSWORD
                    localValidationError = null
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_mode_reset_password")
            )
        }

        when (mode) {
            AuthMode.STAFF -> {
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        localValidationError = null
                    },
                    label = { Text("Work email") },
                    placeholder = { Text("name@hfremovals.com.au", color = mutedTextColor.copy(alpha = 0.7f)) },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email")
                )
                PasswordField(
                    value = password,
                    onValueChange = {
                        password = it
                        localValidationError = null
                    },
                    label = "Password",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword },
                    onDone = { attemptSubmit() },
                    colors = fieldColors,
                    testTag = "auth_password"
                )
            }

            AuthMode.ADMIN -> {
                Text(
                    text = "Sign in with the primary owner / administrator password configured on HF Removals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor
                )
                PasswordField(
                    value = password,
                    onValueChange = {
                        password = it
                        localValidationError = null
                    },
                    label = "Administrator password",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword },
                    onDone = { attemptSubmit() },
                    colors = fieldColors,
                    testTag = "auth_admin_password"
                )
            }

            AuthMode.ACCEPT_INVITE -> {
                Text(
                    text = "Paste your invitation token from your manager and choose a password (10+ characters).",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = {
                        token = it
                        localValidationError = null
                    },
                    label = { Text("Invitation token") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_token")
                )
                PasswordField(
                    value = password,
                    onValueChange = {
                        password = it
                        localValidationError = null
                    },
                    label = "Choose new password (min 10 chars)",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword },
                    onDone = { attemptSubmit() },
                    colors = fieldColors,
                    testTag = "auth_password"
                )
            }

            AuthMode.RESET_PASSWORD -> {
                Text(
                    text = "Enter the reset token issued by your administrator and your new password (10+ characters).",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedTextColor
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = {
                        token = it
                        localValidationError = null
                    },
                    label = { Text("Reset token") },
                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_token")
                )
                PasswordField(
                    value = password,
                    onValueChange = {
                        password = it
                        localValidationError = null
                    },
                    label = "New password (min 10 chars)",
                    visible = showPassword,
                    onToggleVisible = { showPassword = !showPassword },
                    onDone = { attemptSubmit() },
                    colors = fieldColors,
                    testTag = "auth_password"
                )
            }
        }

        val displayedError = localValidationError ?: error
        if (!displayedError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_error_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = displayedError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Button(
            onClick = { attemptSubmit() },
            enabled = !busy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ctaContainerColor,
                contentColor = PureWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .minimumInteractiveComponentSize()
                .testTag("auth_submit")
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = GoldShimmer,
                    strokeWidth = 2.5.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Signing in…",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = GoldShimmer,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when (mode) {
                        AuthMode.STAFF, AuthMode.ADMIN -> "Sign In Securely"
                        AuthMode.ACCEPT_INVITE -> "Activate Account"
                        AuthMode.RESET_PASSWORD -> "Update Password"
                    },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (onEnterDemoMode != null) {
            HorizontalDivider(color = fieldBorderColor.copy(alpha = 0.7f))
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onEnterDemoMode,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, GoldAccent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isDarkSurface) GoldAccent.copy(alpha = 0.14f) else GoldSoftTint,
                        contentColor = if (isDarkSurface) GoldShimmer else ForestCanopy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("auth_enter_demo")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = if (isDarkSurface) GoldShimmer else GoldDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Explore Interactive Preview",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Text(
                    text = "QA preview uses isolated synthetic Adelaide records — no production access, emails, or payments.",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedTextColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (onUseLegacyWebLogin != null) {
            TextButton(
                onClick = onUseLegacyWebLogin,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
            ) {
                Text(
                    text = "Open Classic Web Workspace",
                    color = if (isDarkSurface) GoldShimmer else ForestGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PrimaryAuthSegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    isDarkSurface: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        selected && isDarkSurface -> ForestActive
        selected -> ForestGreen
        else -> Color.Transparent
    }
    val fg = when {
        selected -> PureWhite
        isDarkSurface -> Color(0xFFC9D6D0)
        else -> DeepInk
    }
    val iconTint = when {
        selected -> GoldShimmer
        isDarkSurface -> GoldAccent
        else -> ForestGreen
    }
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = bg,
        border = if (selected) BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)) else null,
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecondaryAuthModePill(
    label: String,
    selected: Boolean,
    isDarkSurface: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        selected && isDarkSurface -> GoldAccent.copy(alpha = 0.22f)
        selected -> GoldSoftTint
        else -> Color.Transparent
    }
    val borderColor = when {
        selected -> GoldAccent
        isDarkSurface -> Color(0xFF3E554C)
        else -> Color(0xFFD0CBBF)
    }
    val fg = when {
        selected && isDarkSurface -> GoldShimmer
        selected -> GoldDeep
        isDarkSurface -> Color(0xFFB7C7C0)
        else -> MutedSage
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .heightIn(min = 40.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    onDone: () -> Unit,
    colors: androidx.compose.material3.TextFieldColors,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = colors,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(
                onClick = onToggleVisible,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("auth_toggle_password")
            ) {
                Surface(
                    shape = CircleShape,
                    color = GoldAccent.copy(alpha = 0.15f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (visible) "Hide password" else "Show password",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
