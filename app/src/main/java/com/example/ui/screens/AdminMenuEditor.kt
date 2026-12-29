package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LocalOrderStore
import com.example.data.MenuCategory
import com.example.data.MenuItem
import com.example.data.MenuVariant
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.HerbGreen
import com.example.ui.theme.OnGreenContainer
import com.example.ui.theme.SaffronBright
import java.io.File
import java.util.UUID

/**
 * Type-safe AsyncImage wrapper supporting either an admin-picked internal storage photo
 * or a bundled drawable resource, while guarding preview placeholders via LocalInspectionMode.
 */
@Composable
fun MenuItemAsyncImage(
    item: MenuItem,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val preview = if (LocalInspectionMode.current) painterResource(item.imageRes) else null
    val customFile = remember(item.customImagePath) {
        item.customImagePath?.takeIf { it.isNotBlank() }?.let { path ->
            File(path).takeIf { it.exists() }
        }
    }
    if (customFile != null) {
        AsyncImage(
            model = customFile,
            contentDescription = contentDescription,
            placeholder = preview,
            error = preview,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = item.imageRes,
            contentDescription = contentDescription,
            placeholder = preview,
            error = preview,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

fun LazyListScope.adminMenuManagementSection(
    menuItems: List<MenuItem>,
    selectedCategory: MenuCategory,
    searchQuery: String,
    onCategorySelected: (MenuCategory) -> Unit,
    onSearchChanged: (String) -> Unit,
    onAddNew: () -> Unit,
    onResetClick: () -> Unit,
    onEditItem: (MenuItem) -> Unit,
    onDeleteItem: (MenuItem) -> Unit,
    onToggleAvailability: (String) -> Unit,
) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddNew,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_add_menu_item_button"),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة صنف جديد", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onResetClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag("admin_reset_menu_button"),
            ) {
                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("الافتراضي")
            }
        }
    }

    item {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChanged,
            placeholder = { Text("ابحث في أصناف المنيو للتعديل...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChanged("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "مسح")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MenuCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onCategorySelected(cat) },
                    label = { Text(cat.labelAr) },
                )
            }
        }
    }

    val filtered = menuItems.filter { item ->
        val matchCat = selectedCategory == MenuCategory.ALL || item.category == selectedCategory
        val q = searchQuery.trim()
        val matchQuery = q.isEmpty() || item.nameAr.contains(q, ignoreCase = true) ||
            item.descriptionAr.contains(q, ignoreCase = true)
        matchCat && matchQuery
    }

    item {
        Text(
            "إجمالي الأصناف المعروضة: ${filtered.size} (المتوفر: ${filtered.count { it.available }})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    items(filtered, key = { it.id }) { item ->
        AdminMenuItemCard(
            item = item,
            onEdit = { onEditItem(item) },
            onDelete = { onDeleteItem(item) },
            onToggleAvailability = { onToggleAvailability(item.id) },
        )
    }
}

@Composable
private fun AdminMenuItemCard(
    item: MenuItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleAvailability: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.available) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        ),
        border = BorderStroke(
            1.dp,
            if (item.available) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_menu_card_${item.id}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(80.dp)) {
                    MenuItemAsyncImage(
                        item = item,
                        contentDescription = item.nameAr,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    if (!item.available) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("مخفي", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            item.nameAr,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (item.available) GreenContainer else MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                if (item.available) "متوفر" else "غير متوفر",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.available) OnGreenContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        "${item.category.labelAr} • ${item.calories} سعرة • ${item.prepMinutes} د",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        item.variants.joinToString(" | ") { "${it.labelAr}: ${WhatsAppAndGeoUtils.formatSar(it.priceSar)}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = item.available,
                        onCheckedChange = { onToggleAvailability() },
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (item.available) "ظاهر للعملاء" else "مخفي مؤقتاً",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp).testTag("admin_edit_item_${item.id}"),
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تعديل")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private data class EditableVariant(
    val id: String,
    val labelAr: String,
    val priceText: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuItemEditorSheet(
    existingItem: MenuItem?,
    onDismiss: () -> Unit,
    onPersistPickedImage: (Uri, String) -> String?,
    onSave: (MenuItem) -> Unit,
) {
    val isNew = existingItem == null
    val itemId = remember(existingItem) { existingItem?.id ?: "item_${UUID.randomUUID().toString().take(8)}" }

    var nameAr by remember(existingItem) { mutableStateOf(existingItem?.nameAr.orEmpty()) }
    var descriptionAr by remember(existingItem) { mutableStateOf(existingItem?.descriptionAr.orEmpty()) }
    var category by remember(existingItem) {
        mutableStateOf(existingItem?.category ?: MenuCategory.CHICKEN)
    }
    var imageRes by remember(existingItem) {
        mutableStateOf(existingItem?.imageRes ?: LocalOrderStore.presetImages.first().second)
    }
    var customImagePath by remember(existingItem) { mutableStateOf(existingItem?.customImagePath) }
    var badgeAr by remember(existingItem) { mutableStateOf(existingItem?.badgeAr.orEmpty()) }
    var caloriesText by remember(existingItem) { mutableStateOf((existingItem?.calories ?: 450).toString()) }
    var prepMinutesText by remember(existingItem) { mutableStateOf((existingItem?.prepMinutes ?: 20).toString()) }
    var featured by remember(existingItem) { mutableStateOf(existingItem?.featured ?: false) }
    var available by remember(existingItem) { mutableStateOf(existingItem?.available ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val variants = remember(existingItem) {
        mutableStateListOf<EditableVariant>().apply {
            val source = existingItem?.variants
            if (!source.isNullOrEmpty()) {
                source.forEach { v ->
                    val formattedPrice = if (v.priceSar % 1.0 == 0.0) v.priceSar.toInt().toString() else v.priceSar.toString()
                    add(EditableVariant(v.id, v.labelAr, formattedPrice))
                }
            } else {
                add(EditableVariant("std", "نفر", "25"))
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = onPersistPickedImage(uri, itemId)
            if (savedPath != null) {
                customImagePath = savedPath
                errorMsg = null
            } else {
                errorMsg = "تعذّر حفظ الصورة المختارة، حاول مرة أخرى"
            }
        }
    }

    val previewItem = MenuItem(
        id = itemId,
        nameAr = nameAr,
        descriptionAr = descriptionAr,
        category = category,
        imageRes = imageRes,
        variants = emptyList(),
        prepMinutes = 15,
        calories = 400,
        customImagePath = customImagePath,
    )

    val editableCategories = remember {
        MenuCategory.entries.filter { it != MenuCategory.ALL }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (isNew) "إضافة صنف جديد للمنيو" else "تعديل الصنف والأسعار والصورة",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )

            // Photo preview + Android Photo Picker + preset restaurant gallery
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                MenuItemAsyncImage(
                    item = previewItem,
                    contentDescription = "معاينة صورة الصنف",
                    modifier = Modifier.fillMaxSize(),
                )
                if (!customImagePath.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SaffronBright,
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    ) {
                        Text(
                            "صورة مخصصة",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1A1014),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("pick_menu_photo_button"),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تغيير الصورة من الجهاز")
                }
                if (!customImagePath.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { customImagePath = null },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("إزالة")
                    }
                }
            }

            Text("أو اختر من صور المطعم الجاهزة:", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LocalOrderStore.presetImages, key = { it.first }) { (label, resId) ->
                    val chosen = customImagePath.isNullOrBlank() && imageRes == resId
                    val preview = if (LocalInspectionMode.current) painterResource(resId) else null
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                customImagePath = null
                                imageRes = resId
                            }
                            .padding(2.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) CrimsonPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier.size(66.dp),
                        ) {
                            AsyncImage(
                                model = resId,
                                contentDescription = label,
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = nameAr,
                onValueChange = { nameAr = it; errorMsg = null },
                label = { Text("اسم الصنف *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("editor_name_field"),
            )

            OutlinedTextField(
                value = descriptionAr,
                onValueChange = { descriptionAr = it },
                label = { Text("وصف الصنف") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("القسم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(editableCategories, key = { it.name }) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelAr) },
                    )
                }
            }

            // Dynamic Variants & Prices Editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("الأحجام والأسعار (ر.س شامل الضريبة) *", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = {
                    variants.add(EditableVariant("v_${UUID.randomUUID().toString().take(5)}", "", ""))
                }) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة حجم")
                }
            }

            variants.forEachIndexed { idx, v ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = v.labelAr,
                        onValueChange = { variants[idx] = v.copy(labelAr = it); errorMsg = null },
                        label = { Text("الحجم") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = v.priceText,
                        onValueChange = { variants[idx] = v.copy(priceText = it); errorMsg = null },
                        label = { Text("السعر") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("editor_price_$idx"),
                    )
                    if (variants.size > 1) {
                        IconButton(onClick = { variants.removeAt(idx) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الحجم", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it },
                    label = { Text("السعرات") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it },
                    label = { Text("التحضير (د)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = badgeAr,
                onValueChange = { badgeAr = it },
                label = { Text("شارة مميزة (مثل: جديدنا، الأكثر طلباً)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("عرض في قسم الأكثر طلباً / الرئيسية", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = featured, onCheckedChange = { featured = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("متوفر حالياً للطلب", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = available, onCheckedChange = { available = it })
            }

            if (errorMsg != null) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    val cleanName = nameAr.trim()
                    if (cleanName.length < 2) {
                        errorMsg = "يرجى إدخال اسم الصنف"
                        return@Button
                    }
                    val parsedVariants = variants.mapNotNull { ev ->
                        val label = ev.labelAr.trim()
                        val price = ev.priceText.trim().replace(",", ".").toDoubleOrNull()
                        if (label.isNotEmpty() && price != null && price > 0.0) {
                            MenuVariant(ev.id, label, price)
                        } else null
                    }
                    if (parsedVariants.isEmpty()) {
                        errorMsg = "يرجى إدخال حجم وسعر صحيح (أكبر من صفر)"
                        return@Button
                    }
                    onSave(
                        MenuItem(
                            id = itemId,
                            nameAr = cleanName,
                            descriptionAr = descriptionAr.trim(),
                            category = category,
                            imageRes = imageRes,
                            variants = parsedVariants,
                            prepMinutes = prepMinutesText.trim().toIntOrNull()?.coerceIn(1, 180) ?: 15,
                            calories = caloriesText.trim().toIntOrNull()?.coerceIn(0, 5000) ?: 0,
                            badgeAr = badgeAr.trim().ifEmpty { null },
                            featured = featured,
                            customImagePath = customImagePath,
                            available = available,
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("editor_save_menu_item_button"),
            ) {
                Text(
                    if (isNew) "إضافة الصنف إلى المنيو" else "حفظ التعديلات على المنيو",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun ConfirmMenuActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}
