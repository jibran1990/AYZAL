package app.ayzal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.ayzal.core.model.Ecosystem
import app.ayzal.ui.theme.AyzalColors
import app.ayzal.ui.theme.LocalIsTv
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search

/** Big red primary call-to-action. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(if (compact) 40.dp else 48.dp),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AyzalColors.Red,
            contentColor = AyzalColors.White,
            disabledContainerColor = AyzalColors.Line,
            disabledContentColor = AyzalColors.Dim,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (compact) 16.dp else 20.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Neutral outlined secondary action. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    contentColor: Color = AyzalColors.White,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(if (compact) 40.dp else 48.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AyzalColors.Line),
        contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 20.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AyzalColors.Card,
            contentColor = contentColor,
            disabledContentColor = AyzalColors.Dim,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (compact) 16.dp else 20.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Section title with optional trailing action. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AyzalColors.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = AyzalColors.Red, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun AyzalTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            FocusableScale(onClick = onBack, shape = RoundedCornerShape(50), modifier = Modifier.padding(4.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = AyzalColors.White,
                    modifier = Modifier.padding(8.dp).size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = if (onBack == null) 12.dp else 4.dp)) {
            Text(
                text = title,
                color = AyzalColors.White,
                style = if (LocalIsTv.current) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = AyzalColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        trailing()
    }
}

@Composable
fun LoadingView(modifier: Modifier = Modifier, message: String = "Loading…") {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = AyzalColors.Red, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(12.dp))
        Text(message, color = AyzalColors.Muted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun EmptyView(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AyzalMark(size = 46.dp, primary = AyzalColors.Line, accent = AyzalColors.Red.copy(alpha = 0.7f))
        Spacer(Modifier.height(14.dp))
        Text(title, color = AyzalColors.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(message, color = AyzalColors.Muted, style = MaterialTheme.typography.bodyMedium)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(text = actionLabel, onClick = onAction, compact = true)
        }
    }
}

@Composable
fun ErrorView(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E0B0C))
            .border(1.dp, AyzalColors.Red.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text("Something went wrong", color = AyzalColors.White, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        Text(message, color = AyzalColors.Muted, style = MaterialTheme.typography.bodySmall)
        if (onRetry != null) {
            Spacer(Modifier.height(10.dp))
            SecondaryButton(text = "Retry", onClick = onRetry, icon = Icons.Filled.Refresh, compact = true)
        }
    }
}

/** Small selectable filter/choice chip. */
@Composable
fun AyzalChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: String? = null,
) {
    FocusableScale(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(50)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) AyzalColors.Red else AyzalColors.Card)
                .border(1.dp, if (selected) AyzalColors.Red else AyzalColors.Line, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (leading != null) {
                Text(leading, color = if (selected) AyzalColors.White else AyzalColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = if (selected) AyzalColors.White else AyzalColors.Muted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EcosystemChip(ecosystem: Ecosystem, modifier: Modifier = Modifier) {
    val bg = when (ecosystem) {
        Ecosystem.NUVIO -> Color(0xFF2A0A0C)
        Ecosystem.STREMIO -> Color(0xFF1F1F1F)
        Ecosystem.CLOUDSTREAM -> Color(0xFF101C2C)
    }
    val fg = when (ecosystem) {
        Ecosystem.NUVIO -> AyzalColors.Red
        Ecosystem.STREMIO -> AyzalColors.White
        Ecosystem.CLOUDSTREAM -> Color(0xFF7CC4FF)
    }
    Text(
        text = ecosystem.label,
        color = fg,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/** Branded single-line text field. */
@Composable
fun AyzalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null,
    singleLine: Boolean = true,
    onSubmit: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onSearch = { onSubmit?.invoke() },
        ),
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder, color = AyzalColors.Dim) },
        label = label?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, tint = AyzalColors.Muted) } },
        trailingIcon = trailingIcon?.let { icon ->
            {
                if (onTrailingClick != null) {
                    FocusableScale(onClick = onTrailingClick, shape = RoundedCornerShape(50)) {
                        Icon(icon, contentDescription = null, tint = AyzalColors.Muted, modifier = Modifier.padding(6.dp))
                    }
                } else {
                    Icon(icon, contentDescription = null, tint = AyzalColors.Muted)
                }
            }
        },
        singleLine = singleLine,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AyzalColors.Red,
            unfocusedBorderColor = AyzalColors.Line,
            focusedTextColor = AyzalColors.White,
            unfocusedTextColor = AyzalColors.White,
            cursorColor = AyzalColors.Red,
            focusedContainerColor = AyzalColors.Card,
            unfocusedContainerColor = AyzalColors.Card,
            focusedLabelColor = AyzalColors.Red,
            unfocusedLabelColor = AyzalColors.Muted,
        ),
    )
}

/** Simple labelled value row used in details and settings. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Text(label, color = AyzalColors.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(110.dp))
        Text(value, color = AyzalColors.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

/** Circular icon button with focus support. */
@Composable
fun AyzalIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AyzalColors.White,
) {
    FocusableScale(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(50), onClickLabel = contentDescription) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.padding(10.dp).size(20.dp),
        )
    }
}

/** Row of quick filter chips; horizontally scrollable. */
@Composable
fun ChipRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
