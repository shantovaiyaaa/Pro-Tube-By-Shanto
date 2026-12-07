package com.shanto.protube.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shanto.protube.R
import com.shanto.protube.ui.components.openExternalUrl
import com.shanto.protube.ui.theme.DevGlassBorder
import com.shanto.protube.ui.theme.DevGlassFill
import com.shanto.protube.ui.theme.DevGreenDot
import com.shanto.protube.ui.theme.DevLightBlue
import com.shanto.protube.ui.theme.DevNavyBottom
import com.shanto.protube.ui.theme.DevNavyMid
import com.shanto.protube.ui.theme.DevNavyTop
import com.shanto.protube.ui.theme.DevPrimaryBlue

private const val URL_FACEBOOK = "https://www.facebook.com/shantovaiyaaa"
private const val URL_INSTAGRAM = "https://www.instagram.com/_shanto.islam_"
private const val URL_WHATSAPP = "https://wa.me/8801893766404"
private const val URL_TELEGRAM = "https://t.me/itsmeyourbrother"
private const val URL_TIKTOK = "https://www.tiktok.com/@shantovaiyaaa"

private data class ServiceItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
)

private val ShantoServices = listOf(
    ServiceItem(Icons.Default.Security, "Cybersecurity Support", "Authorized digital assistance"),
    ServiceItem(Icons.Default.Shield, "Facebook Account Support", "Official recovery guidance"),
    ServiceItem(Icons.Default.Campaign, "Social Media Ads", "Creative ads & campaigns"),
    ServiceItem(Icons.Default.Language, "Website Development", "Websites & landing pages"),
    ServiceItem(Icons.Default.PhoneIphone, "Apple Account Assistance", "Setup & troubleshooting"),
    ServiceItem(Icons.Default.PhoneAndroid, "Mobile Device Support", "Authorized owner support"),
)

@Composable
fun DeveloperTabScreen(
    modifier: Modifier = Modifier,
) {
    ShantoPortfolioContent(
        showConnectBlock = true,
        profilePhotoSize = 144.dp,
        modifier = modifier,
    )
}

@Composable
fun FirstLaunchWelcomeDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    BackHandler {
        onDismiss()
    }

    // Full-screen 60% black dimmed backdrop; outside taps are consumed and do NOT dismiss
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.60f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .testTag("welcome_dialog_backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, Color(0xFF739BFF).copy(alpha = 0.30f)),
            color = Color.Transparent,
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .aspectRatio(3f / 4f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag("welcome_dialog_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(DevNavyTop, DevNavyMid, DevNavyBottom),
                        )
                    ),
            ) {
                // Scrollable developer bio area
                ShantoPortfolioContent(
                    showConnectBlock = false,
                    profilePhotoSize = 120.dp,
                    extraBottomPaddingDp = 16,
                    applyGradientBackground = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                // Pinned bottom buttons outside the scroll area
                HorizontalDivider(
                    thickness = 1.dp,
                    color = Color(0xFF739BFF).copy(alpha = 0.25f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DevNavyBottom.copy(alpha = 0.96f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("welcome_cancel_button"),
                    ) {
                        Text(
                            text = "Cancel",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        )
                    }

                    Button(
                        onClick = {
                            openExternalUrl(context, URL_WHATSAPP)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DevPrimaryBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("welcome_contact_button"),
                    ) {
                        Text(
                            text = "Contact",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShantoPortfolioContent(
    showConnectBlock: Boolean,
    profilePhotoSize: Dp = 144.dp,
    extraBottomPaddingDp: Int = 24,
    applyGradientBackground: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val baseModifier = if (applyGradientBackground) {
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DevNavyTop, DevNavyMid, DevNavyBottom),
                )
            )
    } else {
        modifier.fillMaxSize()
    }

    Column(
        modifier = baseModifier
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = extraBottomPaddingDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1. Top row: "SHANTO / DIGITAL" on left, pill "Available for projects" with green dot on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SHANTO / DIGITAL",
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            )

            Surface(
                color = DevGlassFill,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, DevGlassBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DevGreenDot),
                    )
                    Text(
                        text = "Available for projects",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (profilePhotoSize < 130.dp) 20.dp else 28.dp))

        // 2. Large circular profile photo with glowing gradient ring
        Box(
            modifier = Modifier
                .size(profilePhotoSize)
                .shadow(
                    elevation = 24.dp,
                    shape = CircleShape,
                    ambientColor = DevLightBlue,
                    spotColor = DevPrimaryBlue,
                )
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF38BDF8),
                            Color(0xFF3B82F6),
                            Color(0xFF818CF8),
                            Color(0xFF22D3EE),
                            Color(0xFF38BDF8),
                        )
                    )
                )
                .padding(4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.shanto_profile),
                contentDescription = "Shanto Islam",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(2.dp, DevNavyTop, CircleShape),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 3. PERSONAL PORTFOLIO, Shanto Islam, SOCIAL EXPERT, quote
        Text(
            text = "PERSONAL PORTFOLIO",
            color = DevLightBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 3.2.sp,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Shanto Islam",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = DevGlassFill,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, DevGlassBorder),
        ) {
            Text(
                text = "SOCIAL EXPERT",
                color = DevLightBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.90f))) {
                    append("“Dream Big, ")
                }
                withStyle(SpanStyle(color = DevLightBlue, fontWeight = FontWeight.Bold)) {
                    append("Work Hard")
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.90f))) {
                    append("” 🚀")
                }
            },
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(22.dp))

        // 4. Row of 5 circular social buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SocialIconButton(
                label = "Facebook",
                testTag = "social_facebook",
                onClick = { openExternalUrl(context, URL_FACEBOOK) },
            ) {
                Text(
                    text = "f",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            SocialIconButton(
                label = "Instagram",
                testTag = "social_instagram",
                onClick = { openExternalUrl(context, URL_INSTAGRAM) },
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.5.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 1.4.dp.toPx(),
                        center = Offset(size.width * 0.76f, size.height * 0.24f),
                    )
                }
            }

            SocialIconButton(
                label = "WhatsApp",
                testTag = "social_whatsapp",
                onClick = { openExternalUrl(context, URL_WHATSAPP) },
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawCircle(
                        color = Color.White,
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(size.width * 0.34f, size.height * 0.38f),
                        end = Offset(size.width * 0.64f, size.height * 0.66f),
                        strokeWidth = 2.3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            SocialIconButton(
                label = "Telegram",
                testTag = "social_telegram",
                onClick = { openExternalUrl(context, URL_TELEGRAM) },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Telegram",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            SocialIconButton(
                label = "TikTok",
                testTag = "social_tiktok",
                onClick = { openExternalUrl(context, URL_TIKTOK) },
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "TikTok",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // 5. Services section
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "WHAT I CAN HELP WITH",
                color = DevLightBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.2.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "My Services",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 2-column grid of six glass cards
            ShantoServices.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { service ->
                        GlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(DevLightBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = service.icon,
                                        contentDescription = service.title,
                                        tint = DevLightBlue,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = service.title,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 18.sp,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = service.subtitle,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Let's Connect section (Developer Tab only)
        if (showConnectBlock) {
            Spacer(modifier = Modifier.height(18.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                ) {
                    Text(
                        text = "LET'S CONNECT",
                        color = DevLightBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Let's create something great.",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 28.sp,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Have a question or need a digital service? Send me a message anytime.",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { openExternalUrl(context, URL_WHATSAPP) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DevPrimaryBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("developer_contact_me_button"),
                    ) {
                        Text(
                            text = "Contact Me ›",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 7. Footer
        Text(
            text = "✦ THANKS FOR VISITING ♡",
            color = DevLightBlue.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "© SHANTO ISLAM",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.4.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        color = DevGlassFill,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, DevGlassBorder),
        modifier = modifier,
    ) {
        content()
    }
}

@Composable
private fun SocialIconButton(
    label: String,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(DevGlassFill)
            .border(1.dp, DevGlassBorder, CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}
