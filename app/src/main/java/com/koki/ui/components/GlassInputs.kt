package com.koki.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.koki.ui.theme.Koki

@Composable
fun kokiTextFieldColors(isError: Boolean = false): TextFieldColors {
    val p = Koki.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = p.ink,
        unfocusedTextColor = p.ink,
        disabledTextColor = p.inkFaint,
        focusedContainerColor = p.fieldFill,
        unfocusedContainerColor = p.fieldFill,
        disabledContainerColor = p.fieldFill,
        cursorColor = p.accent,
        focusedBorderColor = if (isError) p.danger else p.accent.copy(alpha = 0.8f),
        unfocusedBorderColor = if (isError) p.danger.copy(alpha = 0.7f) else p.fieldBorder,
        disabledBorderColor = p.fieldBorder,
        errorBorderColor = p.danger,
        focusedLabelColor = p.accent,
        unfocusedLabelColor = p.inkMuted,
        focusedPlaceholderColor = p.inkFaint,
        unfocusedPlaceholderColor = p.inkFaint,
        focusedLeadingIconColor = p.accent,
        unfocusedLeadingIconColor = p.inkMuted,
        focusedTrailingIconColor = p.accent,
        unfocusedTrailingIconColor = p.inkMuted,
        focusedSupportingTextColor = p.inkMuted,
        unfocusedSupportingTextColor = p.inkMuted,
        errorSupportingTextColor = p.danger
    )
}

@Composable
fun KokiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 8,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    val p = Koki.palette
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it, style = MaterialTheme.typography.bodyLarge) } },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, modifier = Modifier.size(19.dp)) }
        },
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let { { Text(it, style = MaterialTheme.typography.bodySmall) } },
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(18.dp),
        colors = kokiTextFieldColors(isError)
    )
}

@Composable
fun KokiTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val p = Koki.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            onClick = onBack
        )
        Spacer(Modifier.width(14.dp))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = p.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing()
    }
}

@Composable
fun kokiSliderColors() = SliderDefaults.colors(
    thumbColor = Koki.palette.accent,
    activeTrackColor = Koki.palette.accent,
    inactiveTrackColor = Koki.palette.fieldBorder,
    activeTickColor = Koki.palette.onAccent.copy(alpha = 0.4f),
    inactiveTickColor = Koki.palette.inkFaint
)
