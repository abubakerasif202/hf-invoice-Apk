package com.hfremovalsadelaide.invoices.pdf

import android.content.Context
import android.content.Intent
import android.webkit.CookieManager
import androidx.core.content.FileProvider
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.auth.AuthRepository
import com.hfremovalsadelaide.invoices.offline.EncryptedStore
import com.hfremovalsadelaide.invoices.network.ApiClient
import com.hfremovalsadelaide.invoices.network.ApiResult
import com.hfremovalsadelaide.invoices.security.TrustedOriginPolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.security.MessageDigest
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Downloads authenticated invoice PDFs and CSV exports from the trusted HF Removals origin.
 * Session cookies are read in memory from WebView's CookieManager, sent exclusively over HTTPS
 * to the verified host, and never logged or written to storage.
 */
class AuthenticatedDocumentDownloader(
    private val context: Context,
    private val connectionFactory: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
    private val cookieProvider: (String) -> String? = { CookieManager.getInstance().getCookie(it) },
    private val accountId: () -> String? = EncryptedStore(context).let { store ->
        { AuthRepository.readCachedUser(store)?.id }
    },
    private val principalForCookie: suspend (String) -> ApiResult<String> = ApiClient::principalForDocumentCookie,
    private val requiresJobRevalidation: () -> Boolean = EncryptedStore(context).let { store ->
        { AuthRepository.readCachedUser(store)?.role?.isWorkerOnly != false }
    }
) : DocumentDownloader {

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_DOCUMENT_BYTES = 25 * 1024 * 1024 // 25 MB safety cap
        private const val MAX_CACHED_DOCUMENTS = 25
        private const val CACHE_DIR_NAME = "private-documents"
        private val JOB_ID = Regex("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
        private val cacheLock = Any()
        private var cacheGeneration = 0L
        private val allowedJobsByAccount = mutableMapOf<String, Set<String>>()
        private val PDF_MAGIC_HEADER = byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D) // %PDF-

        private fun revokeAndDelete(context: Context, file: File) {
            // The legacy FileProvider paths were removed. A URI cannot be issued for
            // them after the upgrade, and deleting the local files removes the bytes.
            runCatching {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                context.revokeUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            file.delete()
        }

        private fun accountDirectory(context: Context, accountId: String): File {
            val namespace = MessageDigest.getInstance("SHA-256")
                .digest(accountId.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            return File(File(context.cacheDir, CACHE_DIR_NAME), namespace)
        }

        internal fun clearCachedDocuments(context: Context, departingAccount: String?) = synchronized(cacheLock) {
            cacheGeneration++
            if (!departingAccount.isNullOrBlank()) {
                allowedJobsByAccount.remove(departingAccount)
                val dir = accountDirectory(context, departingAccount)
                dir.walkBottomUp().filter { it.isFile }.forEach { revokeAndDelete(context, it) }
                dir.deleteRecursively()
            }
        }

        internal fun purgeRevokedJobDocuments(context: Context, accountId: String, authorizedJobIds: Set<String>) =
            synchronized(cacheLock) {
                val authorized = authorizedJobIds.map { it.lowercase(Locale.ROOT) }.toSet()
                allowedJobsByAccount[accountId] = authorized
                val dir = accountDirectory(context, accountId)
                val revokedDirectories = dir.listFiles().orEmpty().filter {
                    it.isDirectory && it.name.startsWith("job-") && it.name.removePrefix("job-") !in authorized
                }
                if (revokedDirectories.isNotEmpty()) cacheGeneration++
                revokedDirectories.forEach { revoked ->
                    revoked.walkBottomUp().filter { it.isFile }.forEach { revokeAndDelete(context, it) }
                    revoked.deleteRecursively()
                }
            }
    }

    init {
        synchronized(cacheLock) {
            File(context.cacheDir, "invoices").deleteRecursively()
        }
    }

    override suspend fun download(
        url: String,
        expectedMimeType: String,
        contentDispositionHint: String?,
        openPrintImmediately: Boolean,
        onProgress: (DownloadProgress) -> Unit
    ): DownloadOutcome = coroutineScope {
        val (owner, generation) = synchronized(cacheLock) {
            accountId()?.takeIf { it.isNotBlank() } to cacheGeneration
        }
        if (owner == null) return@coroutineScope DownloadOutcome.AuthRequired
        // Blocking socket reads do not respond to coroutine cancellation by themselves. This
        // watcher disconnects the connection the moment the caller cancels, which unblocks the
        // read immediately instead of waiting for the read timeout.
        val activeConnection = AtomicReference<HttpURLConnection?>(null)
        val watcher = launch(Dispatchers.IO) {
            try {
                awaitCancellation()
            } finally {
                activeConnection.get()?.disconnect()
            }
        }
        try {
            withContext(Dispatchers.IO) {
                fetch(url, expectedMimeType, contentDispositionHint, openPrintImmediately, onProgress, activeConnection, owner, generation)
            }
        } finally {
            watcher.cancel()
        }
    }

    private suspend fun fetch(
        url: String,
        expectedMimeType: String,
        contentDispositionHint: String?,
        openPrintImmediately: Boolean,
        onProgress: (DownloadProgress) -> Unit,
        activeConnection: AtomicReference<HttpURLConnection?>,
        owner: String,
        generation: Long
    ): DownloadOutcome {
        if (!TrustedOriginPolicy.isTrustedOrigin(url)) {
            return DownloadOutcome.Failure(R.string.untrusted_link_blocked)
        }

        val isPdfExpected = expectedMimeType.equals("application/pdf", ignoreCase = true) ||
            TrustedOriginPolicy.isPdfDownloadUrl(android.net.Uri.parse(url))

        var connection: HttpURLConnection? = null
        try {
            val requestUrl = url
            val sessionCookie = synchronized(cacheLock) {
                if (generation != cacheGeneration || owner != accountId()) return DownloadOutcome.AuthRequired
                cookieProvider(requestUrl)
            }
            if (sessionCookie.isNullOrBlank()) return DownloadOutcome.AuthRequired
            // The WebView can change cookies before the native account UI is refreshed.
            // Verify the exact cookie sent to the document endpoint belongs to the cache owner.
            when (val principal = principalForCookie(sessionCookie)) {
                is ApiResult.Success -> if (principal.data != owner) return DownloadOutcome.AuthRequired
                ApiResult.AuthRequired, is ApiResult.Forbidden -> return DownloadOutcome.AuthRequired
                is ApiResult.NetworkError -> return DownloadOutcome.Failure(R.string.download_failed_network)
                is ApiResult.ServerError -> return DownloadOutcome.Failure(R.string.download_failed_generic)
            }
            synchronized(cacheLock) {
                if (generation != cacheGeneration || owner != accountId()) return DownloadOutcome.AuthRequired
            }

            connection = connectionFactory(URL(requestUrl)).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Accept", if (isPdfExpected) "application/pdf" else "*/*")
                setRequestProperty("Cookie", sessionCookie)
            }
            activeConnection.set(connection)
            currentCoroutineContext().ensureActive()

            val statusCode = connection.responseCode
            when (
                val verdict = DownloadResponsePolicy.classify(
                    requestUrl = requestUrl,
                    status = statusCode,
                    location = connection.getHeaderField("Location"),
                    contentType = connection.contentType
                )
            ) {
                DownloadResponsePolicy.Verdict.SessionExpired -> return DownloadOutcome.AuthRequired
                is DownloadResponsePolicy.Verdict.Failed -> return DownloadOutcome.Failure(verdict.reasonResId)
                DownloadResponsePolicy.Verdict.Proceed -> Unit
            }

            val announced = connection.contentLengthLong.takeIf { it >= 0 }
            if (announced != null && announced > MAX_DOCUMENT_BYTES) {
                return DownloadOutcome.Failure(R.string.download_failed_too_large)
            }

            onProgress(DownloadProgress(0L, announced))
            val responseBytes = connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream(announced?.toInt() ?: 32 * 1024)
                var total = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > MAX_DOCUMENT_BYTES) {
                        return DownloadOutcome.Failure(R.string.download_failed_too_large)
                    }
                    out.write(buffer, 0, read)
                    onProgress(DownloadProgress(total, announced))
                }
                out.toByteArray()
            }
            currentCoroutineContext().ensureActive()

            if (responseBytes.isEmpty()) {
                return DownloadOutcome.Failure(R.string.download_failed_generic)
            }

            if (isPdfExpected && !hasPdfMagicHeader(responseBytes)) {
                return DownloadOutcome.Failure(R.string.download_failed_invalid_pdf)
            }

            val headerDisposition = connection.getHeaderField("Content-Disposition")
                ?: contentDispositionHint
            val resolvedMime = when {
                isPdfExpected -> "application/pdf"
                else -> connection.contentType?.substringBefore(';')?.trim()
                    ?.takeIf { it.isNotBlank() } ?: expectedMimeType
            }

            val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val fallbackName = if (isPdfExpected) {
                "HF-Invoice-$timestamp.pdf"
            } else {
                "HF-Invoices-$timestamp.csv"
            }
            val requiredExt = if (isPdfExpected) ".pdf" else ".csv"
            val sanitizedName = TrustedOriginPolicy.extractAndSanitizeFilename(
                contentDisposition = headerDisposition,
                fallbackName = fallbackName,
                requiredExtension = requiredExt
            )

            val pathSegments = android.net.Uri.parse(url).pathSegments
            val jobId = pathSegments.getOrNull(2)?.takeIf {
                pathSegments.take(2) == listOf("api", "jobs") && JOB_ID.matches(it)
            }?.lowercase(Locale.ROOT)
            val downloadContext = currentCoroutineContext()
            val localFile = try {
                synchronized(cacheLock) {
                    downloadContext.ensureActive()
                    if (generation != cacheGeneration || owner != accountId()) return DownloadOutcome.AuthRequired
                    if (jobId != null && allowedJobsByAccount[owner]?.contains(jobId) == false) {
                        return DownloadOutcome.Failure(R.string.download_failed_generic)
                    }
                    val directory = accountDirectory(context, owner)
                    val scopeDirectory = File(directory, if (jobId == null) "other" else "job-$jobId")
                    val copy = writePrivateShareCopy(scopeDirectory, sanitizedName, responseBytes)
                    pruneOldCacheFiles(directory)
                    copy
                }
            } catch (_: IOException) {
                return DownloadOutcome.Failure(R.string.download_failed_storage)
            }
            return DownloadOutcome.Success(
                document = DownloadedDocument(
                    fileName = sanitizedName,
                    mimeType = resolvedMime,
                    localFile = localFile,
                    sizeBytes = responseBytes.size.toLong(),
                    savedToPublicDownloads = false,
                    isPrivate = true
                ),
                openPrintImmediately = openPrintImmediately
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A cancel tears the socket down on purpose; report it as cancellation, not an error.
            currentCoroutineContext().ensureActive()
            return DownloadOutcome.Failure(networkFailureMessage(e))
        } finally {
            connection?.disconnect()
        }
    }

    private fun networkFailureMessage(error: Exception): Int = when (error) {
        is SocketTimeoutException -> R.string.download_failed_timeout
        is UnknownHostException, is ConnectException, is NoRouteToHostException,
        is SSLException -> R.string.download_failed_network
        else -> R.string.download_failed_generic
    }

    override fun listCachedDocuments(): List<DownloadedDocument> = synchronized(cacheLock) {
        val owner = accountId()?.takeIf { it.isNotBlank() } ?: return@synchronized emptyList()
        val root = accountDirectory(context, owner)
        val allowed = if (requiresJobRevalidation()) allowedJobsByAccount[owner].orEmpty() else null
        root.walkTopDown().onEnter { directory ->
            directory.parentFile != root || !directory.name.startsWith("job-") ||
                allowed == null || directory.name.removePrefix("job-") in allowed
        }.filter {
            it.isFile && (it.name.endsWith(".pdf", true) || it.name.endsWith(".csv", true))
        }.sortedByDescending { it.lastModified() }.map { file ->
            DownloadedDocument(
                fileName = file.name,
                mimeType = if (file.name.endsWith(".pdf", true)) "application/pdf" else "text/csv",
                localFile = file,
                sizeBytes = file.length(),
                savedToPublicDownloads = false,
                downloadedAtMillis = file.lastModified(),
                isPrivate = true
            )
        }.toList()
    }

    private fun hasPdfMagicHeader(bytes: ByteArray): Boolean {
        if (bytes.size < PDF_MAGIC_HEADER.size) return false
        for (i in PDF_MAGIC_HEADER.indices) {
            if (bytes[i] != PDF_MAGIC_HEADER[i]) return false
        }
        return true
    }

    private fun writePrivateShareCopy(directory: File, fileName: String, bytes: ByteArray): File {
        // Unique paths keep an earlier explicit share from granting access to a later download.
        val itemDirectory = File(directory, UUID.randomUUID().toString())
        if (!itemDirectory.mkdirs()) throw IOException("Could not create private document directory")
        return try {
            File(itemDirectory, fileName).apply { writeBytes(bytes) }
        } catch (e: IOException) {
            itemDirectory.deleteRecursively()
            throw e
        }
    }

    private fun pruneOldCacheFiles(directory: File) {
        directory.walkTopDown().filter { it.isFile }.sortedByDescending { it.lastModified() }
            .drop(MAX_CACHED_DOCUMENTS).forEach { file ->
                revokeAndDelete(context, file)
                val item = file.parentFile
                if (item?.delete() == true) item.parentFile?.delete()
            }
    }
}
