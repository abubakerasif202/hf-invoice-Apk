package com.hfremovalsadelaide.invoices.pdf

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.ui.WorkspaceViewModel
import com.hfremovalsadelaide.invoices.ui.components.WorkspaceDocumentSheets
import com.hfremovalsadelaide.invoices.ui.theme.HFRemovalsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Signed documents stay private; export is an explicit Share/Open. Uses a synthetic file, never real data. */
@RunWith(AndroidJUnit4::class)
class PrivateDocumentInstrumentedTest {

    @get:Rule
    val compose = createComposeRule()

    private fun document(context: Context): DownloadedDocument {
        val dir = File(context.cacheDir, "private-documents/synthetic").apply { mkdirs() }
        val file = File(dir, "HF-Job-Completion-TEST.pdf").apply { writeBytes("%PDF-1.7\n".toByteArray() + ByteArray(2_000)) }
        return DownloadedDocument(
            fileName = file.name, mimeType = "application/pdf", localFile = file, sizeBytes = file.length(),
            savedToPublicDownloads = false, isPrivate = true
        )
    }

    @Test
    fun privateDocumentIsLabelledPrivateAndNotInSharedStorage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = document(context)
        assertTrue(doc.isPrivate)
        assertFalse(doc.savedToPublicDownloads)
        assertTrue(doc.localFile.absolutePath.startsWith(context.cacheDir.absolutePath))
        assertEquals("Kept private in the app. Use Share to export it.", context.getString(R.string.download_kept_private))
    }

    @Test
    fun shareAndOpenUseAScopedFileProviderGrantNotAFilePath() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = document(context)
        val chooser = PdfActions.buildShareIntent(context, doc)
        // Sharing goes through the system chooser, so the user picks the destination explicitly.
        assertTrue(chooser.action in setOf(Intent.ACTION_CHOOSER, "com.huawei.intent.action.hwCHOOSER"))
        val share = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, share.action)
        assertEquals("application/pdf", share.type)
        val uri = share.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
        assertEquals("content", uri?.scheme)
        assertEquals("${context.packageName}.fileprovider", uri?.authority)
        assertTrue("read access is granted per share", share.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val open = PdfActions.buildOpenIntent(context, doc)
        assertEquals(Intent.ACTION_VIEW, open.action)
        assertTrue(open.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals("content", open.data?.scheme)
    }

    @Test
    fun nativeDownloadOffersOpenAndShareWithoutClassicWorkspace() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val doc = document(app)
        val vm = WorkspaceViewModel(app, object : DocumentDownloader {
            override fun listCachedDocuments() = listOf(doc)
            override suspend fun download(
                url: String,
                expectedMimeType: String,
                contentDispositionHint: String?,
                openPrintImmediately: Boolean,
                onProgress: (DownloadProgress) -> Unit
            ): DownloadOutcome = DownloadOutcome.Success(doc, openPrintImmediately)
        })
        val requestedIntents = mutableListOf<Intent>()
        compose.setContent {
            HFRemovalsTheme {
                val state by vm.uiState.collectAsState()
                WorkspaceDocumentSheets(
                    state = state,
                    onDismissActive = vm::dismissActiveDocument,
                    onDismissSaved = vm::dismissSavedDocumentsSheet,
                    onOpen = { requestedIntents += PdfActions.buildOpenIntent(app, it) },
                    onShare = { requestedIntents += PdfActions.buildShareIntent(app, it) },
                    onPrint = {}
                )
            }
        }

        fun download() = compose.runOnIdle {
            vm.downloadAuthenticatedDocument("https://testing.invalid/document.pdf", "application/pdf")
        }

        download()
        compose.onNodeWithTag("document_ready_sheet").assertIsDisplayed()
        compose.onNodeWithTag("sheet_open_pdf_button").performClick()
        assertEquals(Intent.ACTION_VIEW, requestedIntents.single().action)
        assertEquals("content", requestedIntents.single().data?.scheme)

        download()
        compose.onNodeWithTag("sheet_share_pdf_button").performClick()
        val share = requestedIntents.last().getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals(Intent.ACTION_SEND, share?.action)
        assertTrue(share!!.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)

        compose.runOnIdle { vm.openSavedDocumentsSheet() }
        compose.onNodeWithTag("saved_documents_sheet").assertIsDisplayed()
    }
}
