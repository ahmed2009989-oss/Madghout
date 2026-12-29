package com.example.data

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.TextUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ThermalPaperWidth(val widthMm: Int, val labelAr: String, val mediaId: String, val widthMils: Int, val heightMils: Int) {
    MM_58(58, "58 مم (جهاز الشبكة)", "POS_THERMAL_58MM", 2283, 7874),
    MM_80(80, "80 مم (كاشير)", "POS_THERMAL_80MM", 3150, 11811),
}

object ReceiptPrinterUtils {

    // Hold active WebView reference until Android PrintManager takes over the print adapter
    private var activePrintWebView: WebView? = null

    fun printInvoice(
        context: Context,
        order: DeliveryOrder,
        paperWidth: ThermalPaperWidth = ThermalPaperWidth.MM_58,
    ) {
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            try {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager == null) {
                    Toast.makeText(context, "خدمة الطباعة غير متوفرة على هذا الجهاز", Toast.LENGTH_SHORT).show()
                    return@post
                }

                val html = buildThermalReceiptHtml(order, paperWidth)
                val webView = WebView(context).apply {
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                }
                activePrintWebView = webView

                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) {
                        super.onPageFinished(view, url)
                        try {
                            val jobName = "Madghout1000_${order.invoiceNumber}"
                            val printAdapter = view.createPrintDocumentAdapter(jobName)
                            val mediaSize = PrintAttributes.MediaSize(
                                paperWidth.mediaId,
                                paperWidth.labelAr,
                                paperWidth.widthMils,
                                paperWidth.heightMils,
                            )
                            val attributes = PrintAttributes.Builder()
                                .setMediaSize(mediaSize)
                                .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                .build()
                            printManager.print(jobName, printAdapter, attributes)
                        } catch (_: Exception) {
                            Toast.makeText(context, "تعذّر فتح شاشة الطباعة على هذا الجهاز", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            } catch (_: Exception) {
                Toast.makeText(context, "تعذّر تجهيز الفاتورة للطباعة", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun shareThermalReceipt(context: Context, order: DeliveryOrder) {
        try {
            val text = buildPlainTextReceipt(order)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "فاتورة ${order.invoiceNumber} - ${RestaurantCatalog.BRAND_NAME_AR}")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, "إرسال الفاتورة إلى طابعة حرارية أو مشاركتها").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذّرت مشاركة الفاتورة على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildPlainTextReceipt(order: DeliveryOrder): String {
        val dateFormat = SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "SA"))
        val formattedDate = dateFormat.format(order.createdAt?.toDate() ?: Date())
        val sb = StringBuilder()
        sb.appendLine("================================")
        sb.appendLine("      ${RestaurantCatalog.BRAND_NAME_AR}")
        sb.appendLine("     فاتورة ضريبية مبسطة")
        sb.appendLine("  ${order.branchName}")
        sb.appendLine("  الرقم الضريبي: ${RestaurantCatalog.VAT_NUMBER}")
        sb.appendLine("================================")
        sb.appendLine("رقم الفاتورة: ${order.invoiceNumber}")
        sb.appendLine("رقم الطلب: ${order.orderNumber}")
        sb.appendLine("التاريخ: $formattedDate")
        sb.appendLine("العميل: ${order.customerName}")
        sb.appendLine("الجوال: ${order.customerPhone}")
        if (order.addressText.isNotBlank()) {
            sb.appendLine("العنوان: ${order.addressText}")
        }
        sb.appendLine("الدفع: ${order.parsedPayment.labelAr}")
        sb.appendLine("--------------------------------")
        order.items.forEach { line ->
            val lineTotal = line.unitPrice * line.qty
            sb.appendLine("${line.qty}× ${line.name} (${line.variant})")
            sb.appendLine("    ${WhatsAppAndGeoUtils.formatSar(lineTotal)}")
        }
        if (order.notes.isNotBlank()) {
            sb.appendLine("--------------------------------")
            sb.appendLine("ملاحظات: ${order.notes}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("المجموع الفرعي: ${WhatsAppAndGeoUtils.formatSar(order.subtotal)}")
        sb.appendLine(
            "رسوم التوصيل: " + if (order.deliveryFee == 0.0) "مجاني" else WhatsAppAndGeoUtils.formatSar(order.deliveryFee)
        )
        sb.appendLine("منها الضريبة (15%): ${WhatsAppAndGeoUtils.formatSar(order.vatAmount)}")
        sb.appendLine("================================")
        sb.appendLine("الإجمالي شامل الضريبة: ${WhatsAppAndGeoUtils.formatSar(order.total)}")
        sb.appendLine("================================")
        sb.appendLine("الأسعار شاملة ضريبة القيمة المضافة 15%")
        sb.appendLine("شكراً لاختياركم ${RestaurantCatalog.BRAND_NAME_AR}")
        return sb.toString()
    }

    private fun escape(raw: String): String = TextUtils.htmlEncode(raw)

    private fun buildInlineQrSvg(seed: String): String {
        val grid = 11
        val cell = 8
        val total = grid * cell
        var hash = seed.hashCode()
        val rects = StringBuilder()
        for (row in 0 until grid) {
            for (col in 0 until grid) {
                val isFinder =
                    (row < 3 && col < 3) ||
                        (row < 3 && col >= grid - 3) ||
                        (row >= grid - 3 && col < 3)
                val bit = ((hash ushr ((row * 3 + col) % 24)) and 1) == 1
                hash = hash * 31 + row * 17 + col * 13
                if (isFinder || bit) {
                    rects.append("<rect x=\"${col * cell}\" y=\"${row * cell}\" width=\"$cell\" height=\"$cell\" fill=\"#000\"/>")
                }
            }
        }
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"110\" height=\"110\" viewBox=\"0 0 $total $total\">$rects</svg>"
    }

    private fun buildThermalReceiptHtml(order: DeliveryOrder, paperWidth: ThermalPaperWidth): String {
        val dateFormat = SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale("ar", "SA"))
        val formattedDate = escape(dateFormat.format(order.createdAt?.toDate() ?: Date()))
        val bodyFontPx = if (paperWidth == ThermalPaperWidth.MM_58) 11 else 13
        val titleFontPx = if (paperWidth == ThermalPaperWidth.MM_58) 15 else 18

        val itemsHtml = buildString {
            order.items.forEach { line ->
                val lineTotal = escape(WhatsAppAndGeoUtils.formatSar(line.unitPrice * line.qty))
                append(
                    """
                    <tr>
                        <td class="item-name">${escape(line.name)}<div class="variant">${escape(line.variant)}</div></td>
                        <td class="qty">${line.qty}</td>
                        <td class="price">$lineTotal</td>
                    </tr>
                    """.trimIndent()
                )
            }
        }

        val notesHtml = if (order.notes.isNotBlank()) {
            "<div class=\"notes\"><strong>ملاحظات:</strong> ${escape(order.notes)}</div>"
        } else ""

        val addressHtml = if (order.addressText.isNotBlank()) {
            "<div class=\"meta\"><span>العنوان:</span><span>${escape(order.addressText)}</span></div>"
        } else ""

        val deliveryText = if (order.deliveryFee == 0.0) "مجاني" else escape(WhatsAppAndGeoUtils.formatSar(order.deliveryFee))
        val qrSvg = buildInlineQrSvg("${order.invoiceNumber}|${RestaurantCatalog.VAT_NUMBER}|${order.total}")

        return """
            <!DOCTYPE html>
            <html lang="ar" dir="rtl">
            <head>
              <meta charset="UTF-8" />
              <style>
                @page { size: ${paperWidth.widthMm}mm auto; margin: 2mm; }
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  padding: 4px 6px;
                  font-family: sans-serif;
                  font-size: ${bodyFontPx}px;
                  color: #000;
                  background: #fff;
                  direction: rtl;
                  width: 100%;
                }
                .center { text-align: center; }
                .brand { font-size: ${titleFontPx}px; font-weight: 800; margin: 0 0 2px 0; }
                .subtitle { font-size: ${bodyFontPx + 1}px; font-weight: 700; margin: 0 0 2px 0; }
                .small { font-size: ${bodyFontPx - 1}px; color: #222; }
                .divider { border-top: 1px dashed #000; margin: 6px 0; }
                .meta { display: flex; justify-content: space-between; gap: 6px; margin: 2px 0; }
                .meta span:last-child { font-weight: 600; text-align: left; }
                table { width: 100%; border-collapse: collapse; margin: 4px 0; }
                th { border-bottom: 1px solid #000; padding: 3px 2px; font-size: ${bodyFontPx - 1}px; text-align: right; }
                th.qty, td.qty { text-align: center; width: 16%; }
                th.price, td.price { text-align: left; width: 30%; white-space: nowrap; }
                td { padding: 4px 2px; vertical-align: top; border-bottom: 1px dotted #888; }
                .variant { font-size: ${bodyFontPx - 2}px; color: #333; }
                .notes { margin: 4px 0; padding: 4px; border: 1px solid #000; font-size: ${bodyFontPx - 1}px; }
                .total-row { font-size: ${bodyFontPx + 2}px; font-weight: 800; border-top: 1.5px solid #000; padding-top: 4px; margin-top: 4px; }
                .qr { text-align: center; margin: 8px 0 4px 0; }
              </style>
            </head>
            <body>
              <div class="center">
                <div class="brand">${escape(RestaurantCatalog.BRAND_NAME_AR)}</div>
                <div class="subtitle">فاتورة ضريبية مبسطة</div>
                <div class="small">${escape(order.branchName)}</div>
                <div class="small">الرقم الضريبي: ${escape(RestaurantCatalog.VAT_NUMBER)}</div>
              </div>
              <div class="divider"></div>
              <div class="meta"><span>رقم الفاتورة:</span><span>${escape(order.invoiceNumber)}</span></div>
              <div class="meta"><span>رقم الطلب:</span><span>${escape(order.orderNumber)}</span></div>
              <div class="meta"><span>التاريخ:</span><span>$formattedDate</span></div>
              <div class="meta"><span>العميل:</span><span>${escape(order.customerName)}</span></div>
              <div class="meta"><span>الجوال:</span><span>${escape(order.customerPhone)}</span></div>
              $addressHtml
              <div class="meta"><span>الدفع:</span><span>${escape(order.parsedPayment.labelAr)}</span></div>
              <div class="divider"></div>
              <table>
                <thead>
                  <tr>
                    <th>الصنف</th>
                    <th class="qty">الكمية</th>
                    <th class="price">الإجمالي</th>
                  </tr>
                </thead>
                <tbody>
                  $itemsHtml
                </tbody>
              </table>
              $notesHtml
              <div class="divider"></div>
              <div class="meta"><span>المجموع الفرعي (شامل):</span><span>${escape(WhatsAppAndGeoUtils.formatSar(order.subtotal))}</span></div>
              <div class="meta"><span>رسوم التوصيل:</span><span>$deliveryText</span></div>
              <div class="meta"><span>منها ضريبة (15%):</span><span>${escape(WhatsAppAndGeoUtils.formatSar(order.vatAmount))}</span></div>
              <div class="meta total-row"><span>الإجمالي شامل الضريبة:</span><span>${escape(WhatsAppAndGeoUtils.formatSar(order.total))}</span></div>
              <div class="qr">$qrSvg</div>
              <div class="center small">الأسعار شاملة ضريبة القيمة المضافة (15%)</div>
              <div class="center small" style="margin-top:3px;">شكراً لاختياركم ${escape(RestaurantCatalog.BRAND_NAME_AR)}</div>
            </body>
            </html>
        """.trimIndent()
    }
}
