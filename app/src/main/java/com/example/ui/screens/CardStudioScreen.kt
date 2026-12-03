package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CardTemplate
import com.example.domain.model.Poem
import com.example.ui.components.MrMonogramLogo
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.urduTextStyle
import com.example.ui.util.ShareAndClipboardHelper
import kotlinx.coroutines.launch

@Composable
fun CardStudioScreen(
    poem: Poem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTemplate by remember { mutableStateOf(CardTemplate.OBSIDIAN_GOLD) }
    var showRoman by remember { mutableStateOf(poem.roman.isNotBlank()) }
    var isProcessing by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("card_studio_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = "Image Card Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "WhatsApp & Instagram Status Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live 4:5 Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.8f)
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(selectedTemplate.startColor),
                                Color(selectedTemplate.endColor)
                            )
                        )
                    )
                    .padding(14.dp)
            ) {
                // Double Gold Frame Preview
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.2.dp,
                            color = Color(selectedTemplate.frameColor).copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(6.dp)
                        .border(
                            width = 0.6.dp,
                            color = Color(selectedTemplate.frameColor).copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${poem.category.uppercase()}  •  ${poem.type.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                                color = Color(selectedTemplate.signatureColor)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(2.dp)
                                    .background(CrimsonPrimary)
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = poem.urdu,
                                    style = urduTextStyle(
                                        fontSizeSp = if (poem.urdu.lines().size > 4) 17f else 20f,
                                        lineSpacingMultiplier = 1.85f
                                    ),
                                    color = Color(selectedTemplate.urduColor),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (showRoman && poem.roman.isNotBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = poem.roman,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    ),
                                    color = Color(selectedTemplate.romanColor),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = Color(selectedTemplate.frameColor).copy(alpha = 0.35f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MrMonogramLogo(size = 34.dp)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "— ${poem.author}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(selectedTemplate.signatureColor)
                                    )
                                    Text(
                                        text = "MR DEVIL POETRY",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                        color = Color(selectedTemplate.romanColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Template Picker
            Text(
                text = "Card Templates",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(CardTemplate.entries, key = { it.name }) { template ->
                    val selected = template == selectedTemplate
                    Surface(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { selectedTemplate = template }
                            .testTag("card_template_${template.name}"),
                        shape = MaterialTheme.shapes.small,
                        color = Color(template.startColor),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 0.75.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color(template.frameColor).copy(alpha = 0.45f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = template.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(template.urduColor)
                            )
                        }
                    }
                }
            }

            if (poem.roman.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Include Roman Urdu on card",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Switch(
                        checked = showRoman,
                        onCheckedChange = { showRoman = it }
                    )
                }
            }
        }

        // Bottom Save & Share Buttons
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isProcessing) return@OutlinedButton
                        scope.launch {
                            isProcessing = true
                            val bmp = ShareAndClipboardHelper.renderPoemCardBitmap(
                                context, poem, selectedTemplate, showRoman
                            )
                            val result = ShareAndClipboardHelper.saveBitmapToGallery(context, bmp)
                            isProcessing = false
                            result.onSuccess { msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, "Save failed: ${err.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_card_gallery_btn")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Gallery")
                }

                Button(
                    onClick = {
                        if (isProcessing) return@Button
                        scope.launch {
                            isProcessing = true
                            val bmp = ShareAndClipboardHelper.renderPoemCardBitmap(
                                context, poem, selectedTemplate, showRoman
                            )
                            isProcessing = false
                            ShareAndClipboardHelper.sharePoemImageCard(context, bmp)
                        }
                    },
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_card_image_btn")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Image")
                    }
                }
            }
        }
    }
}
