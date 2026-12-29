package com.finsche.app.ui.screens.transactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.domain.model.Category
import com.finsche.app.ui.components.categoryColorForName
import com.finsche.app.ui.components.categoryIconForName

data class CategorySelection(
    val categoryId: String?,
    val categoryName: String,
    val subcategoryName: String? = null
) {
    val displayLabel: String
        get() = if (!subcategoryName.isNullOrBlank() && !subcategoryName.equals(categoryName, ignoreCase = true)) {
            "$categoryName — $subcategoryName"
        } else {
            categoryName
        }
}

private val PickerBg: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF0D1424) else Color(0xFFF3F2FC)
private val PickerCard: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF172136) else Color(0xFFFFFFFF)
private val PickerSecondary: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF1D2940) else Color(0xFFECEAF9)
private val PickerPurple = Color(0xFF813CF0)
private val PickerPurpleStart = Color(0xFF7135E8)
private val PickerPurpleEnd = Color(0xFF4F2BC4)
private val PickerGreen: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF2ED49A) else Color(0xFF059669)
private val PickerError: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFF87171) else Color(0xFFDC2626)
private val PickerText: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFF5F6FF) else Color(0xFF141432)
private val PickerSubText: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFFA2ADC2) else Color(0xFF5A647E)
private val PickerBorder: Color
    @Composable get() = if (LocalFinscheDarkTheme.current) Color(0xFF27334C) else Color(0xFFD5D2EC)

private sealed interface CategoryDialogState {
    data object CreateParent : CategoryDialogState
    data class CreateSub(val parent: Category) : CategoryDialogState
    data class Rename(val category: Category) : CategoryDialogState
    data class DeleteConfirm(val category: Category, val isParent: Boolean) : CategoryDialogState
    data class ParentActions(val parent: Category) : CategoryDialogState
}

/**
 * Full DB-driven Dark Category Picker supporting:
 * - Selecting any parent or subcategory
 * - Live search & Frequently Used strip
 * - Manage mode (or long-press) to Add Parent, Add Subcategory, Rename, and Delete
 * - Live smart icon + color preview matching the category name as you type
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DarkCategoryPickerSheet(
    isExpenseMode: Boolean,
    dbCategories: List<Category>,
    frequentCategoryNames: List<String>,
    currentSelection: CategorySelection,
    onSelect: (CategorySelection) -> Unit,
    onCreateCategory: (name: String, parentId: String?) -> Unit,
    onRenameCategory: (categoryId: String, newName: String) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var manageMode by remember { mutableStateOf(false) }
    var dialogState by remember { mutableStateOf<CategoryDialogState?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val parents = remember(dbCategories) {
        dbCategories.filter { it.parentId == null }
    }
    val childrenByParent = remember(dbCategories) {
        dbCategories.filter { it.parentId != null }.groupBy { it.parentId!! }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PickerBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Category",
                    color = PickerText,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (manageMode) PickerPurple.copy(alpha = 0.28f) else PickerCard,
                    border = BorderStroke(1.dp, if (manageMode) PickerPurple else PickerBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { manageMode = !manageMode }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit categories",
                            tint = if (manageMode) PickerText else PickerSubText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (manageMode) "Done" else "Edit",
                            color = if (manageMode) PickerText else PickerSubText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PickerGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, PickerGreen.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { dialogState = CategoryDialogState.CreateParent }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New parent category", tint = PickerGreen, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Parent", color = PickerGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = PickerSubText)
                }
            }

            if (manageMode) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap + to add subcategory, pencil to rename, or trash to delete.",
                    color = PickerSubText,
                    fontSize = 11.5.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // Search input
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search categories...", color = PickerSubText) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PickerSubText) },
                trailingIcon = if (search.isNotBlank()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = PickerSubText, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PickerCard,
                    unfocusedContainerColor = PickerCard,
                    focusedBorderColor = PickerPurple,
                    unfocusedBorderColor = PickerBorder,
                    focusedTextColor = PickerText,
                    unfocusedTextColor = PickerText,
                    focusedPlaceholderColor = PickerSubText,
                    unfocusedPlaceholderColor = PickerSubText,
                    cursorColor = PickerPurple
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Frequently used categories
                val filteredFreq = frequentCategoryNames.filter {
                    search.isBlank() || it.contains(search, ignoreCase = true)
                }
                if (filteredFreq.isNotEmpty() && !manageMode) {
                    item(key = "FREQ") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "FREQUENTLY USED",
                                color = PickerSubText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filteredFreq.forEach { name ->
                                    val selected = currentSelection.categoryName.equals(name, ignoreCase = true) && currentSelection.subcategoryName.isNullOrBlank()
                                    val dbMatch = parents.firstOrNull { it.name.equals(name, ignoreCase = true) }
                                    val color = categoryColorForName(name)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) PickerPurple.copy(alpha = 0.25f) else PickerCard,
                                        border = BorderStroke(1.dp, if (selected) PickerPurple else PickerBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                onSelect(CategorySelection(dbMatch?.id, name, null))
                                                onDismiss()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = categoryIconForName(name),
                                                contentDescription = name,
                                                tint = color,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(name, color = PickerText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Parent Categories + Editable Subcategory Grids
                items(parents, key = { it.id }) { parent ->
                    val children = childrenByParent[parent.id].orEmpty()
                    val parentMatches = search.isBlank() || parent.name.contains(search, ignoreCase = true)
                    val visibleChildren = if (parentMatches) children else children.filter {
                        it.name.contains(search, ignoreCase = true)
                    }

                    if (parentMatches || visibleChildren.isNotEmpty()) {
                        val parentTint = categoryColorForName(parent.name)
                        val isParentSelected = currentSelection.categoryId == parent.id &&
                            currentSelection.subcategoryName.isNullOrBlank()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Parent Header Row (selectable, long-pressable, inline edit controls)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (!manageMode) {
                                                onSelect(CategorySelection(parent.id, parent.name, null))
                                                onDismiss()
                                            }
                                        },
                                        onLongClick = { dialogState = CategoryDialogState.ParentActions(parent) }
                                    )
                                    .background(if (isParentSelected) PickerPurple.copy(alpha = 0.22f) else Color.Transparent)
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(parentTint.copy(alpha = 0.20f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIconForName(parent.name),
                                        contentDescription = parent.name,
                                        tint = parentTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = parent.name.uppercase(),
                                    color = if (isParentSelected) PickerText else PickerSubText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Inline Manage Controls on Parent Header
                                IconButton(
                                    onClick = { dialogState = CategoryDialogState.CreateSub(parent) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add subcategory", tint = PickerGreen, modifier = Modifier.size(16.dp))
                                }
                                if (manageMode) {
                                    IconButton(
                                        onClick = { dialogState = CategoryDialogState.Rename(parent) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename ${parent.name}", tint = PickerSubText, modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(
                                        onClick = { dialogState = CategoryDialogState.DeleteConfirm(parent, isParent = true) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${parent.name}", tint = PickerError, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            // 2-column grid of Subcategories (if any exist)
                            if (visibleChildren.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    visibleChildren.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { child ->
                                                val selected = currentSelection.categoryName.equals(parent.name, ignoreCase = true) &&
                                                    currentSelection.subcategoryName.equals(child.name, ignoreCase = true)
                                                val tint = categoryColorForName(child.name)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .then(
                                                            if (selected) {
                                                                Modifier
                                                                    .background(
                                                                        Brush.horizontalGradient(
                                                                            listOf(PickerPurpleStart.copy(alpha = 0.35f), PickerPurpleEnd.copy(alpha = 0.25f))
                                                                        )
                                                                    )
                                                                    .border(1.2.dp, PickerPurple, RoundedCornerShape(14.dp))
                                                            } else {
                                                                Modifier
                                                                    .background(PickerCard)
                                                                    .border(0.8.dp, PickerBorder, RoundedCornerShape(14.dp))
                                                            }
                                                        )
                                                        .combinedClickable(
                                                            onClick = {
                                                                if (manageMode) {
                                                                    dialogState = CategoryDialogState.Rename(child)
                                                                } else {
                                                                    onSelect(
                                                                        CategorySelection(
                                                                            categoryId = parent.id,
                                                                            categoryName = parent.name,
                                                                            subcategoryName = child.name
                                                                        )
                                                                    )
                                                                    onDismiss()
                                                                }
                                                            },
                                                            onLongClick = { dialogState = CategoryDialogState.Rename(child) }
                                                        )
                                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(tint.copy(alpha = 0.16f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = categoryIconForName(child.name),
                                                                contentDescription = child.name,
                                                                tint = tint,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = child.name,
                                                            color = PickerText,
                                                            fontSize = 13.sp,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (manageMode) {
                                                            Icon(
                                                                Icons.Rounded.Edit,
                                                                contentDescription = "Rename",
                                                                tint = PickerSubText,
                                                                modifier = Modifier
                                                                    .size(16.dp)
                                                                    .clickable { dialogState = CategoryDialogState.Rename(child) }
                                                            )
                                                            Spacer(Modifier.width(6.dp))
                                                            Icon(
                                                                Icons.Rounded.DeleteOutline,
                                                                contentDescription = "Delete",
                                                                tint = PickerError,
                                                                modifier = Modifier
                                                                    .size(16.dp)
                                                                    .clickable { dialogState = CategoryDialogState.DeleteConfirm(child, isParent = false) }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    // Category CRUD Dialogs with LIVE icon preview matching category name!
    when (val state = dialogState) {
        is CategoryDialogState.CreateParent -> {
            CategoryNameDialog(
                title = "New Parent Category",
                initialName = "",
                confirmLabel = "Create",
                onConfirm = { name ->
                    onCreateCategory(name, null)
                    dialogState = null
                },
                onDismiss = { dialogState = null }
            )
        }
        is CategoryDialogState.CreateSub -> {
            CategoryNameDialog(
                title = "Add under ${state.parent.name}",
                initialName = "",
                confirmLabel = "Add",
                onConfirm = { name ->
                    onCreateCategory(name, state.parent.id)
                    dialogState = null
                },
                onDismiss = { dialogState = null }
            )
        }
        is CategoryDialogState.Rename -> {
            CategoryNameDialog(
                title = "Rename Category",
                initialName = state.category.name,
                confirmLabel = "Save",
                onConfirm = { newName ->
                    onRenameCategory(state.category.id, newName)
                    if (currentSelection.categoryId == state.category.id && currentSelection.subcategoryName.isNullOrBlank()) {
                        onSelect(currentSelection.copy(categoryName = newName))
                    } else if (currentSelection.subcategoryName.equals(state.category.name, ignoreCase = true)) {
                        onSelect(currentSelection.copy(subcategoryName = newName))
                    }
                    dialogState = null
                },
                onDismiss = { dialogState = null }
            )
        }
        is CategoryDialogState.DeleteConfirm -> {
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = PickerCard,
                titleContentColor = PickerText,
                textContentColor = PickerSubText,
                title = { Text("Delete '${state.category.name}'?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        if (state.isParent) "Deleting this parent category will also remove its subcategories. Past transactions keep their history."
                        else "This subcategory will be removed from the picker. Past transactions keep their history."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteCategory(state.category.id)
                            dialogState = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PickerError, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Delete", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { dialogState = null }) { Text("Cancel", color = PickerSubText) }
                }
            )
        }
        is CategoryDialogState.ParentActions -> {
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = PickerCard,
                titleContentColor = PickerText,
                textContentColor = PickerSubText,
                title = { Text(state.parent.name, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { dialogState = CategoryDialogState.CreateSub(state.parent) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PickerGreen)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Subcategory", color = PickerText)
                        }
                        TextButton(onClick = { dialogState = CategoryDialogState.Rename(state.parent) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = PickerPurple)
                            Spacer(Modifier.width(8.dp))
                            Text("Rename Parent Category", color = PickerText)
                        }
                        TextButton(onClick = { dialogState = CategoryDialogState.DeleteConfirm(state.parent, isParent = true) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = PickerError)
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Parent Category", color = PickerError)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { dialogState = null }) { Text("Close", color = PickerSubText) }
                }
            )
        }
        null -> Unit
    }
}

@Composable
private fun CategoryNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val previewLabel = name.trim().ifBlank { "Category" }
    val previewColor = categoryColorForName(previewLabel)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PickerCard,
        titleContentColor = PickerText,
        textContentColor = PickerSubText,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Live Icon Preview matching typed name!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PickerSecondary)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(previewColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIconForName(previewLabel),
                            contentDescription = previewLabel,
                            tint = previewColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Matched Icon Preview", color = PickerSubText, fontSize = 11.sp)
                        Text(previewLabel, color = PickerText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Gym, Coffee, Pets, WiFi", color = PickerSubText) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PickerSecondary,
                        unfocusedContainerColor = PickerSecondary,
                        focusedBorderColor = PickerPurple,
                        unfocusedBorderColor = PickerBorder,
                        focusedTextColor = PickerText,
                        unfocusedTextColor = PickerText,
                        focusedPlaceholderColor = PickerSubText,
                        unfocusedPlaceholderColor = PickerSubText,
                        cursorColor = PickerPurple
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PickerGreen, contentColor = Color(0xFF062018)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PickerSubText)
            }
        }
    )
}
