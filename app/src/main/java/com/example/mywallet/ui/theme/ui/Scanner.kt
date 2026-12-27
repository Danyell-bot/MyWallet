package com.example.mywallet.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** what the scanner could read from a receipt (hadText = it saw some words, even if no total) */
class ScanResult(val total: Double?, val merchant: String?, val hadText: Boolean = true, val error: String? = null)

// 1,250.00  or  150.50  or  150,00
private val DECIMAL = Regex("""(?<![\d.,])(\d{1,3}(?:,\d{3})+|\d+)\s?[.,]\s?(\d{2})(?!\d)""")
// P150  /  PHP 1,250  /  ₱150  (OCR often turns the peso sign into P, R or F)
private val CURRENCY = Regex("""(?<![A-Za-z])(?:₱|PHP|Php|php|P|R|F)\s?(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?(?![\d])""")
private val PLAIN = Regex("""(?<![\d.,])(\d{1,3}(?:,\d{3})+|\d{1,6})(?![\d.,])""")

private fun decimalsIn(line: String): List<Double> =
    DECIMAL.findAll(line).mapNotNull { m -> (m.groupValues[1].replace(",", "") + "." + m.groupValues[2]).toDoubleOrNull() }.toList()

private fun currencyIn(line: String): List<Double> =
    CURRENCY.findAll(line).mapNotNull { m -> (m.groupValues[1].replace(",", "") + (if (m.groupValues[2].isNotEmpty()) "." + m.groupValues[2] else "")).toDoubleOrNull() }.toList()

private fun plainIn(line: String): List<Double> =
    PLAIN.findAll(line).mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }.filter { it in 1.0..999999.0 }.toList()

private val KEYS = listOf("grand total", "total due", "amount due", "balance due", "to pay", "total", "amount", "you paid", "paid", "sent", "payable")
/** these say what the bill came to; the other keys may also be the cash that was handed over */
private val STRONG = listOf("total", "due", "to pay", "payable")
private val SKIP = listOf("tender", "subtotal", "sub total", "vatable", "change", "vat ", "service charge", "charge", "fee", "reference", "ref no", "ref.", "account", "mobile", "number")

/** a bit of text and where it sits on the photo */
internal class Piece(val text: String, val left: Int, val top: Int, val bottom: Int)

/** the reader returns the labels and the prices of a receipt as two separate columns: put each price back on the row of its label */
internal fun rowsOf(pieces: List<Piece>): String {
    val rows = ArrayList<MutableList<Piece>>()
    for (p in pieces.sortedBy { it.top + it.bottom }) {
        val last = rows.lastOrNull()?.last()
        if (last != null && (p.top + p.bottom) / 2 < last.bottom - (last.bottom - last.top) / 4) rows.last().add(p) else rows.add(mutableListOf(p))
    }
    return rows.joinToString("\n") { r -> r.sortedBy { it.left }.joinToString(" ") { it.text } }
}

/** pure text rules: prefer the number on a "total" or "amount" line, otherwise the biggest amount on the receipt */
fun parseReceipt(text: String): ScanResult {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val cands = ArrayList<Double>()
    val strong = ArrayList<Double>()
    lines.forEachIndexed { i, l ->
        val lo = l.lowercase()
        if (KEYS.any { lo.contains(it) } && SKIP.none { lo.contains(it) }) {
            var here = decimalsIn(l) + currencyIn(l)
            if (here.isEmpty()) here = plainIn(l.replace(Regex("(?i)(grand total|total due|amount due|balance due|to pay|total|amount|you paid|paid|sent|payable)"), " "))
            if (here.isEmpty()) lines.getOrNull(i + 1)?.let { n -> here = decimalsIn(n) + currencyIn(n) + (if (n.length < 14) plainIn(n) else emptyList()) }
            (if (STRONG.any { lo.contains(it) }) strong else cands).addAll(here.filter { it > 0.0 })
        }
    }
    val decimals = lines.flatMap { decimalsIn(it) }.filter { it > 0.0 }
    val currency = lines.flatMap { currencyIn(it) }.filter { it > 0.0 }
    val total = when {
        strong.isNotEmpty() -> strong.maxOrNull()
        cands.isNotEmpty() -> cands.maxOrNull()
        decimals.isNotEmpty() -> decimals.maxOrNull()
        currency.isNotEmpty() -> currency.maxOrNull()
        else -> null
    }
    val merchant = lines.firstOrNull { l -> val letters = l.count { it.isLetter() }; letters >= 3 && l.count { it.isDigit() } <= letters / 2 }?.take(28)
    return ScanResult(total, merchant, text.isNotBlank())
}

/** reads the receipt photo on the phone (no internet needed) and reports what it found */
suspend fun scanReceipt(dataUrl: String): ScanResult = withContext(Dispatchers.Default) {
    val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    try {
        val bytes = Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)
        var bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext ScanResult(null, null, false, "picture could not be decoded")
        // small pictures read better when enlarged first
        val shortSide = minOf(bmp.width, bmp.height)
        if (shortSide < 900) bmp = bmp.scaled(1000f / shortSide)
        val text = try { client.read(bmp) } catch (e: Exception) {
            if (e is CancellationException) throw e
            client.read(bmp.scaled(1400f / maxOf(bmp.width, bmp.height)))    // some phones fail on very tall images: once more, smaller
        }
        parseReceipt(text)
    } catch (e: CancellationException) { throw e
    } catch (e: Throwable) { ScanResult(null, null, false, (e.message ?: e.javaClass.simpleName).take(60))
    } finally { client.close() }
}

private fun Bitmap.scaled(k: Float) = Bitmap.createScaledBitmap(this, (width * k).toInt().coerceAtLeast(1), (height * k).toInt().coerceAtLeast(1), true)

private suspend fun TextRecognizer.read(b: Bitmap): String = suspendCancellableCoroutine { c ->
    process(InputImage.fromBitmap(b, 0)).addOnSuccessListener { t ->
        c.resume(rowsOf(t.textBlocks.flatMap { it.lines }.map { l -> l.boundingBox.let { Piece(l.text, it?.left ?: 0, it?.top ?: 0, it?.bottom ?: 0) } }))
    }.addOnFailureListener { c.resumeWithException(it) }
}
