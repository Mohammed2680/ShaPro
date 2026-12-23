package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.model.BatteryType
import com.example.model.ClientInstallation
import com.example.model.PackageTier
import com.example.model.ShopProfile
import com.example.model.SystemProposal
import java.io.File
import java.io.FileOutputStream

object QuoteShareHelper {

    fun buildWhatsAppQuoteText(
        shop: ShopProfile,
        quoteNumber: String,
        customerName: String,
        proposal: SystemProposal,
        totalPrice: Double,
        warrantyMonths: Int,
        terms: String
    ): String {
        val currency = shop.currency.ifBlank { "ر.س" }
        return buildString {
            appendLine("*عرض سعر منظومة طاقة شمسية*")
            appendLine("من: ${shop.shopName}")
            if (shop.city.isNotBlank() || shop.phone.isNotBlank()) {
                appendLine("${shop.city} ${if (shop.phone.isNotBlank()) "| ${shop.phone}" else ""}".trim())
            }
            appendLine("رقم العرض: $quoteNumber")
            appendLine("العميل: $customerName")
            appendLine("──────────────")
            appendLine("الباقة المقترحة: *${proposal.tier.labelAr}* (${proposal.batteryType.labelAr})")
            appendLine("• الانفرتر: ${DateUtils.formatDecimal(proposal.inverterKw)} ك.و (${proposal.inverterVoltage}V)")
            appendLine("• البطاريات: ${proposal.batteryUnitLabel} — إجمالي ${DateUtils.formatDecimal(proposal.batteryKwh)} kWh")
            appendLine("• الألواح: ${proposal.panelCount} × ${proposal.panelWattsEach} واط (${DateUtils.formatDecimal(proposal.totalSolarKw)} kWp)")
            appendLine("• وقت التشغيل الاحتياطي التقريبي: ${DateUtils.formatDecimal(proposal.autonomyHours)} ساعة")
            appendLine("──────────────")
            appendLine("الإجمالي شامل التركيب: *${DateUtils.formatMoney(totalPrice)} $currency*")
            appendLine("ضمان المنظومة: $warrantyMonths شهر | ضمان البطارية: ${proposal.batteryWarrantyMonths} شهر")
            if (terms.isNotBlank()) {
                appendLine()
                appendLine("الشروط: $terms")
            }
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "مشاركة عبر واتساب أو تطبيق آخر") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح قائمة المشاركة", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareQuotePdf(
        context: Context,
        shop: ShopProfile,
        quoteNumber: String,
        customerName: String,
        customerPhone: String,
        proposal: SystemProposal,
        totalPrice: Double,
        warrantyMonths: Int,
        terms: String,
        peakLoadWatts: Int,
        dailyEnergyWh: Int
    ) {
        try {
            val file = generateQuotePdfFile(
                context = context,
                shop = shop,
                quoteNumber = quoteNumber,
                customerName = customerName,
                customerPhone = customerPhone,
                proposal = proposal,
                totalPrice = totalPrice,
                warrantyMonths = warrantyMonths,
                terms = terms,
                peakLoadWatts = peakLoadWatts,
                dailyEnergyWh = dailyEnergyWh
            )
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "عرض سعر $quoteNumber - ${shop.shopName}")
                putExtra(Intent.EXTRA_TEXT, "عرض سعر منظومة شمسية للعميل $customerName")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة عرض السعر PDF"))
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر إنشاء ملف PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareMaintenanceReminder(
        context: Context,
        shop: ShopProfile,
        installation: ClientInstallation,
        messageType: String
    ) {
        val text = buildString {
            appendLine("مرحباً ${installation.customerName}،")
            appendLine("معك ${shop.shopName} بخصوص منظومتك الشمسية (${installation.systemSummary}).")
            appendLine()
            appendLine(messageType)
            if (shop.phone.isNotBlank()) {
                appendLine()
                appendLine("للحجز والاستفسار: ${shop.phone}")
            }
        }
        shareText(context, text, "إرسال تذكير للعميل")
    }

    fun shareQuoteImage(
        context: Context,
        shop: ShopProfile,
        quoteNumber: String,
        customerName: String,
        customerPhone: String,
        proposal: SystemProposal,
        totalPrice: Double,
        warrantyMonths: Int,
        terms: String,
        peakLoadWatts: Int,
        dailyEnergyWh: Int
    ) {
        try {
            val width = 1080
            val height = 1480
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val teal = Color.rgb(11, 61, 76)
            val gold = Color.rgb(224, 140, 0)
            val cream = Color.rgb(251, 248, 241)
            val border = Color.rgb(220, 212, 194)
            val ink = Color.rgb(20, 33, 38)
            val muted = Color.rgb(75, 92, 99)
            val emerald = Color.rgb(13, 130, 89)
            val currency = shop.currency.ifBlank { "ر.س" }

            canvas.drawColor(Color.WHITE)

            // Header
            canvas.drawRect(0f, 0f, width.toFloat(), 250f, Paint().apply { color = teal })
            canvas.drawRect(0f, 238f, width.toFloat(), 250f, Paint().apply { color = gold })

            // Optional saved shop logo
            val logoFile = File(context.filesDir, "shop_logo.png")
            if (logoFile.exists()) {
                val logoBmp = BitmapFactory.decodeFile(logoFile.absolutePath)
                if (logoBmp != null) {
                    val dst = RectF(width - 170f, 52f, width - 56f, 166f)
                    canvas.drawRoundRect(dst, 20f, 20f, Paint().apply { color = Color.WHITE })
                    canvas.drawBitmap(logoBmp, null, RectF(dst.left + 8f, dst.top + 8f, dst.right - 8f, dst.bottom - 8f), Paint(Paint.FILTER_BITMAP_FLAG))
                    logoBmp.recycle()
                }
            }
            val rightEdge = if (logoFile.exists()) width - 196f else width - 56f

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 46f
                isFakeBoldText = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(shop.shopName, rightEdge, 108f, titlePaint)

            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 238, 244)
                textSize = 26f
                textAlign = Paint.Align.RIGHT
            }
            val meta = listOf(shop.city, shop.phone).filter { it.isNotBlank() }.joinToString(" | ")
            if (meta.isNotBlank()) canvas.drawText(meta, rightEdge, 156f, subPaint)
            canvas.drawText("عرض سعر منظومة طاقة شمسية", rightEdge, 200f, subPaint)

            canvas.drawText(quoteNumber, 56f, 102f, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 224, 150)
                textSize = 26f
                isFakeBoldText = true
                textAlign = Paint.Align.LEFT
            })
            canvas.drawText(DateUtils.formatDate(System.currentTimeMillis()), 56f, 146f, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 23f
                textAlign = Paint.Align.LEFT
            })

            // Customer card
            val custRect = RectF(56f, 290f, width - 56f, 430f)
            canvas.drawRoundRect(custRect, 22f, 22f, Paint().apply { color = cream })
            canvas.drawRoundRect(custRect, 22f, 22f, Paint().apply { color = border; style = Paint.Style.STROKE; strokeWidth = 2f })

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 22f; textAlign = Paint.Align.RIGHT }
            val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 30f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }
            canvas.drawText("العميل الكريم", width - 84f, 338f, labelPaint)
            canvas.drawText(customerName, width - 84f, 386f, valuePaint)
            if (customerPhone.isNotBlank()) {
                canvas.drawText("جوال: $customerPhone", width - 480f, 386f, valuePaint)
            }
            canvas.drawText(
                "الحمل: $peakLoadWatts واط  •  ${DateUtils.formatDecimal(dailyEnergyWh / 1000.0)} kWh/يوم",
                84f, 386f,
                TextPaint(labelPaint).apply { textAlign = Paint.Align.LEFT; color = teal; textSize = 22f }
            )

            // Package header
            var y = 496f
            val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; textSize = 32f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }
            canvas.drawText("الباقة المقترحة: ${proposal.tier.labelAr} (${proposal.batteryType.labelAr})", width - 56f, y, hPaint)
            y += 30f

            // Table header
            val th = RectF(56f, y, width - 56f, y + 66f)
            canvas.drawRoundRect(th, 14f, 14f, Paint().apply { color = teal })
            val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 24f; isFakeBoldText = true; textAlign = Paint.Align.RIGHT }
            canvas.drawText("البند", width - 82f, y + 42f, thPaint)
            canvas.drawText("المواصفات", width - 320f, y + 42f, thPaint)
            canvas.drawText("السعر", 82f, y + 42f, TextPaint(thPaint).apply { textAlign = Paint.Align.LEFT })
            y += 74f

            val rows = listOf(
                Triple("الانفرتر", "${DateUtils.formatDecimal(proposal.inverterKw)} ك.و (${proposal.inverterVoltage}V)", "${DateUtils.formatMoney(proposal.inverterPrice)} $currency"),
                Triple("البطاريات", "${proposal.batteryUnitLabel} (${DateUtils.formatDecimal(proposal.batteryKwh)} kWh)", "${DateUtils.formatMoney(proposal.batteryPrice)} $currency"),
                Triple("الألواح الشمسية", "${proposal.panelCount} × ${proposal.panelWattsEach}W (${DateUtils.formatDecimal(proposal.totalSolarKw)} kWp)", "${DateUtils.formatMoney(proposal.panelsPrice)} $currency"),
                Triple("التركيب والملحقات", "هياكل + كوابل + قواطع + برمجة", "${DateUtils.formatMoney(proposal.installationPrice)} $currency")
            )
            val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 24f; textAlign = Paint.Align.RIGHT }
            rows.forEachIndexed { i, (title, spec, price) ->
                val rr = RectF(56f, y, width - 56f, y + 86f)
                if (i % 2 == 1) canvas.drawRect(rr, Paint().apply { color = cream })
                canvas.drawLine(56f, y + 86f, width - 56f, y + 86f, Paint().apply { color = border; strokeWidth = 1.5f })
                canvas.drawText(title, width - 82f, y + 52f, TextPaint(rowPaint).apply { isFakeBoldText = true })
                canvas.drawText(spec, width - 320f, y + 52f, rowPaint)
                canvas.drawText(price, 82f, y + 52f, TextPaint(rowPaint).apply { textAlign = Paint.Align.LEFT; color = teal; isFakeBoldText = true })
                y += 86f
            }

            // Total highlight
            y += 40f
            val totalRect = RectF(56f, y, width - 56f, y + 132f)
            canvas.drawRoundRect(totalRect, 20f, 20f, Paint().apply { color = Color.rgb(255, 239, 199) })
            canvas.drawRoundRect(totalRect, 20f, 20f, Paint().apply { color = gold; style = Paint.Style.STROKE; strokeWidth = 3f })
            canvas.drawText("الإجمالي النهائي شامل التركيب", width - 86f, y + 54f, TextPaint(hPaint).apply { color = ink; textSize = 28f })
            canvas.drawText("تشغيل احتياطي تقريبي: ${DateUtils.formatDecimal(proposal.autonomyHours)} ساعة", width - 86f, y + 98f, labelPaint)
            canvas.drawText("${DateUtils.formatMoney(totalPrice)} $currency", 86f, y + 82f, TextPaint(hPaint).apply {
                textAlign = Paint.Align.LEFT
                textSize = 44f
                color = teal
            })

            // Warranty box
            y += 168f
            val wRect = RectF(56f, y, width - 56f, y + 112f)
            canvas.drawRoundRect(wRect, 18f, 18f, Paint().apply { color = Color.rgb(209, 244, 229) })
            canvas.drawText("الضمان المعتمد", width - 86f, y + 46f, TextPaint(hPaint).apply { color = emerald; textSize = 26f })
            canvas.drawText(
                "ضمان النظام: $warrantyMonths شهر  •  ضمان البطارية: ${proposal.batteryWarrantyMonths} شهر",
                width - 86f, y + 88f,
                TextPaint(rowPaint).apply { color = Color.rgb(4, 56, 37) }
            )

            // Terms
            if (terms.isNotBlank()) {
                y += 150f
                val termsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 22f }
                val layout = StaticLayout.Builder.obtain(terms, 0, terms.length, termsPaint, width - 112)
                    .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                    .setLineSpacing(8f, 1f)
                    .build()
                canvas.save()
                canvas.translate(56f, y)
                layout.draw(canvas)
                canvas.restore()
            }

            canvas.drawText("صادر عبر تطبيق شمسي برو | SolarPro", width / 2f, height - 42f, TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted; textSize = 20f; textAlign = Paint.Align.CENTER
            })

            val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
            val safeName = quoteNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(dir, "SolarPro_$safeName.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()

            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "عرض سعر $quoteNumber — $customerName")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة عرض السعر كصورة للواتساب"))
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر إنشاء صورة العرض: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun generateQuotePdfFile(
        context: Context,
        shop: ShopProfile,
        quoteNumber: String,
        customerName: String,
        customerPhone: String,
        proposal: SystemProposal,
        totalPrice: Double,
        warrantyMonths: Int,
        terms: String,
        peakLoadWatts: Int,
        dailyEnergyWh: Int
    ): File {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 width at 72dpi
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val teal = Color.rgb(11, 61, 76)
        val gold = Color.rgb(224, 140, 0)
        val cream = Color.rgb(251, 248, 241)
        val cardBorder = Color.rgb(220, 212, 194)
        val ink = Color.rgb(20, 33, 38)
        val muted = Color.rgb(75, 92, 99)
        val emerald = Color.rgb(13, 130, 89)
        val currency = shop.currency.ifBlank { "ر.س" }

        // Background
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        // Header banner
        val headerPaint = Paint().apply { color = teal }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 130f, headerPaint)
        val accentPaint = Paint().apply { color = gold }
        canvas.drawRect(0f, 124f, pageWidth.toFloat(), 130f, accentPaint)

        // Optional saved shop logo
        val logoFile = File(context.filesDir, "shop_logo.png")
        val hasLogo = if (logoFile.exists()) {
            val logoBmp = BitmapFactory.decodeFile(logoFile.absolutePath)
            if (logoBmp != null) {
                val dst = RectF(pageWidth - 96f, 26f, pageWidth - 34f, 88f)
                canvas.drawRoundRect(dst, 10f, 10f, Paint().apply { color = Color.WHITE })
                canvas.drawBitmap(
                    logoBmp,
                    null,
                    RectF(dst.left + 4f, dst.top + 4f, dst.right - 4f, dst.bottom - 4f),
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                logoBmp.recycle()
                true
            } else {
                false
            }
        } else {
            false
        }
        val headerRight = if (hasLogo) pageWidth - 108f else pageWidth - 36f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(shop.shopName, headerRight, 56f, titlePaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 238, 244)
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }
        val shopMeta = listOf(shop.city, shop.phone).filter { it.isNotBlank() }.joinToString(" | ")
        if (shopMeta.isNotBlank()) {
            canvas.drawText(shopMeta, headerRight, 84f, subPaint)
        }
        canvas.drawText("عرض سعر منظومة طاقة شمسية", headerRight, 108f, subPaint)

        val quoteNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 224, 150)
            textSize = 13f
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(quoteNumber, 36f, 56f, quoteNumPaint)
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(DateUtils.formatDate(System.currentTimeMillis()), 36f, 82f, datePaint)

        // Customer Box
        val boxPaint = Paint().apply { color = cream }
        val borderPaint = Paint().apply {
            color = cardBorder
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val customerRect = RectF(36f, 156f, pageWidth - 36f, 230f)
        canvas.drawRoundRect(customerRect, 10f, 10f, boxPaint)
        canvas.drawRoundRect(customerRect, 10f, 10f, borderPaint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 11.5f
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 14f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("بيانات العميل", pageWidth - 52f, 180f, labelPaint)
        canvas.drawText(customerName, pageWidth - 52f, 206f, valuePaint)
        if (customerPhone.isNotBlank()) {
            canvas.drawText("جوال: $customerPhone", pageWidth - 280f, 206f, valuePaint)
        }
        val loadMeta = "الحمل: $peakLoadWatts واط | الاستهلاك اليومي: ${DateUtils.formatDecimal(dailyEnergyWh / 1000.0)} kWh"
        canvas.drawText(loadMeta, 52f, 206f, TextPaint(labelPaint).apply { textAlign = Paint.Align.LEFT; color = teal })

        // Section heading
        var y = 266f
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 16f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("تفاصيل الباقة المقترحة: ${proposal.tier.labelAr} (${proposal.batteryType.shortLabelAr})", pageWidth - 36f, y, headingPaint)
        y += 18f

        // Table Header
        val thRect = RectF(36f, y, pageWidth - 36f, y + 34f)
        canvas.drawRoundRect(thRect, 6f, 6f, headerPaint)
        val thPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12.5f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("البند", pageWidth - 50f, y + 22f, thPaint)
        canvas.drawText("المواصفات", pageWidth - 200f, y + 22f, thPaint)
        canvas.drawText("السعر التقديري", 52f, y + 22f, TextPaint(thPaint).apply { textAlign = Paint.Align.LEFT })
        y += 38f

        val rows = listOf(
            Triple("الانفرتر", "${DateUtils.formatDecimal(proposal.inverterKw)} ك.و — نظام ${proposal.inverterVoltage}V", "${DateUtils.formatMoney(proposal.inverterPrice)} $currency"),
            Triple("البطاريات", "${proposal.batteryUnitLabel} (${DateUtils.formatDecimal(proposal.batteryKwh)} kWh)", "${DateUtils.formatMoney(proposal.batteryPrice)} $currency"),
            Triple("الألواح الشمسية", "${proposal.panelCount} × ${proposal.panelWattsEach}W (${DateUtils.formatDecimal(proposal.totalSolarKw)} kWp)", "${DateUtils.formatMoney(proposal.panelsPrice)} $currency"),
            Triple("التركيب والملحقات", "هياكل + كوابل + قواطع + برمجة", "${DateUtils.formatMoney(proposal.installationPrice)} $currency")
        )

        val rowText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 12.5f
            textAlign = Paint.Align.RIGHT
        }
        rows.forEachIndexed { idx, (item, spec, price) ->
            val rRect = RectF(36f, y, pageWidth - 36f, y + 40f)
            if (idx % 2 == 1) {
                canvas.drawRect(rRect, boxPaint)
            }
            canvas.drawLine(36f, y + 40f, pageWidth - 36f, y + 40f, Paint().apply { color = cardBorder; strokeWidth = 0.8f })
            canvas.drawText(item, pageWidth - 50f, y + 25f, TextPaint(rowText).apply { isFakeBoldText = true })
            canvas.drawText(spec, pageWidth - 200f, y + 25f, rowText)
            canvas.drawText(price, 52f, y + 25f, TextPaint(rowText).apply { textAlign = Paint.Align.LEFT; color = teal })
            y += 40f
        }

        // Total Card
        y += 22f
        val totalRect = RectF(36f, y, pageWidth - 36f, y + 66f)
        canvas.drawRoundRect(totalRect, 10f, 10f, Paint().apply { color = Color.rgb(255, 239, 199) })
        canvas.drawRoundRect(totalRect, 10f, 10f, Paint().apply { color = gold; style = Paint.Style.STROKE; strokeWidth = 1.5f })
        canvas.drawText("الإجمالي النهائي شامل التركيب", pageWidth - 52f, y + 28f, TextPaint(headingPaint).apply { color = ink; textSize = 14f })
        canvas.drawText("وقت التشغيل الاحتياطي التقريبي: ${DateUtils.formatDecimal(proposal.autonomyHours)} ساعة", pageWidth - 52f, y + 50f, labelPaint)
        canvas.drawText("${DateUtils.formatMoney(totalPrice)} $currency", 52f, y + 41f, TextPaint(headingPaint).apply {
            textAlign = Paint.Align.LEFT
            textSize = 21f
            color = teal
        })

        // Warranty Card
        y += 90f
        val wRect = RectF(36f, y, pageWidth - 36f, y + 62f)
        canvas.drawRoundRect(wRect, 10f, 10f, Paint().apply { color = Color.rgb(209, 244, 229) })
        canvas.drawText("الضمان المعتمد", pageWidth - 52f, y + 25f, TextPaint(headingPaint).apply { color = emerald; textSize = 13.5f })
        canvas.drawText(
            "ضمان الانفرتر والتركيب: $warrantyMonths شهر  •  ضمان البطارية (${proposal.batteryType.shortLabelAr}): ${proposal.batteryWarrantyMonths} شهر",
            pageWidth - 52f,
            y + 47f,
            TextPaint(rowText).apply { color = Color.rgb(4, 56, 37) }
        )

        // Terms
        if (terms.isNotBlank()) {
            y += 90f
            canvas.drawText("الشروط والملاحظات", pageWidth - 36f, y, headingPaint)
            y += 14f
            val termsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 11.5f
            }
            val layout = StaticLayout.Builder.obtain(terms, 0, terms.length, termsPaint, pageWidth - 72)
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(4f, 1f)
                .build()
            canvas.save()
            canvas.translate(36f, y)
            layout.draw(canvas)
            canvas.restore()
        }

        // Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("صادر عبر تطبيق شمسي برو | SolarPro", pageWidth / 2f, pageHeight - 28f, footerPaint)

        pdfDocument.finishPage(page)

        val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
        val safeName = quoteNumber.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "SolarPro_$safeName.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return file
    }

    fun formatPackageTitle(tierRaw: String, batteryRaw: String): String =
        "${PackageTier.fromRaw(tierRaw).labelAr} • ${BatteryType.fromRaw(batteryRaw).shortLabelAr}"
}
