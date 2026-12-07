package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleSignInHelper
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneMuted
import com.example.ui.theme.DeepBronzeGold
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MicEmerald
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OnyxCard
import com.example.ui.theme.OnyxElevated
import com.example.ui.theme.RoyalGold

private data class DialCountry(val flag: String, val name: String, val code: String)

private val DIAL_COUNTRIES = listOf(
    DialCountry("🇵🇰", "Pakistan", "+92"),
    DialCountry("🇸🇦", "Saudi Arabia", "+966"),
    DialCountry("🇦🇪", "UAE", "+971"),
    DialCountry("🇹🇷", "Türkiye", "+90"),
    DialCountry("🇪🇬", "Egypt", "+20"),
    DialCountry("🇮🇳", "India", "+91"),
    DialCountry("🇺🇸", "United States", "+1")
)

private enum class AuthScreenStep {
    LANDING, PHONE_LOGIN
}

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var step by remember { mutableStateOf(AuthScreenStep.LANDING) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var legalDialogTitle by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        GoogleSignInHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { }
        )
    }

    BackHandler(enabled = step == AuthScreenStep.PHONE_LOGIN) {
        step = AuthScreenStep.LANDING
        errorMessage = null
    }

    when (step) {
        AuthScreenStep.LANDING -> AuthLandingView(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onGoogleClick = {
                errorMessage = null
                isLoading = true
                GoogleSignInHelper.onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    },
                    onAuthCancelled = {
                        isLoading = false
                    }
                )
            },
            onPhoneClick = {
                errorMessage = null
                step = AuthScreenStep.PHONE_LOGIN
            },
            onOpenAgreement = { legalDialogTitle = "User Agreement" },
            onOpenPrivacy = { legalDialogTitle = "Privacy Policy" }
        )

        AuthScreenStep.PHONE_LOGIN -> PhoneLoginView(
            isLoading = isLoading,
            errorMessage = errorMessage,
            onBack = {
                errorMessage = null
                step = AuthScreenStep.LANDING
            },
            onSendOtp = { e164Phone, onCodeSent ->
                errorMessage = null
                isLoading = true
                GoogleSignInHelper.sendPhoneOtp(
                    context = context,
                    e164Phone = e164Phone,
                    scope = scope,
                    onCodeSent = { verId ->
                        isLoading = false
                        onCodeSent(verId)
                    },
                    onAutoVerified = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    }
                )
            },
            onVerifyOtp = { verId, code ->
                errorMessage = null
                isLoading = true
                GoogleSignInHelper.verifyPhoneOtp(
                    verificationId = verId,
                    smsCode = code,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    }
                )
            },
            onSwitchToGoogle = {
                errorMessage = null
                step = AuthScreenStep.LANDING
            }
        )
    }

    legalDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { legalDialogTitle = null },
            containerColor = OnyxCard,
            title = { Text(title, color = ChampagneGold) },
            text = {
                Text(
                    text = if (title == "User Agreement") {
                        "Welcome to BLACK VOICE CHAT (Owner: BLACK). Users must be respectful in voice rooms, refrain from harassment or unauthorized spam, and follow room host moderation rules."
                    } else {
                        "BLACK VOICE CHAT uses Firebase Authentication (Google Sign-In and Phone SMS OTP) and Cloud Firestore to sync your room presence, profile, and virtual wallet."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
            },
            confirmButton = {
                TextButton(onClick = { legalDialogTitle = null }) {
                    Text("Close", color = ChampagneGold)
                }
            }
        )
    }
}

@Composable
private fun AuthLandingView(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleClick: () -> Unit,
    onPhoneClick: () -> Unit,
    onOpenAgreement: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Tilted Polaroid Voice-Party Collage + Overlapping Logo (matching screenshot)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E0D0A))
                ) {
                    // Tilted Polaroid Lounge Tiles
                    CollagePolaroidCard(
                        title = "VIP Lounge",
                        subtitle = "Host: BLACK",
                        icon = Icons.Default.WorkspacePremium,
                        tiltDegrees = -7f,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-10).dp, y = 12.dp)
                            .size(width = 148.dp, height = 186.dp)
                    )
                    CollagePolaroidCard(
                        title = "Royal Stage",
                        subtitle = "Live 50 Mics",
                        icon = Icons.Default.Mic,
                        tiltDegrees = 3f,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 20.dp)
                            .size(width = 160.dp, height = 200.dp)
                    )
                    CollagePolaroidCard(
                        title = "Gold Party",
                        subtitle = "24/7 Audio",
                        icon = Icons.Default.HeadsetMic,
                        tiltDegrees = 11f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = 16.dp)
                            .size(width = 148.dp, height = 186.dp)
                    )
                    CollagePolaroidCard(
                        title = "Crown Room",
                        subtitle = "Aristocracy",
                        icon = Icons.Default.Star,
                        tiltDegrees = -8f,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 16.dp, y = (-26).dp)
                            .size(width = 138.dp, height = 164.dp)
                    )
                    CollagePolaroidCard(
                        title = "Night Club",
                        subtitle = "PK Arena",
                        icon = Icons.Default.GraphicEq,
                        tiltDegrees = 9f,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-14).dp, y = (-22).dp)
                            .size(width = 138.dp, height = 164.dp)
                    )

                    // Smooth bottom fade into ObsidianBlack
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, ObsidianBlack)
                                )
                            )
                    )
                }

                // Centered Rounded Square App Icon overlapping collage horizon
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(2.dp, RoyalGold),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .size(104.dp)
                        .offset(y = 14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.black_voice_chat_emblem),
                        contentDescription = "BLACK VOICE CHAT Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Lower Welcome Headline, Auth Buttons & Agreement Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(26.dp))
                    Text(
                        text = "BLACK VOICE CHAT",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Live party,\nhave fun online!",
                        style = TextStyle(
                            fontSize = 31.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            color = IvoryText
                        ),
                        textAlign = TextAlign.Center
                    )

                    if (errorMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = AlertCrimson.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AlertCrimson)
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // "Recently" Tooltip + Circular Google & Phone Login Buttons
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.width(190.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.align(Alignment.CenterStart)
                        ) {
                            Surface(
                                color = OnyxElevated,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, GoldBorder)
                            ) {
                                Text(
                                    text = "Recently",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                            Canvas(modifier = Modifier.size(width = 12.dp, height = 6.dp)) {
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, 0f)
                                    lineTo(size.width / 2f, size.height)
                                    close()
                                }
                                drawPath(path, color = OnyxElevated)
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Circular Google Sign-In Button
                        Surface(
                            color = IvoryText,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.5.dp, RoyalGold),
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isLoading, onClick = onGoogleClick)
                                .testTag("google_sign_in_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = ObsidianBlack,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    GoogleGMark(modifier = Modifier.size(26.dp))
                                }
                            }
                        }

                        // Circular Phone / SMS Login Button
                        Surface(
                            color = OnyxElevated,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.5.dp, GoldBorder),
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isLoading, onClick = onPhoneClick)
                                .testTag("phone_sign_in_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = "Phone SMS Login",
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Bottom Legal Links Row
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = "Sign in to agree ",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneMuted
                        )
                        Text(
                            text = "<Agreement>",
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                            color = ChampagneGold,
                            modifier = Modifier.clickable(onClick = onOpenAgreement)
                        )
                        Text(
                            text = " And ",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneMuted
                        )
                        Text(
                            text = "<Privacy Policy>",
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                            color = ChampagneGold,
                            modifier = Modifier.clickable(onClick = onOpenPrivacy)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneLoginView(
    isLoading: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSendOtp: (e164Phone: String, onCodeSent: (String) -> Unit) -> Unit,
    onVerifyOtp: (verificationId: String, smsCode: String) -> Unit,
    onSwitchToGoogle: () -> Unit
) {
    var selectedCountry by remember { mutableStateOf(DIAL_COUNTRIES.first()) }
    var countryMenuOpen by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }

    // Slanted top card shape matching the uploaded Phone Login screenshot
    val slantedCardShape = remember {
        GenericShape { size, _ ->
            val drop = size.height * 0.08f
            moveTo(0f, drop)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E1A12), ObsidianBlack)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar: <   SMS Login   Google Login
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("phone_login_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = IvoryText,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Phone Login",
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                    fontWeight = FontWeight.Medium
                )
                TextButton(onClick = onSwitchToGoogle) {
                    Text("Google", color = ChampagneGold, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Slanted Top Rounded Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .clip(slantedCardShape)
                    .background(OnyxCard)
                    .border(1.dp, GoldBorder, RoundedCornerShape(28.dp))
                    .padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 28.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Country Pill Selector
                    Box {
                        Surface(
                            color = OnyxElevated,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, GoldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clickable { countryMenuOpen = true }
                                .testTag("country_selector_pill")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(selectedCountry.flag, fontSize = 20.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(selectedCountry.name, color = IvoryText, style = MaterialTheme.typography.bodyLarge)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Select Country",
                                    tint = ChampagneMuted
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = countryMenuOpen,
                            onDismissRequest = { countryMenuOpen = false },
                            containerColor = OnyxElevated
                        ) {
                            DIAL_COUNTRIES.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.flag}  ${c.name} (${c.code})", color = IvoryText) },
                                    onClick = {
                                        selectedCountry = c
                                        countryMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Phone Number Pill
                    Surface(
                        color = OnyxElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedCountry.code,
                                color = ChampagneGold,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text("  |  ", color = GoldBorder)
                            BasicTextField(
                                value = phoneDigits,
                                onValueChange = { phoneDigits = it.filter { ch -> ch.isDigit() }.take(15) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                textStyle = TextStyle(color = IvoryText, fontSize = 15.sp),
                                cursorBrush = SolidColor(ChampagneGold),
                                decorationBox = { inner ->
                                    if (phoneDigits.isEmpty()) {
                                        Text("Input your phone number", color = ChampagneMuted, fontSize = 15.sp)
                                    }
                                    inner()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("phone_number_input")
                            )
                        }
                    }

                    // SMS Verification Code Pill + Send Code button
                    Surface(
                        color = OnyxElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 18.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(color = IvoryText, fontSize = 15.sp),
                                cursorBrush = SolidColor(ChampagneGold),
                                decorationBox = { inner ->
                                    if (otpCode.isEmpty()) {
                                        Text("Enter 6-digit SMS code", color = ChampagneMuted, fontSize = 15.sp)
                                    }
                                    inner()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sms_otp_input")
                            )
                            TextButton(
                                enabled = phoneDigits.length >= 7 && !isLoading,
                                onClick = {
                                    val normalized = phoneDigits.trimStart('0')
                                    onSendOtp("${selectedCountry.code}$normalized") { verId ->
                                        verificationId = verId
                                    }
                                },
                                modifier = Modifier.testTag("send_otp_button")
                            ) {
                                Text(
                                    text = if (verificationId == null) "Send Code" else "Resend",
                                    color = if (phoneDigits.length >= 7) ChampagneGold else ChampagneMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (verificationId != null) {
                        Text(
                            text = "SMS code sent to ${selectedCountry.code}$phoneDigits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MicEmerald
                        )
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    val canLogin = !isLoading && verificationId != null && otpCode.length >= 4
                    Button(
                        enabled = canLogin,
                        onClick = {
                            val verId = verificationId ?: return@Button
                            onVerifyOtp(verId, otpCode)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = ObsidianBlack,
                            disabledContainerColor = OnyxElevated,
                            disabledContentColor = ChampagneMuted
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("phone_submit_login_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = ObsidianBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Login", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollagePolaroidCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OnyxElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(3.dp, IvoryText.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier.rotate(tiltDegrees)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF282012), OnyxCard, ObsidianBlack)
                    )
                )
                .padding(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChampagneGold.copy(alpha = 0.9f),
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center)
                    .offset(y = (-8).dp)
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = ChampagneGold, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ChampagneMuted)
            }
        }
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val r = size.minDimension / 2f - strokeWidth / 2f
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = androidx.compose.ui.geometry.Size(r * 2f, r * 2f)
        // Red top-right
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -145f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right-bottom + crossbar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.94f, size.height * 0.5f),
            strokeWidth = strokeWidth
        )
    }
}
