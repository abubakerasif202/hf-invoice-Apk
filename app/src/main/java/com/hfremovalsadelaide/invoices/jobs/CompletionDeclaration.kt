package com.hfremovalsadelaide.invoices.jobs

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Authoritative legal declaration HF-COMPLETION-V1.
 * Must match backend lib/jobs/completion-declaration.ts verbatim (UTF-8, LF line endings).
 */
object CompletionDeclaration {
    const val VERSION: String = "HF-COMPLETION-V1"
    const val EXPECTED_SHA256: String = "29ff5714f6608fa2f6caa26d4d66fdb2a1b3665f05b9decfdd49e63aa93921ec"

    val TEXT: String = listOf(
        "CUSTOMER COMPLETION, HANDOVER AND PAYMENT ACKNOWLEDGEMENT",
        "",
        "1. Completion of services",
        "",
        "I acknowledge that the moving services described in this completion record have been performed to the extent stated in this document, subject to any incomplete services, disagreements or exceptions recorded below.",
        "",
        "2. Inspection and condition of belongings",
        "",
        "I confirm that I have been offered a reasonable opportunity to inspect my belongings and the relevant property at handover.",
        "",
        "Any visible damage, missing items, incomplete services or concerns identified during the inspection have been recorded in this completion document.",
        "",
        "Where I have indicated that no visible damage or concerns were reported, this reflects my observations at the time of handover.",
        "",
        "This acknowledgement does not establish the absence of damage that could not reasonably be identified during the inspection.",
        "",
        "3. Handover and subsequent handling",
        "",
        "The belongings identified as delivered have been handed over to me or my authorised representative at the recorded delivery location.",
        "",
        "HF Removals Adelaide is not responsible for loss or damage to the extent that it is established to have resulted from subsequent handling, relocation, storage, use, third-party conduct or other events occurring after handover that are not attributable to a breach of its obligations.",
        "",
        "4. Final charges and payment",
        "",
        "I acknowledge that the final itemised charges have been presented to me for review, including applicable GST, additional services, previous payments, payments received and any outstanding balance.",
        "",
        "Any disputed charges or payment disagreements have been recorded in this document.",
        "",
        "My signature does not confirm receipt of funds that have not actually been received or verified.",
        "",
        "5. Subsequent complaints and claims",
        "",
        "I understand that this completion record, together with relevant photographs, inventory records, condition reports, payment records and the existing service agreement, may be considered when assessing any subsequent complaint or claim.",
        "",
        "I am encouraged to notify HF Removals Adelaide promptly if I discover any concerns following handover so that the matter can be properly investigated.",
        "",
        "A signed completion record does not automatically prevent a legitimate complaint, refund request or claim.",
        "",
        "6. Consumer rights",
        "",
        "Nothing in this declaration excludes, restricts or modifies any consumer guarantee, right, remedy or liability that cannot lawfully be excluded, restricted or modified under Australian Consumer Law or any other applicable legislation.",
        "",
        "7. Electronic acknowledgement",
        "",
        "I consent to completing and signing this record electronically.",
        "",
        "I confirm that I have been provided an opportunity to read the declaration, review the recorded information, raise concerns and request corrections before signing.",
        "",
        "My electronic signature acknowledges the information attributed to me in this completion record, subject to any recorded exceptions.",
        "",
        "END OF CUSTOMER DECLARATION"
    ).joinToString("\n")

    val SHA256: String by lazy {
        val digest = MessageDigest.getInstance("SHA-256").digest(TEXT.toByteArray(StandardCharsets.UTF_8))
        digest.joinToString("") { "%02x".format(it) }
    }
}
