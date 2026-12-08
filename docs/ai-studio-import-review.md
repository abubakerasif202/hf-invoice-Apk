# HF Removals — Google AI Studio source comparison

## Provenance

- Archive: SHA-256 `D72BEA982E9D471A35868789A62BF2AFC950E3BA416A7BFA737ABD9CCD9D4983`; 171 files, 119 Kotlin files. Extracted into a sibling review directory, not the original checkout.
- Compared raw archive file Git blob IDs against every local revision reachable from local refs. Five revisions tied for the highest exact-match score: `b7b9976`, `13fd0a3`, `3c896e5`, `e6ec6a34`, and `fa57a767` (150 identical, 17 changed, 4 new in the archive). No unique exact parent is supported by this evidence.
- Remote main was verified at `b7b9976`. Integration branch starts at `54a7a51` (v2.7.0/code 12), a descendant retaining completed-job charge review and invoice draft behavior. Archive v2.6.0/code 11 is not a release candidate.
- No GitHub latest release was returned by the Releases API. Historical v2.6.0/code 11 device evidence is not a current deployed version check. Do not allocate a release version without reconciling the distribution inventory.

## Archive files differing from verified remote main

- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/MainAppShell.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/auth/AuthScreens.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/components/DocumentSheets.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/components/SettingsSheet.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/customers/CustomersScreen.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/dashboard/DashboardScreen.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/invoices/InvoiceListScreen.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/invoices/InvoicesViewModel.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/invoices/QuickInvoiceForm.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/invoices/QuickInvoiceValidator.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/jobs/JobConditionSheet.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/jobs/JobInventorySheet.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/jobs/JobsScreen.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/more/MoreScreens.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/more/OperationsScreens.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/theme/Color.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/ui/validation/FormValidators.kt`
- `app/src/main/java/com/hfremovalsadelaide/invoices/webview/InvoiceWebViewHost.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/test/java/com/hfremovalsadelaide/invoices/Phase2ErpVerificationTest.kt`
- `app/src/test/java/com/hfremovalsadelaide/invoices/ui/invoices/QuickInvoiceValidationTest.kt`

## Integration decisions

- Ported the archive palette, retained functional Compose screens and existing routes. Did not import wholesale auth, dashboard, booking, or workspace rewrites before runtime validation.
- Adapted shared decimal parsing rather than adopting the exported implementation. Validate grammar before removing separators and preserve original field input until validation. Keep exact BigDecimal; payment retains the existing plain-decimal and 14-integer-digit rules. No new 15-minute or 14-day booking limits, global cap, tax rules, or server payload changes.
- Existing v2.7 demo invoice supports synthetic draft, payment, and mark-paid operations. Hardening limits preview to the offline QA package and denies QA production API paths before ambient cookies. QA shell detaches the jobs queue, quote draft store, legacy WebView and reminder startup. Added transition checks and suppression of private workspace events during preview. End-to-end isolation still requires emulator and negative-path proof.
- Removed the Gemini capability flag. No runtime use of the flag was found in tracked application source. Did not replace the Gradle wrapper, dependency catalog, signing, package IDs, QA suffix, preflight or CI.
- Backend worktrees contain v2.7–v3.0 source, including migrations 021–025 and customer portal/accounting/automation, but the linked Git directory is missing. No backend changes applied. The existing v2.7 cross-session draft retry gap still requires a backend save request-ID contract.

## Validation

Windows Temurin JDK 21.0.13+9. Baseline red run: 266 tests, 1 failure, reproducing `1,2,3` becoming `123`. Do not count the archive's 221 reported tests as independent proof. Candidate build, isolated emulator instrumentation, screenshots, GitHub CI and production-release verification are separate gates.

### GitHub baseline (not candidate CI)

- Main `b7b9976`: build run `46654332619` succeeded.
- v2.7 draft PR #17 at `54a7a51`: build run `46893231675` succeeded. This does not validate the import changes.
- Baseline RED invocation overlapped working-tree preparation during lint's analysis phase; that lint failure is not a clean baseline measurement. The candidate invocation ran against a stable source snapshot with one Gradle worker.

### Candidate local results

- `testQaUnitTest`: 269 passed, 0 failed/errors/skipped. Includes strict parsing through quick-invoice submission, monetary and GST regression coverage, QA manifest and production transport negative checks, and the Robolectric startup/navigation journey. The previous test expecting silent truncation was updated to assert rejection and accept a corrected amount.
- `lintQa`: passed on the final source and test bytes; toolchain warnings remain.
- `assembleQa` and `assembleQaAndroidTest`: passed. AAPT verified application `com.hfremovalsadelaide.invoices.qa` (2.7.0/code 12, no INTERNET) and test package `com.hfremovalsadelaide.invoices.qa.test` targeting only the QA application.
- First isolated `hf_test` run: 48 tests, 9 failures. Eight Jobs checks could not find the fixed 24 November fixture because the rolling agenda cutoff had advanced; one narrow dashboard assertion matched a role fragment as though it were the entire date-bearing subtitle. Updated test setup and assertions rather than changing production filtering or dropping checks.
- Extracted 27 emulator screenshots across nine synthetic operations states (light, dark, and 320 dp narrow), under the sibling artifacts directory. Spot-checked the dark enquiry inbox and the narrow light subcontractor assignment view. This is not visual coverage of every native screen.
- Archive toolchain and CI files matched the v2.7 baseline byte-for-byte: root build/settings/properties, version catalog, Gradle wrapper files, Android CI workflow, and the QA manifest. The actual toolchain stays AGP 9.1.1, Gradle 9.3.1, Kotlin 2.4.21; the archive app module was code 11 and was not imported.
- Ten tracked v2.7 files are absent from the archive, including the charge-review domain, draft service, screen, and their regression tests. All ten were retained.
- First instrumentation rerun after fixing fixture dates and subtitle selector: 47/48 passed. The remaining draft-invoice test saved the expected single synthetic draft but timed out waiting for the server total before scrolling to its lazy item. The test now waits for authoritative totals in the view model, then scrolls and asserts the visible total; no draft production logic changed.
- Final isolated `hf_test` run: **48/48 passed** (94.6 seconds). The same verification invocation passed 269 JVM/Robolectric tests, lint, and both QA assemblies. Final instrumentation transcript and rendered screen captures are in the sibling artifacts directory. No physical device was used.
- Captured the installed QA app's actual signed-out entry and synthetic dashboard after dismissing an emulator System UI ANR. The rendered synthetic dashboard still showed zero collection rate next to nonzero sample payments and low-contrast status icons on ivory. These were not represented as fixed; the broader dashboard import and visual QA remain open.
- Release check: this project exposes QA unit tests only, so `testReleaseUnitTest` is unavailable. `compileReleaseKotlin` succeeded; `javap` showed the release `PreviewDemoRepository.isAvailable()` returns constant false. This is release artifact-level code evidence, not a signed production APK, live sign-in, or deployed release check.
