package com.hfremovalsadelaide.invoices

import android.Manifest
import android.content.pm.PackageManager
import com.hfremovalsadelaide.invoices.data.InvoiceApiRepository
import com.hfremovalsadelaide.invoices.data.InvoiceRepositoryResult
import com.hfremovalsadelaide.invoices.data.PreviewDemoRepository
import com.hfremovalsadelaide.invoices.network.ApiClient
import com.hfremovalsadelaide.invoices.network.ApiResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PreviewIsolationTest {
    @Test
    fun previewIsOnlyAvailableInTheOfflineQaPackage() {
        val app = RuntimeEnvironment.getApplication()
        if (BuildConfig.BUILD_TYPE != "qa") {
            assertFalse(PreviewDemoRepository.isAvailable)
            return
        }

        assertTrue(PreviewDemoRepository.isAvailable)
        assertEquals("com.hfremovalsadelaide.invoices.qa", app.packageName)
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        assertFalse(info.requestedPermissions.orEmpty().contains(Manifest.permission.INTERNET))
    }

    @Test
    fun qaProductionTransportsRejectRequests() = runTest {
        if (BuildConfig.BUILD_TYPE != "qa") return@runTest
        assertEquals(ApiResult.AuthRequired, ApiClient.get("/api/auth/me") { error("Unexpected response") })
        assertEquals(InvoiceRepositoryResult.AuthRequired, InvoiceApiRepository().fetchInvoices())
    }
}
