package com.rickperuse.reader

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class ReaderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Initialize PDFBox for text extraction
        PDFBoxResourceLoader.init(this)
    }
}
