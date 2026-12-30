package com.finsche.app.ui.screens.transactions

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finsche.app.R
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheExpense
import com.finsche.app.core.theme.FinschePurplePrimary
import com.finsche.app.core.theme.FinschePurpleVibrant
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheWhite
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.core.theme.LocalLiquidGlassTokens
import com.finsche.app.domain.model.Category
import com.finsche.app.ui.components.CategoryIconRegistry
import com.finsche.app.ui.components.ConfirmDialog
import com.finsche.app.ui.components.categoryColorHexForName
import com.finsche.app.ui.components.categoryIconKeyForName
import com.finsche.app.ui.components.glass.GlassButton
import com.finsche.app.ui.components.glass.GlassButtonStyle
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.GlassDialog
import com.finsche.app.ui.components.glass.GlassIconButton
import com.finsche.app.ui.components.glass.GlassTextField
import com.finsche.app.ui.components.glass.LiquidGlassLevel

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

private sealed interface CategorySheetPage {
    data object Select : CategorySheetPage
    data object Manage : CategorySheetPage
    data object AddParent : CategorySheetPage
    data class EditParent(val parentId: String) : CategorySheetPage
}

private data class QueuedSubcategory(
    val name: String,
    val iconKey: String,
    val colorHex: String
)

private sealed interface SubcategoryModalState {
    data class Create(val defaultParentId: String) : SubcategoryModalState
    data class Edit(val category: Category) : SubcategoryModalState
}

/**
 * Liquid Glass Select Category bottom sheet + complete in-sheet Category Management suite:
 * - Select Category: Finsche branding, Edit button, Search across parents & subcategories,
 *   dynamic Frequently Used chips, expandable parent cards with 2-column subcategory grids,
 *   single prominent "Manage Categories" footer.
 * - Manage Categories: Parent Categories & Subcategories tabs with Add / Edit / Move / Reorder / Delete.
 * - Add Parent Category: Name, Icon Picker, Color Picker, queue multiple subcategories before saving.
 * - Edit Parent Category: Edit parent name/icon/color, reorder/edit/delete its subcategories, Add Subcategory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DarkCategoryPickerSheet(
    isExpenseMode: Boolean,
    dbCategories: List<Category>,
    frequentCategoryNames: List<String>,
    currentSelection: CategorySelection,
    onSelect: (CategorySelection) -> Unit,
    onCreateCategory: (name: String, parentId: String?, iconName: String?, colorHex: String?) -> Unit,
    onCreateParentWithSubs: (name: String, iconName: String, colorHex: String, subs: List<Triple<String, String, String>>) -> Unit,
    onUpdateCategory: (categoryId: String, newName: String, iconName: String, colorHex: String, parentId: String?) -> Unit,
    onReorderCategories: (orderedIds: List<String>) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    onDismiss: () -> Unit,
    subtitleText: String = "Choose a category for this expense."
) {
    val tokens = LocalLiquidGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var page by remember { mutableStateOf<CategorySheetPage>(CategorySheetPage.Select) }
    var deleteTarget by remember { mutableStateOf<Pair<Category, Boolean>?>(null) } // (cat, isParent)
    var subModal by remember { mutableStateOf<SubcategoryModalState?>(null) }

    val parents = remember(dbCategories) {
        dbCategories.filter { it.parentId == null }.sortedWith(compareBy({ it.sortOrder }, { it.name }))
    }
    val childrenByParent = remember(dbCategories) {
        buildMap<String, MutableList<Category>> {
            dbCategories.forEach { cat ->
                val pid = cat.parentId ?: return@forEach
                getOrPut(pid) { mutableListOf() }.add(cat)
            }
        }.mapValues { (_, list) -> list.sortedWith(compareBy({ it.sortOrder }, { it.name })) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.strongFillTop,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDark) 0.56f else 0.34f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(FinscheAdaptiveColors.mutedText.copy(alpha = 0.38f))
            )
        }
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "category_sheet_page",
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
        ) { currentPage ->
            when (currentPage) {
                CategorySheetPage.Select -> SelectCategoryContent(
                    subtitleText = subtitleText,
                    parents = parents,
                    childrenByParent = childrenByParent,
                    frequentCategoryNames = frequentCategoryNames,
                    currentSelection = currentSelection,
                    onSelect = {
                        onSelect(it)
                        onDismiss()
                    },
                    onOpenManage = { page = CategorySheetPage.Manage },
                    onDismiss = onDismiss
                )

                CategorySheetPage.Manage -> ManageCategoriesContent(
                    parents = parents,
                    childrenByParent = childrenByParent,
                    onBack = { page = CategorySheetPage.Select },
                    onAddParent = { page = CategorySheetPage.AddParent },
                    onEditParent = { p -> page = CategorySheetPage.EditParent(p.id) },
                    onDeleteParent = { p -> deleteTarget = p to true },
                    onAddSubcategory = { parentId -> subModal = SubcategoryModalState.Create(parentId) },
                    onEditSubcategory = { sub -> subModal = SubcategoryModalState.Edit(sub) },
                    onDeleteSubcategory = { sub -> deleteTarget = sub to false },
                    onReorderParents = onReorderCategories,
                    onReorderSubs = onReorderCategories
                )

                CategorySheetPage.AddParent -> AddParentCategoryContent(
                    onBack = { page = CategorySheetPage.Manage },
                    onSave = { name, iconKey, colorHex, subs ->
                        onCreateParentWithSubs(
                            name,
                            iconKey,
                            colorHex,
                            subs.map { Triple(it.name, it.iconKey, it.colorHex) }
                        )
                        page = CategorySheetPage.Manage
                    }
                )

                is CategorySheetPage.EditParent -> {
                    val target = parents.firstOrNull { it.id == currentPage.parentId }
                    if (target == null) {
                        page = CategorySheetPage.Manage
                    } else {
                        EditParentCategoryContent(
                            parent = target,
                            subcategories = childrenByParent[target.id].orEmpty(),
                            onBack = { page = CategorySheetPage.Manage },
                            onSaveParent = { newName, iconKey, colorHex ->
                                onUpdateCategory(target.id, newName, iconKey, colorHex, null)
                                page = CategorySheetPage.Manage
                            },
                            onAddSubcategory = { subModal = SubcategoryModalState.Create(target.id) },
                            onEditSubcategory = { sub -> subModal = SubcategoryModalState.Edit(sub) },
                            onDeleteSubcategory = { sub -> deleteTarget = sub to false },
                            onReorderSubs = onReorderCategories
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Subcategory Modal
    subModal?.let { state ->
        val existing = (state as? SubcategoryModalState.Edit)?.category
        val initialParentId = when (state) {
            is SubcategoryModalState.Create -> state.defaultParentId
            is SubcategoryModalState.Edit -> state.category.parentId ?: parents.firstOrNull()?.id.orEmpty()
        }
        SubcategoryEditorDialog(
            title = if (existing == null) "Add Subcategory" else "Edit Subcategory",
            parents = parents,
            initialName = existing?.name.orEmpty(),
            initialIconKey = existing?.iconName.orEmpty(),
            initialColorHex = existing?.colorHex.orEmpty(),
            initialParentId = initialParentId,
            allowMoveParent = existing != null,
            onDismiss = { subModal = null },
            onSave = { name, iconKey, colorHex, parentId ->
                if (existing == null) {
                    onCreateCategory(name, parentId, iconKey, colorHex)
                } else {
                    onUpdateCategory(existing.id, name, iconKey, colorHex, parentId)
                }
                subModal = null
            }
        )
    }

    // Delete Confirmation Dialog (never deletes historical transactions!)
    deleteTarget?.let { (cat, isParent) ->
        ConfirmDialog(
            title = "Delete ${cat.name}?",
            message = if (isParent) {
                "This removes the parent category and its subcategories from the picker. All historical transactions keep their saved category names."
            } else {
                "This removes \"${cat.name}\" from the picker. Historical transactions are preserved."
            },
            confirmText = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteCategory(cat.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun SelectCategoryContent(
    subtitleText: String,
    parents: List<Category>,
    childrenByParent: Map<String, List<Category>>,
    frequentCategoryNames: List<String>,
    currentSelection: CategorySelection,
    onSelect: (CategorySelection) -> Unit,
    onOpenManage: () -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    // Default expand the currently selected parent or Food so the grid is immediately discoverable
    val initialExpandedId = remember(parents, currentSelection) {
        parents.firstOrNull { it.name.equals(currentSelection.categoryName, ignoreCase = true) }?.id
            ?: parents.firstOrNull { it.name.equals("Food", ignoreCase = true) }?.id
    }
    var expandedIds by remember(initialExpandedId) {
        mutableStateOf(setOfNotNull(initialExpandedId))
    }

    val query = search.trim()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
    ) {
        // Header: Finsche icon + Select Category + Subtitle + Edit pill + Close
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(FinscheAdaptiveColors.indigoSoft),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.finsche_logo_icon),
                    contentDescription = "Finsche",
                    modifier = Modifier.size(22.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Select Category",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = FinscheAdaptiveColors.heading
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = FinscheAdaptiveColors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FinscheAdaptiveColors.indigoSoft,
                border = BorderStroke(0.8.dp, FinscheAdaptiveColors.indigoAccent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenManage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(14.dp))
                    Text("Edit", color = FinscheAdaptiveColors.indigoAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close",
                onClick = onDismiss,
                size = 36.dp
            )
        }

        Spacer(Modifier.height(10.dp))

        // Search input
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            GlassTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search categories...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (search.isNotEmpty()) {
                    {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                } else null
            )
        }

        Spacer(Modifier.height(10.dp))

        // Dynamic Frequently Used chips strip
        if (query.isEmpty() && frequentCategoryNames.isNotEmpty()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Frequently Used",
                    style = MaterialTheme.typography.labelMedium,
                    color = FinscheAdaptiveColors.subText,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    frequentCategoryNames.take(8).forEach { freqName ->
                        val matchedParent = parents.firstOrNull { it.name.equals(freqName, ignoreCase = true) }
                        val matchedChild = parents.firstNotNullOfOrNull { p ->
                            childrenByParent[p.id].orEmpty().firstOrNull { it.name.equals(freqName, ignoreCase = true) }?.let { p to it }
                        }
                        val accent = when {
                            matchedChild != null -> CategoryIconRegistry.colorFor(matchedChild.second.colorHex, matchedChild.second.name)
                            matchedParent != null -> CategoryIconRegistry.colorFor(matchedParent.colorHex, matchedParent.name)
                            else -> CategoryIconRegistry.colorFor(null, freqName)
                        }
                        val icon = when {
                            matchedChild != null -> CategoryIconRegistry.iconFor(matchedChild.second.iconName, matchedChild.second.name)
                            matchedParent != null -> CategoryIconRegistry.iconFor(matchedParent.iconName, matchedParent.name)
                            else -> CategoryIconRegistry.iconFor(null, freqName)
                        }
                        val isSel = currentSelection.categoryName.equals(freqName, ignoreCase = true) ||
                            currentSelection.subcategoryName?.equals(freqName, ignoreCase = true) == true
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSel) FinschePurplePrimary.copy(alpha = 0.22f) else accent.copy(alpha = 0.12f),
                            border = BorderStroke(
                                width = if (isSel) 1.2.dp else 0.7.dp,
                                color = if (isSel) FinschePurpleVibrant else accent.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    when {
                                        matchedChild != null -> onSelect(
                                            CategorySelection(matchedChild.second.id, matchedChild.first.name, matchedChild.second.name)
                                        )
                                        matchedParent != null -> onSelect(
                                            CategorySelection(matchedParent.id, matchedParent.name, null)
                                        )
                                        else -> onSelect(CategorySelection(null, freqName, null))
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = freqName,
                                    color = FinscheAdaptiveColors.heading,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        // Scrollable Category List (search results OR expandable parent cards)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (query.isNotEmpty()) {
                val results = buildList {
                    parents.forEach { p ->
                        if (p.name.contains(query, ignoreCase = true)) {
                            add(Triple(p, null as Category?, CategorySelection(p.id, p.name, null)))
                        }
                        childrenByParent[p.id].orEmpty().forEach { sub ->
                            if (sub.name.contains(query, ignoreCase = true) || p.name.contains(query, ignoreCase = true)) {
                                add(Triple(p, sub, CategorySelection(sub.id, p.name, sub.name)))
                            }
                        }
                    }
                }.distinctBy { "${it.third.categoryName}|${it.third.subcategoryName}" }

                if (results.isEmpty()) {
                    item {
                        GlassCard(level = LiquidGlassLevel.Subtle, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No categories match \"$query\". Tap Manage Categories below to add one.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FinscheAdaptiveColors.subText
                            )
                        }
                    }
                } else {
                    items(results, key = { "${it.first.id}_${it.second?.id ?: "root"}" }) { (parent, sub, sel) ->
                        val cat = sub ?: parent
                        val color = CategoryIconRegistry.colorFor(cat.colorHex, cat.name)
                        val icon = CategoryIconRegistry.iconFor(cat.iconName, cat.name)
                        val isSelected = currentSelection.categoryName.equals(sel.categoryName, true) &&
                            (currentSelection.subcategoryName ?: "").equals(sel.subcategoryName ?: "", true)
                        GlassCard(
                            onClick = { onSelect(sel) },
                            level = LiquidGlassLevel.Subtle,
                            cornerRadius = 16.dp,
                            borderOverride = if (isSelected) BorderStroke(1.4.dp, FinschePurpleVibrant) else null,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading)
                                    if (sub != null) {
                                        Text("in ${parent.name}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                                    } else {
                                        Text("Parent category", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.mutedText)
                                    }
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = FinschePurpleVibrant, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                items(parents, key = { it.id }) { parent ->
                    val subs = childrenByParent[parent.id].orEmpty()
                    val isExpanded = parent.id in expandedIds
                    val pColor = CategoryIconRegistry.colorFor(parent.colorHex, parent.name)
                    val pIcon = CategoryIconRegistry.iconFor(parent.iconName, parent.name)
                    val parentSelected = currentSelection.categoryName.equals(parent.name, ignoreCase = true) &&
                        currentSelection.subcategoryName.isNullOrBlank()
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = tween(220),
                        label = "chevron"
                    )

                    GlassCard(
                        level = LiquidGlassLevel.Subtle,
                        cornerRadius = 18.dp,
                        borderOverride = if (parentSelected || (isExpanded && subs.isNotEmpty())) {
                            BorderStroke(1.dp, FinschePurpleVibrant.copy(alpha = if (parentSelected) 0.9f else 0.45f))
                        } else null,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Parent header row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (subs.isEmpty()) {
                                            onSelect(CategorySelection(parent.id, parent.name, null))
                                        } else {
                                            expandedIds = if (isExpanded) expandedIds - parent.id else expandedIds + parent.id
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(pColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(pIcon, contentDescription = null, tint = pColor, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = parent.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FinscheAdaptiveColors.heading
                                    )
                                    if (subs.isNotEmpty()) {
                                        Text(
                                            text = subs.take(3).joinToString(", ") { it.name } + if (subs.size > 3) "..." else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = FinscheAdaptiveColors.subText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (subs.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = FinscheAdaptiveColors.lavenderChip
                                    ) {
                                        Text(
                                            text = "${subs.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = FinscheAdaptiveColors.subText,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                                        tint = FinscheAdaptiveColors.subText,
                                        modifier = Modifier.size(22.dp).rotate(chevronRotation)
                                    )
                                } else if (parentSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = FinschePurpleVibrant, modifier = Modifier.size(20.dp))
                                }
                            }

                            // Expandable 2-column Subcategory Grid
                            AnimatedVisibility(
                                visible = isExpanded && subs.isNotEmpty(),
                                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                    HorizontalDivider(color = FinscheAdaptiveColors.cardBorder)
                                    Spacer(Modifier.height(10.dp))
                                    val rows = subs.chunked(2)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        rows.forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEach { sub ->
                                                    val sColor = CategoryIconRegistry.colorFor(sub.colorHex, sub.name)
                                                    val sIcon = CategoryIconRegistry.iconFor(sub.iconName, sub.name)
                                                    val isSel = currentSelection.categoryName.equals(parent.name, ignoreCase = true) &&
                                                        currentSelection.subcategoryName?.equals(sub.name, ignoreCase = true) == true
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isSel) FinschePurplePrimary.copy(alpha = 0.16f)
                                                        else FinscheAdaptiveColors.lavenderChip.copy(alpha = 0.65f),
                                                        border = BorderStroke(
                                                            width = if (isSel) 1.4.dp else 0.7.dp,
                                                            color = if (isSel) FinschePurpleVibrant else FinscheAdaptiveColors.cardBorder
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .clickable {
                                                                onSelect(CategorySelection(sub.id, parent.name, sub.name))
                                                            }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(30.dp)
                                                                    .clip(RoundedCornerShape(9.dp))
                                                                    .background(sColor.copy(alpha = 0.18f)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(sIcon, contentDescription = null, tint = sColor, modifier = Modifier.size(16.dp))
                                                            }
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(
                                                                text = sub.name,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                                color = FinscheAdaptiveColors.heading,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (isSel) {
                                                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = FinschePurpleVibrant, modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(10.dp)) }
        }

        // Single prominent Liquid Glass Footer: Manage Categories (safe-area aware)
        Surface(
            color = LocalLiquidGlassTokens.current.navFillTop,
            border = BorderStroke(0.6.dp, FinscheAdaptiveColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                GlassButton(
                    text = "Manage Categories",
                    icon = Icons.Rounded.Tune,
                    style = GlassButtonStyle.Primary,
                    height = 50.dp,
                    onClick = onOpenManage
                )
            }
        }
    }
}

@Composable
private fun ManageCategoriesContent(
    parents: List<Category>,
    childrenByParent: Map<String, List<Category>>,
    onBack: () -> Unit,
    onAddParent: () -> Unit,
    onEditParent: (Category) -> Unit,
    onDeleteParent: (Category) -> Unit,
    onAddSubcategory: (parentId: String) -> Unit,
    onEditSubcategory: (Category) -> Unit,
    onDeleteSubcategory: (Category) -> Unit,
    onReorderParents: (List<String>) -> Unit,
    onReorderSubs: (List<String>) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Parent Categories, 1=Subcategories
    var filterParentId by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Manage Categories", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
                Text("Add, edit, reorder, or remove categories.", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
            }
        }

        // Two segmented tabs: Parent Categories | Subcategories
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = FinscheAdaptiveColors.lavenderChip,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("Parent Categories", "Subcategories").forEachIndexed { idx, label ->
                    val sel = tabIndex == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (sel) FinschePurplePrimary else Color.Transparent)
                            .clickable { tabIndex = idx }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) FinscheWhite else FinscheAdaptiveColors.subText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(parents, key = { _, p -> p.id }) { idx, parent ->
                    val color = CategoryIconRegistry.colorFor(parent.colorHex, parent.name)
                    val icon = CategoryIconRegistry.iconFor(parent.iconName, parent.name)
                    val count = childrenByParent[parent.id].orEmpty().size
                    GlassCard(level = LiquidGlassLevel.Subtle, cornerRadius = 16.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(parent.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading)
                                Text("$count subcategor${if (count == 1) "y" else "ies"}", style = MaterialTheme.typography.labelSmall, color = FinscheAdaptiveColors.subText)
                            }
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val ids = parents.map { it.id }.toMutableList()
                                    val tmp = ids[idx - 1]
                                    ids[idx - 1] = ids[idx]
                                    ids[idx] = tmp
                                    onReorderParents(ids)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, "Move up", tint = if (idx > 0) FinscheAdaptiveColors.subText else FinscheAdaptiveColors.mutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                enabled = idx < parents.lastIndex,
                                onClick = {
                                    val ids = parents.map { it.id }.toMutableList()
                                    val tmp = ids[idx + 1]
                                    ids[idx + 1] = ids[idx]
                                    ids[idx] = tmp
                                    onReorderParents(ids)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, "Move down", tint = if (idx < parents.lastIndex) FinscheAdaptiveColors.subText else FinscheAdaptiveColors.mutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onEditParent(parent) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Edit, "Edit ${parent.name}", tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { onDeleteParent(parent) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete ${parent.name}", tint = FinscheExpense, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                GlassButton(text = "Add Parent Category", icon = Icons.Rounded.Add, style = GlassButtonStyle.Teal, height = 50.dp, onClick = onAddParent)
            }
        } else {
            val activeParentId = filterParentId ?: parents.firstOrNull()?.id
            val activeSubs = activeParentId?.let { childrenByParent[it].orEmpty() }.orEmpty()

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                parents.forEach { p ->
                    FilterChip(
                        selected = p.id == activeParentId,
                        onClick = { filterParentId = p.id },
                        label = { Text(p.name, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinschePurplePrimary.copy(alpha = 0.22f),
                            selectedLabelColor = FinscheAdaptiveColors.heading
                        )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeSubs.isEmpty()) {
                    item {
                        GlassCard(level = LiquidGlassLevel.Subtle, modifier = Modifier.fillMaxWidth()) {
                            Text("No subcategories yet. Tap Add Subcategory below.", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.subText)
                        }
                    }
                } else {
                    itemsIndexed(activeSubs, key = { _, s -> s.id }) { idx, sub ->
                        val color = CategoryIconRegistry.colorFor(sub.colorHex, sub.name)
                        val icon = CategoryIconRegistry.iconFor(sub.iconName, sub.name)
                        GlassCard(level = LiquidGlassLevel.Subtle, cornerRadius = 15.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(sub.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = FinscheAdaptiveColors.heading, modifier = Modifier.weight(1f))
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val ids = activeSubs.map { it.id }.toMutableList()
                                        val tmp = ids[idx - 1]
                                        ids[idx - 1] = ids[idx]
                                        ids[idx] = tmp
                                        onReorderSubs(ids)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move up", tint = if (idx > 0) FinscheAdaptiveColors.subText else FinscheAdaptiveColors.mutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    enabled = idx < activeSubs.lastIndex,
                                    onClick = {
                                        val ids = activeSubs.map { it.id }.toMutableList()
                                        val tmp = ids[idx + 1]
                                        ids[idx + 1] = ids[idx]
                                        ids[idx] = tmp
                                        onReorderSubs(ids)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move down", tint = if (idx < activeSubs.lastIndex) FinscheAdaptiveColors.subText else FinscheAdaptiveColors.mutedText.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onEditSubcategory(sub) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.Edit, "Edit ${sub.name}", tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteSubcategory(sub) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete ${sub.name}", tint = FinscheExpense, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                GlassButton(
                    text = "Add Subcategory",
                    icon = Icons.Rounded.Add,
                    style = GlassButtonStyle.Primary,
                    height = 50.dp,
                    enabled = activeParentId != null,
                    onClick = { activeParentId?.let(onAddSubcategory) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddParentCategoryContent(
    onBack: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: String, subs: List<QueuedSubcategory>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("category") }
    var selectedColorHex by remember { mutableStateOf(CategoryIconRegistry.colorHexPalette[8]) }
    var subNameInput by remember { mutableStateOf("") }
    val queuedSubs = remember { mutableStateListOf<QueuedSubcategory>() }

    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Text("Add Parent Category", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) {
                        selectedIconKey = categoryIconKeyForName(it)
                    }
                },
                label = { Text("Parent Category Name *") },
                placeholder = { Text("e.g. Personal, Subscriptions") }
            )

            Text("Icon", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
            CategoryIconGrid(selectedKey = selectedIconKey, accentHex = selectedColorHex) { selectedIconKey = it }

            Text("Color", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
            CategoryColorRow(selectedHex = selectedColorHex) { selectedColorHex = it }

            Text("Subcategories (Optional)", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    GlassTextField(
                        value = subNameInput,
                        onValueChange = { subNameInput = it },
                        placeholder = { Text("e.g. Haircut, Grooming") }
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Add subcategory",
                    size = 44.dp,
                    onClick = {
                        val clean = subNameInput.trim()
                        if (clean.isNotEmpty() && queuedSubs.none { it.name.equals(clean, true) }) {
                            queuedSubs.add(QueuedSubcategory(clean, categoryIconKeyForName(clean), selectedColorHex))
                            subNameInput = ""
                        }
                    }
                )
            }
            if (queuedSubs.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    queuedSubs.forEach { qs ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FinscheAdaptiveColors.indigoSoft
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(CategoryIconRegistry.iconFor(qs.iconKey, qs.name), null, tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(qs.name, style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading)
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    Icons.Rounded.Close,
                                    "Remove",
                                    tint = FinscheAdaptiveColors.mutedText,
                                    modifier = Modifier.size(14.dp).clickable { queuedSubs.remove(qs) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            GlassButton(
                text = "Save Parent Category",
                icon = Icons.Rounded.Check,
                style = GlassButtonStyle.Teal,
                enabled = name.isNotBlank(),
                onClick = {
                    val pending = subNameInput.trim()
                    val allSubs = queuedSubs.toMutableList()
                    if (pending.isNotEmpty() && allSubs.none { it.name.equals(pending, true) }) {
                        allSubs.add(QueuedSubcategory(pending, categoryIconKeyForName(pending), selectedColorHex))
                    }
                    onSave(name.trim(), selectedIconKey, selectedColorHex, allSubs)
                }
            )
        }
    }
}

@Composable
private fun EditParentCategoryContent(
    parent: Category,
    subcategories: List<Category>,
    onBack: () -> Unit,
    onSaveParent: (newName: String, iconKey: String, colorHex: String) -> Unit,
    onAddSubcategory: () -> Unit,
    onEditSubcategory: (Category) -> Unit,
    onDeleteSubcategory: (Category) -> Unit,
    onReorderSubs: (List<String>) -> Unit
) {
    var name by remember(parent.id) { mutableStateOf(parent.name) }
    var iconKey by remember(parent.id) { mutableStateOf(parent.iconName) }
    var colorHex by remember(parent.id) { mutableStateOf(parent.colorHex) }

    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Text("Edit Parent Category", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FinscheAdaptiveColors.heading)
        }

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassTextField(value = name, onValueChange = { name = it }, label = { Text("Parent Category Name") })

            Text("Icon", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
            CategoryIconGrid(selectedKey = iconKey, accentHex = colorHex) { iconKey = it }

            Text("Color", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
            CategoryColorRow(selectedHex = colorHex) { colorHex = it }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Subcategories (${subcategories.size})", style = MaterialTheme.typography.labelLarge, color = FinscheAdaptiveColors.heading)
                TextButton(onClick = onAddSubcategory) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Subcategory", fontWeight = FontWeight.SemiBold)
                }
            }

            subcategories.forEachIndexed { idx, sub ->
                val sColor = CategoryIconRegistry.colorFor(sub.colorHex, sub.name)
                GlassCard(level = LiquidGlassLevel.Subtle, cornerRadius = 14.dp, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(sColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(CategoryIconRegistry.iconFor(sub.iconName, sub.name), null, tint = sColor, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(sub.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = FinscheAdaptiveColors.heading, modifier = Modifier.weight(1f))
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                val ids = subcategories.map { it.id }.toMutableList()
                                val tmp = ids[idx - 1]; ids[idx - 1] = ids[idx]; ids[idx] = tmp
                                onReorderSubs(ids)
                            },
                            modifier = Modifier.size(28.dp)
                        ) { Icon(Icons.Rounded.ArrowUpward, "Move up", modifier = Modifier.size(15.dp)) }
                        IconButton(
                            enabled = idx < subcategories.lastIndex,
                            onClick = {
                                val ids = subcategories.map { it.id }.toMutableList()
                                val tmp = ids[idx + 1]; ids[idx + 1] = ids[idx]; ids[idx] = tmp
                                onReorderSubs(ids)
                            },
                            modifier = Modifier.size(28.dp)
                        ) { Icon(Icons.Rounded.ArrowDownward, "Move down", modifier = Modifier.size(15.dp)) }
                        IconButton(onClick = { onEditSubcategory(sub) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Edit, "Edit", tint = FinscheAdaptiveColors.indigoAccent, modifier = Modifier.size(15.dp))
                        }
                        IconButton(onClick = { onDeleteSubcategory(sub) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = FinscheExpense, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            GlassButton(
                text = "Save Changes",
                icon = Icons.Rounded.Check,
                style = GlassButtonStyle.Primary,
                enabled = name.isNotBlank(),
                onClick = { onSaveParent(name.trim(), iconKey, colorHex) }
            )
        }
    }
}

@Composable
private fun SubcategoryEditorDialog(
    title: String,
    parents: List<Category>,
    initialName: String,
    initialIconKey: String,
    initialColorHex: String,
    initialParentId: String,
    allowMoveParent: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: String, parentId: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey.ifBlank { "category" }) }
    var colorHex by remember { mutableStateOf(initialColorHex.ifBlank { CategoryIconRegistry.colorHexPalette[8] }) }
    var selectedParentId by remember { mutableStateOf(initialParentId) }
    var parentMenuExpanded by remember { mutableStateOf(false) }
    val selectedParentName = parents.firstOrNull { it.id == selectedParentId }?.name ?: "Select parent"

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                GlassTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (initialName.isBlank() && it.isNotBlank()) {
                            iconKey = categoryIconKeyForName(it)
                            colorHex = categoryColorHexForName(it)
                        }
                    },
                    label = { Text("Subcategory Name") }
                )

                if (allowMoveParent && parents.size > 1) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = FinscheAdaptiveColors.lavenderChip,
                            border = BorderStroke(0.7.dp, FinscheAdaptiveColors.cardBorder),
                            modifier = Modifier.fillMaxWidth().clickable { parentMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Parent: $selectedParentName", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.heading)
                                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = FinscheAdaptiveColors.subText, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(expanded = parentMenuExpanded, onDismissRequest = { parentMenuExpanded = false }) {
                            parents.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        selectedParentId = p.id
                                        parentMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Text("Icon", style = MaterialTheme.typography.labelMedium, color = FinscheAdaptiveColors.subText)
                CategoryIconGrid(selectedKey = iconKey, accentHex = colorHex, maxHeightDp = 124) { iconKey = it }

                Text("Color (Optional)", style = MaterialTheme.typography.labelMedium, color = FinscheAdaptiveColors.subText)
                CategoryColorRow(selectedHex = colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && selectedParentId.isNotBlank(),
                onClick = { onSave(name.trim(), iconKey, colorHex, selectedParentId) }
            ) {
                Text("Save", color = FinscheAdaptiveColors.tealText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = FinscheAdaptiveColors.subText) }
        }
    )
}

@Composable
private fun CategoryIconGrid(
    selectedKey: String,
    accentHex: String,
    maxHeightDp: Int = 136,
    onSelect: (String) -> Unit
) {
    val accent = CategoryIconRegistry.colorFor(accentHex, "")
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 42.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(maxHeightDp.dp)
    ) {
        items(CategoryIconRegistry.options, key = { it.key }) { opt ->
            val sel = opt.key.equals(selectedKey, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (sel) accent.copy(alpha = 0.25f) else FinscheAdaptiveColors.lavenderChip)
                    .border(
                        width = if (sel) 1.5.dp else 0.6.dp,
                        color = if (sel) accent else FinscheAdaptiveColors.cardBorder,
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable { onSelect(opt.key) },
                contentAlignment = Alignment.Center
            ) {
                Icon(opt.icon, contentDescription = opt.label, tint = if (sel) accent else FinscheAdaptiveColors.subText, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun CategoryColorRow(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CategoryIconRegistry.colorHexPalette.forEach { hex ->
            val c = CategoryIconRegistry.colorFor(hex, "")
            val sel = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(if (sel) 2.5.dp else 0.dp, if (sel) FinscheWhite else Color.Transparent, CircleShape)
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (sel) {
                    Icon(Icons.Rounded.Check, contentDescription = "Selected color", tint = FinscheWhite, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
