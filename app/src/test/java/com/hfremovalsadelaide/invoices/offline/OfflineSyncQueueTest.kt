package com.hfremovalsadelaide.invoices.offline

import com.hfremovalsadelaide.invoices.auth.AuthRepository
import com.hfremovalsadelaide.invoices.auth.SessionUser
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.network.ApiResult
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OfflineSyncQueueTest {

    private val xorCipher = object : CipherBox {
        override fun encrypt(plainText: String): ByteArray =
            plainText.toByteArray(Charsets.UTF_8).map { (it.toInt() xor 0x5A).toByte() }.toByteArray()

        override fun decrypt(cipherBlob: ByteArray): String? =
            String(cipherBlob.map { (it.toInt() xor 0x5A).toByte() }.toByteArray(), Charsets.UTF_8)
    }

    @Test
    fun `encrypted store never stores plaintext and wipes cleanly on clearAll`() {
        val ctx = RuntimeEnvironment.getApplication()
        val store = EncryptedStore(ctx, xorCipher)
        store.writeText("secret_item", "Sensitive Address 123")
        val rawFiles = ctx.filesDir.resolve("hf_secure_cache").listFiles().orEmpty()
        assertTrue(rawFiles.isNotEmpty())
        val onDisk = rawFiles.first { it.name.contains("secret_item") }.readText()
        assertNotEquals("Sensitive Address 123", onDisk)
        assertEquals("Sensitive Address 123", store.readText("secret_item"))

        store.clearAll()
        assertNull(store.readText("secret_item"))
    }

    @Test
    fun `offline queue only supports field operations and never financial issuance`() {
        val names = OfflineOpKind.entries.map { it.serverKind }.toSet()
        // Field & completion handover operations are allowed offline; invoice issuance and payment posting are strictly excluded.
        assertEquals(
            setOf(
                "job_time_action",
                "condition_report",
                "inventory_scan",
                "job_photo",
                "stop_event",
                "completion_witness",
                "completion_handover"
            ),
            names
        )
    }

    @Test
    fun `flush removes applied or deduped items and preserves conflicts for resolution`() = runTest {
        val ctx = RuntimeEnvironment.getApplication()
        val store = EncryptedStore(ctx, xorCipher).apply { clearAll() }
        var capturedPayload: JSONObject? = null
        val queue = OfflineSyncQueue(store) { body ->
            capturedPayload = body
            val ops = body.getJSONArray("operations")
            val results = JSONArray()
            for (i in 0 until ops.length()) {
                val key = ops.getJSONObject(i).getString("idempotencyKey")
                val status = when (i) {
                    0 -> "applied"
                    1 -> "deduped"
                    else -> "conflict"
                }
                results.put(
                    JSONObject()
                        .put("idempotencyKey", key)
                        .put("status", status)
                        .put("error", if (status == "conflict") "Newer server timestamp" else "")
                )
            }
            ApiResult.Success(JSONObject().put("results", results))
        }
        queue.bindAccount("admin")

        val op1 = queue.enqueue(OfflineOpKind.JOB_TIME_ACTION, "11111111-1111-4111-8111-111111111111", "Start", JSONObject().put("action", "start"), "2026-11-25T00:00:00Z")
        val op2 = queue.enqueue(OfflineOpKind.INVENTORY_SCAN, "11111111-1111-4111-8111-111111111111", "Scan", JSONObject().put("barcode", "BX1").put("status", "loaded"))
        val op3 = queue.enqueue(OfflineOpKind.JOB_TIME_ACTION, "11111111-1111-4111-8111-111111111111", "Finish", JSONObject().put("action", "finish"), "2026-11-25T00:00:00Z")
        assertEquals(3, queue.pendingCount)

        val res = queue.flush()
        assertTrue(res is ApiResult.Success)
        val summary = (res as ApiResult.Success).data
        assertEquals(1, summary.applied)
        assertEquals(1, summary.deduped)
        assertEquals(1, summary.conflicts)
        assertEquals(1, summary.remaining)
        assertEquals(0, queue.pendingCount)
        assertEquals(1, queue.conflictCount)
        assertEquals(op3.idempotencyKey, queue.operations.value.single().idempotencyKey)
        assertNotNullId(op1.idempotencyKey, op2.idempotencyKey, capturedPayload)
        assertEquals("admin", capturedPayload?.getString("principalId"))

        queue.bindAccount("other-account")
        assertTrue(queue.operations.value.isEmpty())
        queue.bindAccount("admin")
        assertEquals(op3.idempotencyKey, queue.operations.value.single().idempotencyKey)

        queue.dismiss(op3.idempotencyKey)
        assertEquals(0, queue.operations.value.size)
    }

    @Test
    fun `logout removes departing account data and retains another encrypted queue`() {
        val store = EncryptedStore(RuntimeEnvironment.getApplication(), xorCipher).apply { clearAll() }
        val queue = OfflineSyncQueue(store)
        var departed: String? = null
        val auth = AuthRepository(store, queue) { departed = it }
        queue.bindAccount("worker-b")
        val saved = queue.enqueue(OfflineOpKind.INVENTORY_SCAN, "job-b", "Scan", JSONObject())
        queue.bindAccount("worker-a")
        queue.enqueue(OfflineOpKind.INVENTORY_SCAN, "job-a", "Scan", JSONObject())
        store.writeText("session_user", SessionUser("worker-a", "A", "", UserRole.MOVER, false, emptySet()).toJson().toString())
        store.writeText(AuthRepository.snapshotKey("worker-a"), "synthetic snapshot")

        auth.clearLocalSession(explicitLogout = true)

        assertEquals("worker-a", departed)
        assertNull(auth.cachedUser())
        assertNull(store.readText(AuthRepository.snapshotKey("worker-a")))
        assertTrue(queue.operations.value.isEmpty())
        queue.bindAccount("worker-a")
        assertTrue(queue.operations.value.isEmpty())
        queue.bindAccount("worker-b")
        assertEquals(saved.idempotencyKey, queue.operations.value.single().idempotencyKey)
    }

    @Test
    fun `server revocation purges pending and previously failed payloads for that job only`() = runTest {
        val store = EncryptedStore(RuntimeEnvironment.getApplication(), xorCipher).apply { clearAll() }
        var revoked = false
        val queue = OfflineSyncQueue(store) { body ->
            val results = JSONArray()
            val operations = body.getJSONArray("operations")
            for (idx in 0 until operations.length()) {
                val op = operations.getJSONObject(idx)
                if (op.getString("jobId") != "revoked-job") continue
                results.put(JSONObject().put("idempotencyKey", op.getString("idempotencyKey"))
                    .put("status", if (revoked || idx != 0) "rejected" else "conflict")
                    .put("code", if (revoked) "assignment_revoked" else "")
                )
            }
            ApiResult.Success(JSONObject().put("results", results))
        }
        queue.bindAccount("worker")
        val payload = JSONObject().put("photoData", "synthetic sensitive bytes")
        queue.enqueue(OfflineOpKind.JOB_PHOTO, "revoked-job", "Conflict", payload)
        queue.enqueue(OfflineOpKind.JOB_PHOTO, "revoked-job", "Rejected", payload)
        queue.flush()
        assertEquals(setOf(QueueOpStatus.CONFLICT, QueueOpStatus.REJECTED), queue.operations.value.map { it.status }.toSet())

        revoked = true
        queue.enqueue(OfflineOpKind.JOB_PHOTO, "revoked-job", "Pending", payload)
        val other = queue.enqueue(OfflineOpKind.JOB_PHOTO, "other-job", "Other", JSONObject())
        val result = queue.flush() as ApiResult.Success
        assertEquals(3, result.data.rejected)
        assertEquals(1, result.data.remaining)
        assertEquals(other.idempotencyKey, queue.operations.value.single().idempotencyKey)
        assertTrue("synthetic sensitive bytes" !in store.readText("offline_queue_worker").orEmpty())
    }

    @Test
    fun `stale assignment epoch removes only the previous grant and preserves current grant work`() = runTest {
        val store = EncryptedStore(RuntimeEnvironment.getApplication(), xorCipher).apply { clearAll() }
        val queue = OfflineSyncQueue(store) { body ->
            val op = body.getJSONArray("operations").getJSONObject(0)
            val result = JSONObject().put("idempotencyKey", op.getString("idempotencyKey"))
                .put("status", "rejected").put("code", "assignment_epoch_stale")
            ApiResult.Success(JSONObject().put("results", JSONArray().put(result)))
        }
        queue.bindAccount("worker")
        queue.enqueue(OfflineOpKind.INVENTORY_SCAN, "job", "Old scan", JSONObject(), assignmentEpoch = "old")
        val current = queue.enqueue(OfflineOpKind.INVENTORY_SCAN, "job", "New scan", JSONObject(), assignmentEpoch = "current")
        queue.flush()
        assertEquals(current.idempotencyKey, queue.operations.value.single().idempotencyKey)
    }

    @Test
    fun `the original assignment epoch survives persistence and is sent on replay`() = runTest {
        val store = EncryptedStore(RuntimeEnvironment.getApplication(), xorCipher).apply { clearAll() }
        val queue = OfflineSyncQueue(store)
        queue.bindAccount("worker")
        queue.enqueue(OfflineOpKind.JOB_TIME_ACTION, "job", "Start", JSONObject().put("action", "start"), assignmentEpoch = "grant-1")

        var replayedEpoch: String? = null
        val reloaded = OfflineSyncQueue(store) { body ->
            val operation = body.getJSONArray("operations").getJSONObject(0)
            replayedEpoch = operation.getString("assignmentEpoch")
            ApiResult.Success(JSONObject().put("results", JSONArray()))
        }
        reloaded.bindAccount("worker")
        assertEquals("grant-1", reloaded.operations.value.single().assignmentEpoch)
        reloaded.flush()
        assertEquals("grant-1", replayedEpoch)
    }

    private fun assertNotNullId(k1: String, k2: String, payload: JSONObject?) {
        assertNotEquals(k1, k2)
        assertEquals(3, payload?.getJSONArray("operations")?.length())
    }
}
