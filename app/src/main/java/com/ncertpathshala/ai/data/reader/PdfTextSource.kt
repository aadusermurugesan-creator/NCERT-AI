package com.ncertpathshala.ai.data.reader

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Reads the text of a PDF that the student picked. The file stays on the phone.
 * Scanned pages hold pictures only, so their text comes back empty.
 */
class PdfTextSource @Inject constructor(@ApplicationContext private val context: Context) {
    suspend fun pages(uri: Uri): List<String> = withContext(Dispatchers.IO) {
        PDFBoxResourceLoader.init(context)
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open file")
        input.use { stream ->
            // Temporary files keep large books out of memory.
            PDDocument.load(stream, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                val stripper = PDFTextStripper()
                (1..document.numberOfPages).map { page ->
                    ensureActive()
                    stripper.startPage = page
                    stripper.endPage = page
                    stripper.getText(document)
                }
            }
        }
    }
}
