package com.freedom.player.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.ui.LocalFreedomColors

@Composable
fun ThinToggle(label: String, isChecked: Boolean, onToggle: (Boolean) -> Unit) {
    val colors = LocalFreedomColors.current
    val shape = RoundedCornerShape(4.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onToggle(!isChecked) }
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .border(
                    width = 1.5.dp,
                    color = if (isChecked) colors.accent else Color.Gray.copy(alpha = 0.5f),
                    shape = shape
                )
                .background(if (isChecked) colors.accent else Color.Transparent, shape)
        )
        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            BasicText(label, style = TextStyle(color = colors.text, fontSize = 14.sp))
        }
    }
}
