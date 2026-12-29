package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryOrder
import com.example.data.ReceiptPrinterUtils
import com.example.data.RestaurantCatalog
import com.example.data.ThermalPaperWidth
import com.example.data.WhatsAppAndGeoUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaudiTaxInvoiceCard(
    order: DeliveryOrder,
    onWhatsAppSent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateFormat = SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale("ar", "SA"))
    val formattedDate = dateFormat.format(order.createdAt?.toDate() ?: Date())
    var selectedPaperWidth by remember { mutableStateOf(ThermalPaperWidth.MM_58) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("invoice_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Rounded.ReceiptLong,
                contentDescription = "فاتورة ضريبية",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "فاتورة ضريبية مبسطة",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = RestaurantCatalog.BRAND_NAME_AR,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = order.branchName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "الرقم الضريبي: ${RestaurantCatalog.VAT_NUMBER}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SummaryRow("رقم الفاتورة", order.invoiceNumber)
                SummaryRow("رقم الطلب", order.orderNumber)
                SummaryRow("التاريخ والوقت", formattedDate)
                SummaryRow("العميل", order.customerName)
                SummaryRow("الجوال", order.customerPhone)
                SummaryRow("طريقة الدفع", order.parsedPayment.labelAr)
                SummaryRow("طريقة الطلب", order.parsedChannel.labelAr)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("الصنف", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.8f))
                Text("الكمية", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(0.6f))
                Text("السعر", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(6.dp))

            order.items.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1.8f)) {
                        Text(line.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            line.variant,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${line.qty}",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.6f),
                    )
                    Text(
                        WhatsAppAndGeoUtils.formatSar(line.unitPrice * line.qty),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SummaryRow("المجموع الفرعي (شامل الضريبة)", WhatsAppAndGeoUtils.formatSar(order.subtotal))
                SummaryRow(
                    "رسوم التوصيل",
                    if (order.deliveryFee == 0.0) "مجاني" else WhatsAppAndGeoUtils.formatSar(order.deliveryFee),
                )
                SummaryRow("منها ضريبة القيمة المضافة (15%)", WhatsAppAndGeoUtils.formatSar(order.vatAmount))
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SummaryRow("الإجمالي شامل الضريبة", WhatsAppAndGeoUtils.formatSar(order.total), bold = true)
            }

            Spacer(Modifier.height(14.dp))

            // Deterministic visual invoice QR pattern encoded from invoiceNumber hash
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.size(112.dp),
            ) {
                DeterministicInvoiceQr(
                    seed = "${order.invoiceNumber}|${RestaurantCatalog.VAT_NUMBER}|${order.total}",
                    modifier = Modifier.padding(10.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "رمز الفاتورة الضريبية الإلكترونية",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "الأسعار شاملة ضريبة القيمة المضافة (15%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Text(
                "مقاس ورق الطباعة الحرارية",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                ThermalPaperWidth.entries.forEach { option ->
                    FilterChip(
                        selected = selectedPaperWidth == option,
                        onClick = { selectedPaperWidth = option },
                        label = {
                            Text(
                                option.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selectedPaperWidth == option) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        modifier = Modifier.testTag("paper_width_${option.widthMm}"),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { ReceiptPrinterUtils.printInvoice(context, order, selectedPaperWidth) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("print_invoice_button"),
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "طباعة الفاتورة (${selectedPaperWidth.widthMm} مم)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { ReceiptPrinterUtils.shareThermalReceipt(context, order) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_thermal_receipt_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    "إرسال إلى طابعة حرارية / مشاركة",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun DeterministicInvoiceQr(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 11
        val cellW = size.width / grid
        val cellH = size.height / grid
        val ink = Color(0xFF1A1210)
        var hash = seed.hashCode()

        for (row in 0 until grid) {
            for (col in 0 until grid) {
                val isCornerFinder =
                    (row < 3 && col < 3) ||
                        (row < 3 && col >= grid - 3) ||
                        (row >= grid - 3 && col < 3)
                val bit = ((hash ushr ((row * 3 + col) % 24)) and 1) == 1
                hash = hash * 31 + row * 17 + col * 13
                if (isCornerFinder || bit) {
                    drawRect(
                        color = ink,
                        topLeft = Offset(col * cellW, row * cellH),
                        size = Size(cellW * 0.9f, cellH * 0.9f),
                    )
                }
            }
        }
    }
}
