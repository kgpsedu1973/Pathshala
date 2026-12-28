package com.kgps.result.ui.screens.ledger

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.TealPrimary

/**
 * পুনঃব্যবহারযোগ্য আধুনিক Material 3 Expressive Dropdown।
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LedgerSelectDropdown(
    label: String,
    options: List<T>,
    selectedOption: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "নির্বাচন করুন",
    enabled: Boolean = true,
    supportingText: ((T) -> String?)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val displayText = selectedOption?.let(optionLabel).orEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = if (label.isNotBlank()) ({ Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp) }) else null,
            placeholder = { Text(placeholder, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded && enabled) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SlateSurfaceVariant,
                unfocusedContainerColor = SlateSurfaceVariant,
                disabledContainerColor = SlateSurfaceVariant.copy(alpha = 0.6f),
                focusedBorderColor = TealPrimary,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            options.forEach { opt ->
                val sub = supportingText?.invoke(opt)
                val isSelected = selectedOption == opt
                DropdownMenuItem(
                    text = {
                        if (!sub.isNullOrBlank()) {
                            Column {
                                Text(
                                    optionLabel(opt),
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) TealPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(sub, fontSize = 11.5.sp, color = SlateMuted)
                            }
                        } else {
                            Text(
                                optionLabel(opt),
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) TealPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

/**
 * তালিকা থেকে নির্বাচন অথবা সরাসরি কাস্টম লেখা — উভয়ই সমর্থনকারী আধুনিক Editable Dropdown।
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerEditableDropdown(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "বাছাই করুন বা লিখুন"
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it) },
            singleLine = true,
            label = if (label.isNotBlank()) ({ Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp) }) else null,
            placeholder = { Text(placeholder, fontSize = 13.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SlateSurfaceVariant,
                unfocusedContainerColor = SlateSurfaceVariant,
                focusedBorderColor = TealPrimary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                .fillMaxWidth()
        )
        val filtered = remember(options, value) {
            val q = value.trim().lowercase()
            if (q.isBlank()) options else options.filter { it.lowercase().contains(q) }.ifEmpty { options }
        }
        if (filtered.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                filtered.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(opt, fontSize = 14.sp) },
                        onClick = {
                            onValueChange(opt)
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }
    }
}
