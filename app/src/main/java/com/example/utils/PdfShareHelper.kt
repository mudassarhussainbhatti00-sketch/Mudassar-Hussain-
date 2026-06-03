package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Bill
import com.example.data.model.BillItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfShareHelper {

    fun generatePdf(context: Context, bill: Bill): File? {
        val sdfDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val dateStr = sdfDate.format(Date(bill.timestamp))

        // Decode bill items from itemsJson
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val listType = Types.newParameterizedType(List::class.java, BillItem::class.java)
        val adapter = moshi.adapter<List<BillItem>>(listType)
        val itemsList: List<BillItem> = try {
            adapter.fromJson(bill.itemsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size: 595 x 842 points
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        // Paints for content
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
        }

        val boldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        // 1. Draw teal header band
        val brandPaint = Paint().apply {
            color = Color.parseColor("#00796B") // Teal 700
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 90f, brandPaint)

        // Title inside header band
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText("ASAN BILL MAKER", 40f, 52f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#E0F2F1") // Teal 50
            textSize = 10f
            isAntiAlias = true
        }
        canvas.drawText("Digital Invoice & Receipt", 40f, 72f, subtitlePaint)

        // Invoice Text in brand color band
        val invoiceTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("INVOICE", 555f, 52f, invoiceTextPaint)

        // 2. Bill Metadata Panel (Left block: Customer details, Right block: Bill details)
        val metaY = 125f
        boldPaint.textSize = 11f
        canvas.drawText("CUSTOMER DETAILS (Grahak):", 40f, metaY, boldPaint)
        
        textPaint.textSize = 11f
        var currentY = metaY + 18f
        canvas.drawText("Naam (Name): ${bill.customerName.ifBlank { "Walking Customer" }}", 40f, currentY, textPaint)
        
        if (bill.customerPhone.isNotBlank()) {
            currentY += 16f
            canvas.drawText("Phone Number: ${bill.customerPhone}", 40f, currentY, textPaint)
        }

        // Bill Info (Right Aligned)
        val rightX = 555f
        val metaRightPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val metaRightBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        canvas.drawText("INVOICE DETAILS:", rightX, metaY, metaRightBoldPaint)
        canvas.drawText("Bill Number: #100${bill.id}", rightX, metaY + 18f, metaRightPaint)
        canvas.drawText("Tarikh (Date): $dateStr", rightX, metaY + 34f, metaRightPaint)
        val statusText = if (bill.isPaid) "PAID (Vasool Shuda)" else "UNPAID (Baqaya)"
        val statusPaint = Paint().apply {
            color = if (bill.isPaid) Color.parseColor("#388E3C") else Color.parseColor("#D32F2F")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("Status: $statusText", rightX, metaY + 50f, statusPaint)

        // 3. Draw Table Headers
        var tableY = metaY + 75f
        val linePaint = Paint().apply {
            color = Color.parseColor("#B0BEC5") // Grey 300
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        canvas.drawLine(40f, tableY, 555f, tableY, linePaint)

        tableY += 18f
        boldPaint.textSize = 10f
        // Columns
        canvas.drawText("Sr.", 40f, tableY, boldPaint)
        canvas.drawText("Item Name (Cheez ka Naam)", 75f, tableY, boldPaint)
        canvas.drawText("Price (Price)", 320f, tableY, boldPaint)
        canvas.drawText("Qty (Tadad)", 420f, tableY, boldPaint)
        
        val totalHeaderPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        canvas.drawText("Total (Rs.)", rightX, tableY, totalHeaderPaint)

        tableY += 8f
        canvas.drawLine(40f, tableY, 555f, tableY, linePaint)

        // 4. Draw Table Items
        textPaint.textSize = 10f
        val valueRightPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        var itemIndex = 1
        var itemsSubtotal = 0.0

        for (item in itemsList) {
            tableY += 20f
            
            // Draw Item text securely avoiding overflow off page bottom (A4 limit: 842)
            if (tableY > 700f) {
                // Break drawing more items or draw a message. For standard receipts this serves as enough room
                canvas.drawText("... (Baqi items list lambi hai)", 75f, tableY, textPaint)
                break
            }

            canvas.drawText(itemIndex.toString(), 40f, tableY, textPaint)
            
            // Truncate name if it's too long
            val displayName = if (item.name.length > 40) item.name.substring(0, 37) + "..." else item.name
            canvas.drawText(displayName, 75f, tableY, textPaint)
            
            canvas.drawText(String.format(Locale.US, "Rs. %.2f", item.price), 320f, tableY, textPaint)
            canvas.drawText(item.quantity.toString(), 420f, tableY, textPaint)
            canvas.drawText(String.format(Locale.US, "Rs. %.2f", item.total), rightX, tableY, valueRightPaint)

            itemsSubtotal += item.total
            itemIndex++
        }

        // Draw line after catalog items
        tableY += 12f
        canvas.drawLine(40f, tableY, 555f, tableY, linePaint)

        // 5. Invoice Totals and Pricing Panel
        tableY += 22f
        canvas.drawText("Subtotal:", 370f, tableY, textPaint)
        canvas.drawText(String.format(Locale.US, "Rs. %.2f", itemsSubtotal), rightX, tableY, valueRightPaint)

        if (bill.discount > 0) {
            tableY += 18f
            canvas.drawText("Inam/Discount:", 370f, tableY, textPaint)
            canvas.drawText(String.format(Locale.US, "-Rs. %.2f", bill.discount), rightX, tableY, valueRightPaint)
        }

        if (bill.tax > 0) {
            tableY += 18f
            canvas.drawText("Tax:", 370f, tableY, textPaint)
            canvas.drawText(String.format(Locale.US, "+Rs. %.2f", bill.tax), rightX, tableY, valueRightPaint)
        }

        // Net Total Bold Row
        tableY += 24f
        val grandPaint = Paint().apply {
            color = Color.parseColor("#00796B") // Teal 700
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val grandValuePaint = Paint().apply {
            color = Color.parseColor("#00796B") // Teal 700
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }

        canvas.drawText("Grand Total (Kul Raqam):", 340f, tableY, grandPaint)
        
        val grandTotal = itemsSubtotal - bill.discount + bill.tax
        canvas.drawText(String.format(Locale.US, "Rs. %.2f", grandTotal), rightX, tableY, grandValuePaint)

        // 6. Draw Footer Message
        val footerY = 780f
        canvas.drawLine(40f, footerY - 15f, 555f, footerY - 15f, linePaint)

        val footerPaint = Paint().apply {
            color = Color.parseColor("#546E7A") // Slate Grey
            textSize = 10f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("Apke karobar ka shukriya! (Thank you for your business!)", 297f, footerY, footerPaint)
        canvas.drawText("Generated digitally via Asan Bill Maker App", 297f, footerY + 14f, footerPaint)

        // Finish page and save
        pdfDocument.finishPage(page)

        return try {
            val file = File(context.cacheDir, "bill_${bill.id}_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()
            pdfDocument.close()
            file
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    fun sharePdf(context: Context, file: File) {
        val authority = "com.aistudio.billmaker.qxtnzb.fileprovider"
        try {
            val uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bill PDF Share Karein"))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "PDF Share karne me masla pesh aya: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
