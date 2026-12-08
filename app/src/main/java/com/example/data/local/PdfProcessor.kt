package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ParsedPdfInfo(
    val displayTitle: String,
    val fileName: String,
    val localPdfPath: String,
    val pageCount: Int,
    val thumbnailPath: String?,
    val lessonPlans: List<LessonBlueprint>
)

data class LessonBlueprint(
    val index: Int,
    val title: String,
    val startPage: Int,
    val endPage: Int,
    val topicFocus: String
)

class PdfProcessor(private val context: Context) {

    private val booksDir: File by lazy {
        File(context.filesDir, "uploaded_books").apply { mkdirs() }
    }
    private val thumbsDir: File by lazy {
        File(context.filesDir, "book_thumbnails").apply { mkdirs() }
    }

    suspend fun importPdfFromUri(uri: Uri): ParsedPdfInfo = withContext(Dispatchers.IO) {
        val rawFileName = resolveDisplayName(uri) ?: "study_book_${System.currentTimeMillis()}.pdf"
        val cleanTitle = rawFileName
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifBlank { "My Study Book" }

        val destFile = File(booksDir, "${System.currentTimeMillis()}_${sanitizeFileName(rawFileName)}")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("Could not read selected PDF file.")

        inspectLocalPdf(destFile, cleanTitle, rawFileName)
    }

    suspend fun generateAndImportStarterPdf(): ParsedPdfInfo = withContext(Dispatchers.IO) {
        val fileName = "Forces_and_Motion_Foundations.pdf"
        val destFile = File(booksDir, "${System.currentTimeMillis()}_$fileName")
        val document = PdfDocument()

        val pages = listOf(
            "Chapter 1: Why Things Move" to listOf(
                "Core Idea: Motion is always measured relative to a reference frame.",
                "Speed measures distance over time, while Velocity adds direction.",
                "Think about passing a ball on a field: speed + direction = velocity."
            ),
            "Chapter 1 (Cont.): Acceleration" to listOf(
                "Acceleration occurs whenever velocity changes: speeding up, slowing down, or turning.",
                "Formula: a = (v_final - v_initial) / time.",
                "Even a curved turn at steady speed is acceleration!"
            ),
            "Chapter 2: Newton's First Law (Inertia)" to listOf(
                "An object stays at rest or keeps moving straight unless an unbalanced force acts on it.",
                "More mass means greater inertia — harder to start and harder to stop.",
                "Seatbelts counteract inertia when a car brakes suddenly."
            ),
            "Chapter 2 (Cont.): Force, Mass & F = m * a" to listOf(
                "Net force equals mass multiplied by acceleration (F = m × a).",
                "Double the force -> double the acceleration. Double the mass -> half the acceleration.",
                "Units: 1 Newton = 1 kg·m/s²."
            ),
            "Chapter 3: Action & Reaction Pairs" to listOf(
                "Every force has an equal and opposite reaction force acting on the other object.",
                "Rockets push exhaust downward; exhaust pushes rockets upward.",
                "They never cancel out because they act on two different objects!"
            ),
            "Chapter 4: Work, Kinetic & Potential Energy" to listOf(
                "Work = Force × Distance (when force moves the object in the same direction).",
                "Kinetic Energy = ½mv² (energy of motion). Potential Energy = mgh (stored height energy).",
                "Energy is conserved: it transforms between potential, kinetic, and heat."
            )
        )

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0D4C39")
            textSize = 24f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E2421")
            textSize = 15f
            isAntiAlias = true
        }
        val tagPaint = Paint().apply {
            color = Color.parseColor("#B86B11")
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }

        pages.forEachIndexed { idx, (heading, bullets) ->
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.parseColor("#FFFBF4"))
            canvas.drawText("معلّمي Starter Textbook • Page ${idx + 1}", 48f, 68f, tagPaint)
            canvas.drawText(heading, 48f, 114f, titlePaint)
            var y = 172f
            bullets.forEach { line ->
                canvas.drawText("• $line", 48f, y, bodyPaint)
                y += 42f
            }
            document.finishPage(page)
        }

        FileOutputStream(destFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        inspectLocalPdf(
            file = destFile,
            displayTitle = "Forces & Motion Foundations",
            fileName = fileName,
            customTopics = listOf(
                "Relative Motion, Speed & Velocity",
                "Inertia & Newton's First Law",
                "Force, Mass & Acceleration (F = ma)",
                "Action-Reaction & Energy Conservation"
            )
        )
    }

    private fun inspectLocalPdf(
        file: File,
        displayTitle: String,
        fileName: String,
        customTopics: List<String>? = null
    ): ParsedPdfInfo {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val pageCount = max(1, renderer.pageCount)
                val thumbPath = renderThumbnail(renderer, file.nameWithoutExtension)
                val lessonPlans = buildLessonBlueprints(displayTitle, pageCount, customTopics)
                return ParsedPdfInfo(
                    displayTitle = displayTitle,
                    fileName = fileName,
                    localPdfPath = file.absolutePath,
                    pageCount = pageCount,
                    thumbnailPath = thumbPath,
                    lessonPlans = lessonPlans
                )
            }
        }
    }

    private fun renderThumbnail(renderer: PdfRenderer, baseName: String): String? {
        if (renderer.pageCount <= 0) return null
        val page = renderer.openPage(0)
        return try {
            val width = 360
            val height = max(240, (width * page.height.toFloat() / max(1, page.width)).toInt())
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            val thumbFile = File(thumbsDir, "${baseName}_thumb.png")
            FileOutputStream(thumbFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
            bitmap.recycle()
            thumbFile.absolutePath
        } finally {
            page.close()
        }
    }

    suspend fun renderPageBitmap(localPdfPath: String, pageIndex: Int, targetWidth: Int = 900): Bitmap? =
        withContext(Dispatchers.IO) {
            val file = File(localPdfPath)
            if (!file.exists()) return@withContext null
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val safeIndex = pageIndex.coerceIn(0, max(0, renderer.pageCount - 1))
                        val page = renderer.openPage(safeIndex)
                        try {
                            val height = max(300, (targetWidth * page.height.toFloat() / max(1, page.width)).toInt())
                            val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
                            Canvas(bitmap).drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        } finally {
                            page.close()
                        }
                    }
                }
            }.getOrNull()
        }

    private fun buildLessonBlueprints(
        bookTitle: String,
        pageCount: Int,
        customTopics: List<String>?
    ): List<LessonBlueprint> {
        val lessonCount = when {
            pageCount <= 2 -> 1
            pageCount <= 6 -> 3
            pageCount <= 16 -> 4
            else -> min(6, ceil(pageCount / 4.0).toInt())
        }
        val pagesPerLesson = max(1, ceil(pageCount.toDouble() / lessonCount).toInt())
        return (0 until lessonCount).map { idx ->
            val start = idx * pagesPerLesson + 1
            val end = if (idx == lessonCount - 1) pageCount else min(pageCount, (idx + 1) * pagesPerLesson)
            val safeStart = min(start, pageCount)
            val safeEnd = max(safeStart, end)
            val topic = customTopics?.getOrNull(idx) ?: when (idx) {
                0 -> "Core Foundations of $bookTitle"
                1 -> "Key Mechanisms & Cause-Effect"
                2 -> "Deep Dive & Real-World Patterns"
                3 -> "Problem Solving & Applied Cases"
                4 -> "Connecting Ideas Across Chapters"
                else -> "Synthesis & Mastery Review"
            }
            LessonBlueprint(
                index = idx + 1,
                title = "Lesson ${idx + 1}: $topic",
                startPage = safeStart,
                endPage = safeEnd,
                topicFocus = topic
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
        }
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^A-Za-z0-9._-]"), "_")
    }
}
