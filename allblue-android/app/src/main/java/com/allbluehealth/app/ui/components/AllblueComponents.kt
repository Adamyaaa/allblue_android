package com.allbluehealth.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.R
import com.allbluehealth.app.data.AllblueFixtures
import com.allbluehealth.app.data.LocalizedCopy
import com.allbluehealth.app.model.AppLanguage
import com.allbluehealth.app.model.ConsentKind
import com.allbluehealth.app.model.ParentConsent
import com.allbluehealth.app.model.ParentInviteCreated
import com.allbluehealth.app.model.SyncMode
import com.allbluehealth.app.ui.motion.springPressScale
import com.allbluehealth.app.ui.theme.AllblueBorder
import com.allbluehealth.app.ui.theme.AllblueCard
import com.allbluehealth.app.ui.theme.AllblueDisplayFamily
import com.allbluehealth.app.ui.theme.AllblueIce
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMonoFamily
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueOk
import com.allbluehealth.app.ui.theme.AllblueOkSoft
import com.allbluehealth.app.ui.theme.AllbluePrimary

@Composable
fun AllblueLogoMark(size: Dp = 32.dp) {
    Image(
        painter = painterResource(id = R.drawable.ic_allblue_mark),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size)
    )
}

@Composable
fun AllblueWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "allblue"
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AllblueLogoMark(size = 28.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "allblue",
            fontFamily = AllblueDisplayFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AllblueInk
        )
    }
}

@Composable
fun LanguagePill(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = AllblueIce,
        border = BorderStroke(1.dp, AllblueBorder)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            AppLanguage.entries.forEach { lang ->
                val isSelected = lang == selected
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) AllblueInk else Color.Transparent)
                        .clickable { onSelect(lang) }
                        .semantics {
                            this.selected = isSelected
                            this.role = Role.Tab
                            this.contentDescription = lang.displayName
                        }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lang.shortLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) Color.White else AllblueMuted
                    )
                }
            }
        }
    }
}

@Composable
fun AllblueTopBar(
    language: AppLanguage,
    switchLabel: String,
    privacyLabel: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenPrivacy: () -> Unit,
    onSwitchRole: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AllblueWordmark()
        Row(verticalAlignment = Alignment.CenterVertically) {
            LanguagePill(selected = language, onSelect = onSelectLanguage)
            IconButton(
                onClick = onOpenPrivacy,
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = privacyLabel,
                    tint = AllblueMuted
                )
            }
            TextButton(
                onClick = onSwitchRole,
                modifier = Modifier.heightIn(min = 46.dp)
            ) {
                Text(
                    text = switchLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AllblueMuted
                )
            }
        }
    }
}

@Composable
fun AllblueCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AllblueCard,
    borderColor: Color = AllblueBorder,
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = if (onClick != null) {
        modifier
            .springPressScale(interactionSource)
            .fillMaxWidth()
    } else {
        modifier.fillMaxWidth()
    }

    if (onClick != null) {
        Surface(
            modifier = baseModifier,
            onClick = onClick,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(24.dp),
            color = containerColor,
            shadowElevation = shadowElevation,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    } else {
        Surface(
            modifier = baseModifier,
            shape = RoundedCornerShape(24.dp),
            color = containerColor,
            shadowElevation = shadowElevation,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color = AllblueIce,
    textColor: Color = AllblueInk,
    leadingDot: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingDot != null) {
            leadingDot()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun AvatarBadge(
    initials: String,
    @DrawableRes photoRes: Int? = null,
    contentDescription: String? = null,
    backgroundColor: Color = AllblueIce,
    textColor: Color = AllblueInk,
    size: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        if (photoRes != null) {
            Image(
                painter = painterResource(id = photoRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

@Composable
fun SectionKicker(
    text: String,
    color: Color = AllblueMuted,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        fontFamily = AllblueMonoFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.2.sp,
        color = color
    )
}

@Composable
fun PrivacyConsentDialog(
    copy: LocalizedCopy,
    familyFirstName: String = "",
    parentFirstName: String = "",
    consent: ParentConsent,
    syncMode: SyncMode = SyncMode.OFFLINE_DEMO,
    onRetrySync: () -> Unit = {},
    onToggleConsent: (ConsentKind) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val items = listOf(
        Triple(ConsentKind.VITALS, copy.shareVitals, consent.vitals),
        Triple(ConsentKind.MEDICINES, copy.shareMedicines, consent.medicines),
        Triple(ConsentKind.CARE_NOTES, copy.shareNotes, consent.careNotes),
        Triple(ConsentKind.MOOD, copy.shareMood, consent.mood),
        Triple(ConsentKind.PHOTOS, copy.sharePhotos, consent.photos)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = copy.privacyTitleFor(familyFirstName),
                style = MaterialTheme.typography.titleLarge,
                color = AllblueInk
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = copy.privacySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                items.forEach { (kind, label, checked) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onToggleConsent(kind) }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AllblueInk,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = checked,
                            onCheckedChange = { onToggleConsent(kind) }
                        )
                    }
                }
                HorizontalDivider(color = AllblueBorder, modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLive = syncMode == SyncMode.LIVE_NEON
                    StatusPill(
                        text = if (isLive) copy.syncLiveLabel else copy.syncOfflineLabel,
                        backgroundColor = if (isLive) AllblueOkSoft else AllblueIce,
                        textColor = if (isLive) AllblueOk else AllblueMuted
                    )
                    TextButton(
                        onClick = onRetrySync,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(copy.syncRetryLabel, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { openUrl(context, AllblueFixtures.PRIVACY_URL) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(copy.privacyPolicy, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = { openUrl(context, AllblueFixtures.TERMS_URL) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(copy.termsLabel, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
            ) {
                Text(copy.closeLabel)
            }
        }
    )
}

@Composable
fun InviteParentDialog(
    copy: LocalizedCopy,
    invite: ParentInviteCreated?,
    busy: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var copied by remember(invite?.code) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AllblueCard,
        title = {
            Text(
                text = copy.inviteParentTitle,
                fontFamily = AllblueDisplayFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = AllblueInk
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = copy.inviteParentSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AllblueMuted
                )

                when {
                    busy -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = AllbluePrimary
                            )
                        }
                    }

                    !error.isNullOrBlank() -> {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC81E3A),
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedButton(
                            onClick = onRetry,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(copy.syncRetryLabel, color = AllbluePrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    invite != null -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AllblueIce,
                            border = BorderStroke(1.dp, AllblueBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = invite.code,
                                    fontFamily = AllblueMonoFamily,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AllblueInk
                                )
                                Text(
                                    text = invite.shareUrl,
                                    fontFamily = AllblueMonoFamily,
                                    fontSize = 12.sp,
                                    color = AllbluePrimary
                                )
                            }
                        }

                        Button(
                            onClick = { shareInviteLink(context, invite) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = AllbluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                        ) {
                            Text(copy.shareInviteLinkLabel, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                copyTextToClipboard(context, "allblue invite", invite.shareUrl)
                                copied = true
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, AllblueBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (copied) copy.copiedLabel else copy.copyLinkLabel,
                                color = if (copied) AllblueOk else AllblueInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AllblueInk)
            ) {
                Text(copy.closeLabel)
            }
        }
    )
}

private fun shareInviteLink(context: Context, invite: ParentInviteCreated) {
    val message = buildString {
        append("Join ")
        append(invite.circleTitle.ifBlank { "our family care circle" })
        append(" as Parent on allblue:\n")
        append(invite.shareUrl)
        append("\n\nOr open the allblue app and enter code: ")
        append(invite.code)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join allblue as Parent")
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, "Share parent invite link"))
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
}
