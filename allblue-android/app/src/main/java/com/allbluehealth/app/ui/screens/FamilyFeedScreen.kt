package com.allbluehealth.app.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.allbluehealth.app.data.AppCopy
import com.allbluehealth.app.ui.components.AllblueCard
import com.allbluehealth.app.ui.components.AvatarBadge
import com.allbluehealth.app.ui.components.StatusPill
import com.allbluehealth.app.ui.motion.softIn
import com.allbluehealth.app.ui.state.AllblueUiState
import com.allbluehealth.app.ui.theme.AllblueGround
import com.allbluehealth.app.ui.theme.AllblueInk
import com.allbluehealth.app.ui.theme.AllblueMuted
import com.allbluehealth.app.ui.theme.AllblueSos
import com.allbluehealth.app.ui.theme.AllblueTheme

@Composable
fun FamilyFeedScreen(
    state: AllblueUiState,
    onToggleHeart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = AppCopy.forLanguage(state.language)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AllblueGround)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = copy.familyPhotosTitle,
            style = MaterialTheme.typography.headlineLarge,
            color = AllblueInk,
            modifier = Modifier.softIn(index = 0)
        )

        if (state.feedPosts.isEmpty()) {
            AllblueCard(modifier = Modifier.softIn(index = 1)) {
                Text(
                    text = "No family moments shared yet. Complete today's blue hour habits to post your first celebration.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AllblueMuted
                )
            }
        }

        state.feedPosts.forEachIndexed { idx, post ->
            val hearted = post.hearts.isNotEmpty()
            val heartScale by animateFloatAsState(
                targetValue = if (hearted) 1.14f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "heartPop_${post.id}"
            )

            AllblueCard(modifier = Modifier.softIn(index = idx + 1)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(
                            initials = post.author.take(1),
                            photoRes = post.authorPhotoRes,
                            contentDescription = post.author,
                            size = 46.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = post.author,
                                style = MaterialTheme.typography.titleMedium,
                                color = AllblueInk
                            )
                            Text(
                                text = "${post.relation} · ${post.timeAgo}",
                                fontSize = 13.sp,
                                color = AllblueMuted
                            )
                        }
                    }
                    StatusPill(text = post.relation)
                }

                if (post.photoRes != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        painter = painterResource(id = post.photoRes),
                        contentDescription = post.photoAlt.ifBlank { post.caption },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AllblueInk
                )

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onToggleHeart(post.id) },
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = if (hearted) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = AllblueSos,
                        modifier = Modifier.graphicsLayer {
                            scaleX = heartScale
                            scaleY = heartScale
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (post.hearts.isEmpty()) copy.sendHeart else "${post.hearts.size} · ${post.hearts.joinToString(", ")}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun FamilyFeedScreenPreview() {
    AllblueTheme {
        FamilyFeedScreen(
            state = AllblueUiState(),
            onToggleHeart = {}
        )
    }
}
