package com.rickperuse.reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rickperuse.reader.data.model.ReaderTheme

@Composable
fun ThemePanel(
    themes: List<ReaderTheme>,
    activeTheme: ReaderTheme,
    onSelect: (ReaderTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            "Theme",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = activeTheme.text
        )
        Spacer(modifier = Modifier.height(16.dp))

        themes.forEach { theme ->
            val isActive = theme.id == activeTheme.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (isActive) Modifier.border(2.dp, theme.accent, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .clickable { onSelect(theme) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Color preview
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(theme.background)
                        .border(1.dp, Color.Gray.copy(alpha = 0.3f), CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    theme.name,
                    fontSize = 14.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    color = activeTheme.text
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
