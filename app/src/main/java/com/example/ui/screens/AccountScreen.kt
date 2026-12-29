package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.Branch
import com.example.data.RestaurantCatalog
import com.example.data.UserProfile
import com.example.data.WhatsAppAndGeoUtils
import com.example.ui.onGoogleSignInClicked
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.HerbGreen
import com.example.ui.theme.OnGreenContainer
import com.example.ui.theme.WhatsAppGreen

@Composable
fun AccountScreen(
    userEmail: String?,
    userProfile: UserProfile?,
    selectedBranch: Branch,
    onSaveProfile: (String, String, String, String) -> Unit,
    onAuthSuccess: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
    onOpenAdminPortal: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var name by remember { mutableStateOf(userProfile?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
    var address by remember { mutableStateOf(userProfile?.addressText.orEmpty()) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            if (name.isBlank()) name = userProfile.fullName
            if (phone.isBlank()) phone = userProfile.phone
            if (address.isBlank()) address = userProfile.addressText
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("الإعدادات", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = if (!userEmail.isNullOrBlank()) "حسابك متصل: $userEmail" else "إدارة بيانات التوصيل وموقع الفرع والتواصل معنا",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Google account sync card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (!userEmail.isNullOrBlank()) GreenContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (!userEmail.isNullOrBlank()) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                            null,
                            tint = if (!userEmail.isNullOrBlank()) HerbGreen else MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!userEmail.isNullOrBlank()) "مزامنة الحساب مفعّلة" else "حفظ طلباتك وفواتيرك بحساب Google",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (!userEmail.isNullOrBlank()) OnGreenContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        text = if (!userEmail.isNullOrBlank()) {
                            "يتم حفظ جميع طلباتك وفواتيرك تلقائياً في حسابك."
                        } else {
                            "سجّل الدخول بحساب Google لحفظ سجل طلباتك وفواتيرك والوصول إليها من أي جهاز."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (userEmail.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        onAuthSuccess()
                                        onShowMessage("تم ربط حساب Google بنجاح!")
                                    },
                                    onAuthError = { msg -> onShowMessage(msg) },
                                    scope = scope,
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("ربط حساب Google")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Saved profile form
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بيانات العميل المحفوظة", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("الاسم الكامل") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم الجوال") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("العنوان الافتراضي") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSaveProfile(name, phone, address, selectedBranch.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button"),
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("حفظ البيانات")
                    }
                }
            }
        }

        // Active Branch Card (Dhahrat Laban)
        item {
            Text("الفرع المفعل حالياً للتوصيل", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selectedBranch.nameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(selectedBranch.addressAr, style = MaterialTheme.typography.bodySmall)
                    Text(selectedBranch.hoursAr, style = MaterialTheme.typography.bodySmall)
                    Text("جوال وواتساب الفرع: ${selectedBranch.phone}", style = MaterialTheme.typography.bodySmall)
                    Text("الرقم الضريبي: ${RestaurantCatalog.VAT_NUMBER}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                WhatsAppAndGeoUtils.openWhatsAppOrder(context, "السلام عليكم، لدي استفسار بخصوص ${RestaurantCatalog.BRAND_NAME_AR} - فرع ظهرة لبن")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("واتساب")
                        }
                        OutlinedButton(
                            onClick = { WhatsAppAndGeoUtils.openDialer(context, selectedBranch.phone) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("اتصال")
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedBranch.mapsUrl.isNotBlank()) {
                                    WhatsAppAndGeoUtils.openUrl(context, selectedBranch.mapsUrl)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("الموقع")
                        }
                    }
                    OutlinedButton(
                        onClick = { WhatsAppAndGeoUtils.openUrl(context, RestaurantCatalog.WEBSITE_URL) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_official_website_button"),
                    ) {
                        Icon(Icons.Rounded.Language, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("زيارة الموقع الإلكتروني الرسمي")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        // Future branches placeholder (Khaleej from promo poster)
        item {
            Text("فروع أخرى (للتوسع القادم)", style = MaterialTheme.typography.titleMedium)
        }
        items(RestaurantCatalog.upcomingBranches, key = { it.id }) { branch ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(branch.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(branch.hoursAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { WhatsAppAndGeoUtils.openDialer(context, branch.phone) }) {
                        Icon(Icons.Rounded.Call, contentDescription = "اتصال بالفرع", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        // Subtle footer margin entry for restaurant management (username/password gated)
        item {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAdminPortal)
                    .padding(vertical = 14.dp, horizontal = 8.dp)
                    .testTag("admin_portal_footer_entry"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "دخول إدارة المطعم",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
            Text(
                text = "${RestaurantCatalog.BRAND_NAME_AR} • ${RestaurantCatalog.BRAND_SLOGAN_AR}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
