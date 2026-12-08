package com.hfremovalsadelaide.invoices.ui.invoices

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hfremovalsadelaide.invoices.R
import com.hfremovalsadelaide.invoices.data.CustomerSummary
import com.hfremovalsadelaide.invoices.data.InvoiceSummary
import com.hfremovalsadelaide.invoices.ui.theme.ErrorContainerTint
import com.hfremovalsadelaide.invoices.ui.theme.ErrorCrimson
import com.hfremovalsadelaide.invoices.ui.theme.ForestActive
import com.hfremovalsadelaide.invoices.ui.theme.ForestCanopy
import com.hfremovalsadelaide.invoices.ui.theme.ForestGreen
import com.hfremovalsadelaide.invoices.ui.theme.GoldAccent
import com.hfremovalsadelaide.invoices.ui.theme.GoldDeep
import com.hfremovalsadelaide.invoices.ui.theme.GoldShimmer
import com.hfremovalsadelaide.invoices.ui.theme.GoldSoftTint
import com.hfremovalsadelaide.invoices.ui.theme.PureWhite
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val QuickAmountPresets = listOf(
    "450" to "$450",
    "850" to "$850",
    "1250" to "$1,250",
    "1850" to "$1,850"
)

/**
 * Streamlined Material 3 quick-billing screen for HF Removals Adelaide featuring
 * Customer Name, Total Amount (AUD), and Invoice Date inputs styled in the
 * Forest Green (#073D2F) and Champagne Gold (#C69B49) brand theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickInvoiceForm(
    formState: CreateInvoiceFormState = CreateInvoiceFormState(),
    availableCustomers: List<CustomerSummary> = emptyList(),
    onSelectCustomer: (CustomerSummary?) -> Unit = {},
    onCustomerNameChanged: (String) -> Unit = {},
    onTotalAmountChanged: (String) -> Unit = {},
    onInvoiceDateChanged: (String) -> Unit = {},
    onIssueImmediatelyChanged: (Boolean) -> Unit = {},
    onResetForm: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onOpenFullInvoiceForm: (() -> Unit)? = null,
    onGoToSignIn: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    var hasAttemptedSubmit by remember { mutableStateOf(false) }
    var customerNameTouched by remember { mutableStateOf(false) }
    var totalAmountTouched by remember { mutableStateOf(false) }
    var invoiceDateTouched by remember { mutableStateOf(false) }

    val validation = remember(formState.customerName, formState.totalAmount, formState.issuedDate) {
        QuickInvoiceValidator.validate(
            customerName = formState.customerName,
            totalAmount = formState.totalAmount,
            invoiceDate = formState.issuedDate
        )
    }

    val customerNameError = formState.customerNameError
        ?: if (hasAttemptedSubmit || customerNameTouched) validation.customerNameError else null
    val totalAmountError = formState.totalAmountError
        ?: if (hasAttemptedSubmit || totalAmountTouched) validation.totalAmountError else null
    val invoiceDateError = formState.issuedDateError
        ?: if (hasAttemptedSubmit || invoiceDateTouched) validation.invoiceDateError else null

    val todayIso = remember { LocalDate.now().toString() }
    val yesterdayIso = remember { LocalDate.now().minusDays(1).toString() }
    val nextWeekIso = remember { LocalDate.now().plusDays(7).toString() }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("quick_invoice_form_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QuickInvoiceTopBar(
                onBackClick = onNavigateBack,
                onResetClick = {
                    hasAttemptedSubmit = false
                    customerNameTouched = false
                    totalAmountTouched = false
                    invoiceDateTouched = false
                    onResetForm()
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                val errorText = formState.submissionError
                    ?: formState.submissionErrorResId?.let { stringResource(id = it) }

                if (!errorText.isNullOrBlank()) {
                    QuickInvoiceErrorBanner(
                        message = errorText,
                        showSignInAction = formState.submissionErrorResId == R.string.create_invoice_auth_needed,
                        onSignInClick = onGoToSignIn
                    )
                } else if (hasAttemptedSubmit && !validation.isValid) {
                    QuickInvoiceErrorBanner(
                        message = stringResource(id = R.string.quick_invoice_validation_summary),
                        showSignInAction = false,
                        onSignInClick = {},
                        testTagValue = "quick_invoice_validation_banner"
                    )
                }

                // Live Branded Invoice Summary Hero Card
                QuickInvoiceHeroPreview(
                    formState = formState,
                    validatedAmount = validation.parsedAmount
                )

                // Primary Material 3 Form Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        // Section Heading with Champagne Gold vertical bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(16.dp)
                                    .background(GoldAccent, shape = RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = stringResource(id = R.string.quick_invoice_section_details).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Optional Quick-Fill Customer Chips
                        if (availableCustomers.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(id = R.string.create_invoice_quick_fill_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    availableCustomers.take(8).forEach { customer ->
                                        val selected = formState.selectedCustomerId == customer.id
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                customerNameTouched = true
                                                onSelectCustomer(if (selected) null else customer)
                                            },
                                            label = {
                                                Text(
                                                    text = customer.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ForestGreen,
                                                selectedLabelColor = PureWhite,
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = MaterialTheme.colorScheme.outline,
                                                selectedBorderColor = GoldAccent
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // 1. Customer Name (Material 3 OutlinedTextField)
                        OutlinedTextField(
                            value = formState.customerName,
                            onValueChange = {
                                customerNameTouched = true
                                onCustomerNameChanged(it)
                            },
                            label = { Text(stringResource(id = R.string.field_customer_name)) },
                            placeholder = { Text(stringResource(id = R.string.field_customer_name_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (customerNameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = if (customerNameError != null) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else null,
                            isError = customerNameError != null,
                            supportingText = customerNameError?.let { errorRes ->
                                {
                                    Text(
                                        text = stringResource(id = errorRes),
                                        modifier = Modifier.testTag("quick_invoice_customer_name_error")
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = quickInvoiceTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_invoice_customer_name")
                        )

                        // 2. Total Amount (Material 3 OutlinedTextField + Quick AUD Presets)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = formState.totalAmount,
                                onValueChange = {
                                    totalAmountTouched = true
                                    onTotalAmountChanged(it)
                                },
                                label = { Text(stringResource(id = R.string.field_total_amount)) },
                                placeholder = { Text(stringResource(id = R.string.field_total_amount_hint)) },
                                prefix = {
                                    Text(
                                        text = "$ ",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (totalAmountError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                },
                                suffix = {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = GoldAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "AUD",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                },
                                isError = totalAmountError != null,
                                supportingText = totalAmountError?.let { errorRes ->
                                    {
                                        Text(
                                            text = stringResource(id = errorRes),
                                            modifier = Modifier.testTag("quick_invoice_total_amount_error")
                                        )
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = quickInvoiceTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_invoice_total_amount")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                QuickAmountPresets.forEach { (rawValue, label) ->
                                    val selected = formState.totalAmount == rawValue
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            totalAmountTouched = true
                                            onTotalAmountChanged(rawValue)
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GoldAccent.copy(alpha = 0.22f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outline,
                                            selectedBorderColor = GoldAccent
                                        )
                                    )
                                }
                            }
                        }

                        // 3. Invoice Date (Material 3 OutlinedTextField + Calendar Picker + Shortcuts)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = formState.issuedDate,
                                onValueChange = {
                                    invoiceDateTouched = true
                                    onInvoiceDateChanged(it)
                                },
                                label = { Text(stringResource(id = R.string.quick_invoice_field_date)) },
                                placeholder = { Text(stringResource(id = R.string.quick_invoice_field_date_hint)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (invoiceDateError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            showDatePicker = true
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("quick_invoice_date_picker_btn")
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = GoldAccent.copy(alpha = 0.18f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CalendarMonth,
                                                    contentDescription = stringResource(id = R.string.quick_invoice_pick_date_description),
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                isError = invoiceDateError != null,
                                supportingText = invoiceDateError?.let { errorRes ->
                                    {
                                        Text(
                                            text = stringResource(id = errorRes),
                                            modifier = Modifier.testTag("quick_invoice_date_error")
                                        )
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = quickInvoiceTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_invoice_date")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                listOf(
                                    "Today" to todayIso,
                                    "Yesterday" to yesterdayIso,
                                    "+7 Days" to nextWeekIso
                                ).forEach { (label, iso) ->
                                    val selected = formState.issuedDate == iso
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            invoiceDateTouched = true
                                            onInvoiceDateChanged(iso)
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ForestGreen,
                                            selectedLabelColor = PureWhite,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outline,
                                            selectedBorderColor = GoldAccent
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Draft vs Issue Mode Selector
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickStatusChoiceTile(
                                title = stringResource(id = R.string.mode_save_draft),
                                selected = !formState.issueImmediately,
                                onClick = { onIssueImmediatelyChanged(false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_invoice_mode_draft")
                            )
                            QuickStatusChoiceTile(
                                title = stringResource(id = R.string.mode_issue_invoice),
                                selected = formState.issueImmediately,
                                onClick = { onIssueImmediatelyChanged(true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_invoice_mode_issue")
                            )
                        }
                    }
                }

                // Primary Action CTA
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        if (validation.isValid) {
                            hasAttemptedSubmit = false
                            onSubmit()
                        } else {
                            hasAttemptedSubmit = true
                        }
                    },
                    enabled = !formState.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreen,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("quick_invoice_submit_btn")
                ) {
                    if (formState.isSubmitting) {
                        CircularProgressIndicator(
                            color = GoldAccent,
                            trackColor = PureWhite.copy(alpha = 0.25f),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.create_invoice_submitting),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                id = if (formState.issueImmediately) {
                                    R.string.quick_invoice_submit_issue
                                } else {
                                    R.string.quick_invoice_submit_draft
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Optional jump to full detailed invoice form
                if (onOpenFullInvoiceForm != null) {
                    TextButton(
                        onClick = onOpenFullInvoiceForm,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .minimumInteractiveComponentSize()
                            .testTag("quick_invoice_open_full_btn")
                    ) {
                        Text(
                            text = stringResource(id = R.string.quick_invoice_open_full_form),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = parseQuickIsoToUtcMillis(formState.issuedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            invoiceDateTouched = true
                            onInvoiceDateChanged(formatQuickUtcMillisToIso(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        text = stringResource(id = R.string.action_ok),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    selectedDayContainerColor = ForestGreen,
                    selectedDayContentColor = PureWhite,
                    todayDateBorderColor = GoldAccent,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    selectedYearContainerColor = ForestGreen,
                    selectedYearContentColor = PureWhite
                )
            )
        }
    }
}

@Composable
private fun QuickInvoiceTopBar(
    onBackClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Surface(
        color = ForestCanopy,
        contentColor = PureWhite,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(ForestCanopy, ForestGreen, ForestActive)))
                    .statusBarsPadding()
                    .height(62.dp)
                    .padding(horizontal = 8.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_invoice_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.nav_back_description),
                        tint = PureWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.quick_invoice_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.quick_invoice_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShimmer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onResetClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_invoice_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.create_invoice_reset),
                        tint = PureWhite.copy(alpha = 0.9f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                GoldAccent.copy(alpha = 0.35f),
                                GoldAccent,
                                GoldAccent.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun QuickInvoiceHeroPreview(
    formState: CreateInvoiceFormState,
    validatedAmount: BigDecimal?
) {
    val displayAmount = InvoiceSummary.formatAud(validatedAmount ?: BigDecimal.ZERO)
    val computedDueDate = remember(formState.issuedDate) {
        runCatching { LocalDate.parse(formState.issuedDate.trim()).plusDays(7).toString() }
            .getOrElse { formState.dueDate }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ForestCanopy,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quick_invoice_preview_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(ForestCanopy, ForestGreen, ForestActive)))
        ) {
            // Subtle Champagne Gold architectural arcs
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = GoldAccent.copy(alpha = 0.14f),
                    radius = size.height * 0.85f,
                    center = Offset(size.width * 0.94f, size.height * 0.12f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = GoldShimmer.copy(alpha = 0.08f),
                    radius = size.height * 0.55f,
                    center = Offset(size.width * 0.94f, size.height * 0.12f)
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(id = R.string.quick_invoice_preview_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShimmer,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (formState.issueImmediately) GoldAccent else PureWhite.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (formState.issueImmediately) GoldShimmer else PureWhite.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = if (formState.issueImmediately) "Issued" else "Draft",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (formState.issueImmediately) ForestCanopy else PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = displayAmount,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider(color = GoldAccent.copy(alpha = 0.3f))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BILL TO",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldShimmer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formState.customerName.ifBlank { "Customer name" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "INVOICE DATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldShimmer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formState.issuedDate.ifBlank { "—" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite
                        )
                        Text(
                            text = "Due $computedDueDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatusChoiceTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ForestGreen else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) GoldAccent else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickInvoiceErrorBanner(
    message: String,
    showSignInAction: Boolean,
    onSignInClick: () -> Unit,
    testTagValue: String = "quick_invoice_error_banner"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ErrorContainerTint,
        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagValue)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = ErrorCrimson,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ErrorCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
            if (showSignInAction) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onSignInClick) {
                    Text(
                        text = stringResource(id = R.string.invoices_go_to_sign_in),
                        color = ForestGreen,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun quickInvoiceTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = GoldAccent,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error
)

private fun parseQuickIsoToUtcMillis(isoDate: String): Long? = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    parser.parse(isoDate.trim())?.time
}.getOrNull()

private fun formatQuickUtcMillisToIso(millis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return formatter.format(Date(millis))
}
