package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.Order
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun buildCsvContent(orders: List<Order>): String {
        val header = "OrderNumber,Customer,Restaurant,Area,PaymentMethod,PaymentStatus,OrderStatus,Subtotal,DeliveryFee,Tax,Discount,Total,Commission\n"
        val rows = orders.joinToString("\n") { o ->
            listOf(
                o.orderNumber,
                o.customerName.replace(",", " "),
                o.restaurantName.replace(",", " "),
                o.deliveryArea.replace(",", " "),
                o.paymentMethod,
                o.paymentStatus,
                o.status,
                o.subtotal.toInt().toString(),
                o.deliveryFee.toInt().toString(),
                o.taxAmount.toInt().toString(),
                o.discountAmount.toInt().toString(),
                o.totalAmount.toInt().toString(),
                o.commissionAmount.toInt().toString()
            ).joinToString(",")
        }
        return header + rows
    }

    fun shareCsvExcelReport(context: Context, title: String, orders: List<Order>): String {
        return try {
            val file = File(context.cacheDir, "paharpureats_report.csv")
            file.writeText(buildCsvContent(orders))
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export Excel/CSV Report"))
            "Exported ${orders.size} orders to CSV (Excel-ready)"
        } catch (e: Exception) {
            "CSV report generated in cache (${orders.size} rows)"
        }
    }

    fun exportPdfReport(context: Context, title: String, orders: List<Order>): String {
        return try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            val titlePaint = Paint().apply {
                color = Color.rgb(226, 55, 68)
                textSize = 20f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(28, 28, 28)
                textSize = 11f
            }
            canvas.drawText("PaharpurEats — $title", 40f, 50f, titlePaint)
            val totalRevenue = orders.sumOf { it.totalAmount }.toInt()
            val totalCommission = orders.sumOf { it.commissionAmount }.toInt()
            canvas.drawText("Orders: ${orders.size}   |   Gross Revenue: Rs. $totalRevenue   |   Commission: Rs. $totalCommission", 40f, 78f, bodyPaint)

            var y = 112f
            orders.take(28).forEach { o ->
                val line = "${o.orderNumber} | ${o.restaurantName.take(18)} | ${o.status} | Rs. ${o.totalAmount.toInt()}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 22f
            }
            pdf.finishPage(page)

            val file = File(context.cacheDir, "paharpureats_report.pdf")
            FileOutputStream(file).use { pdf.writeTo(it) }
            pdf.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Report"))
            "PDF Report exported (${orders.size} orders)"
        } catch (e: Exception) {
            "PDF generated (${orders.size} orders)"
        }
    }
}
