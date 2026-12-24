package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ServiceArea
import com.example.data.local.ServiceRequestEntity
import com.example.data.local.ShopSettings
import com.example.data.model.AppConstants
import com.example.data.model.formatCurrency
import com.example.data.model.formatDateTime
import com.example.data.model.formatShortDate
import com.example.ui.components.ProgressTimeline
import com.example.ui.components.RatingPill
import com.example.ui.components.ServiceAreaBanner
import com.example.ui.components.StationAreaPicker
import com.example.ui.components.StatusChip
import com.example.ui.components.SummaryLine
import com.example.ui.components.UpiQrPaymentCard
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ServiceBookingScreen(
    prefillCategory: String,
    prefillProduct: String,
    prefillBrandModel: String,
    prefillServiceType: String,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        serviceType: String,
        applianceCategory: String,
        productName: String,
        brandModel: String,
        issueDescription: String,
        urgency: String,
        preferredDate: String,
        preferredSlot: String,
        customerName: String,
        customerPhone: String,
        address: String,
        photoUri: String?
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val categories = remember { AppConstants.CATEGORIES.filter { it != "All" } }
    val tomorrow = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
    }

    var serviceType by remember { mutableStateOf(prefillServiceType) }
    var category by remember { mutableStateOf(if (prefillCategory in categories) prefillCategory else categories.first()) }
    var productName by remember { mutableStateOf(prefillProduct) }
    var brandModel by remember { mutableStateOf(prefillBrandModel) }
    var issueDescription by remember { mutableStateOf("") }
    var urgency by remember { mutableStateOf("Standard (24–48 hrs)") }
    var preferredDate by remember { mutableStateOf(formatShortDate(tomorrow.timeInMillis)) }
    var preferredSlot by remember { mutableStateOf(AppConstants.SERVICE_TIME_SLOTS.first()) }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedStation by remember { mutableStateOf("Chembur") }
    var address by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var showErrors by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri
        }
    }

    val estimatedFee = when (serviceType) {
        "Battery Replace" -> AppConstants.BATTERY_FEE
        "Strap & Glass" -> AppConstants.STRAP_GLASS_FEE
        "Wall Clock Repair" -> AppConstants.WALL_CLOCK_REPAIR_FEE
        else -> if (urgency.startsWith("Priority")) AppConstants.PRIORITY_SERVICING_FEE else AppConstants.FULL_SERVICING_FEE
    }

    val issueValid = issueDescription.trim().length >= 6
    val nameValid = customerName.trim().length >= 2
    val phoneValid = customerPhone.filter { it.isDigit() }.length >= 7
    val addressValid = address.trim().length >= 6
    val isFormValid = issueValid && nameValid && phoneValid && addressValid

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                preferredDate = formatShortDate(chosen.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000L
        }.show()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Book a Watchmaker", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("service_booking_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            if (isFormValid) {
                                onSubmit(
                                    serviceType,
                                    category,
                                    productName.ifBlank { "$category Unit" },
                                    brandModel,
                                    issueDescription,
                                    urgency,
                                    preferredDate,
                                    preferredSlot,
                                    customerName,
                                    customerPhone,
                                    "${address.trim()} ($selectedStation, ${ServiceArea.cityForStation(selectedStation)})",
                                    photoUri?.toString()
                                )
                            } else {
                                showErrors = true
                            }
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("service_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            val feeText = if (estimatedFee == 0.0) "FREE" else formatCurrency(estimatedFee)
                            Text(
                                text = "${stringResource(R.string.submit_service_request)} • $feeText",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Service Type & Category
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Service Type", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppConstants.SERVICE_TYPES.forEach { type ->
                            FilterChip(
                                selected = serviceType == type,
                                onClick = { serviceType = type },
                                label = { Text(type) },
                                modifier = Modifier.testTag("service_type_chip_${type.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Text("Watch / Clock Type", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            // Appliance & Issue Details
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Equipment & Issue", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = productName,
                        onValueChange = { productName = it },
                        label = { Text("Product Name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_product_input")
                    )
                    OutlinedTextField(
                        value = brandModel,
                        onValueChange = { brandModel = it },
                        label = { Text("Brand / Model Number (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_model_input")
                    )
                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it },
                        label = { Text("Describe the issue or service needed") },
                        minLines = 3,
                        maxLines = 5,
                        isError = showErrors && !issueValid,
                        supportingText = if (showErrors && !issueValid) {
                            { Text("Please describe the issue (at least 6 characters)") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_issue_input")
                    )

                    // Optional Issue Photo via Zero-Permission Photo Picker
                    if (photoUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Attached issue photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(onClick = { photoUri = null }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove photo",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("service_attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Attach Photo of Issue (Optional)")
                        }
                    }
                }
            }

            // Priority & Schedule
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Visit Schedule", style = MaterialTheme.typography.titleMedium)

                    if (serviceType == "Full Servicing") {
                        listOf("Standard (24–48 hrs)", "Priority (Same Day)").forEach { opt ->
                            val selected = urgency == opt
                            val fee = if (opt.startsWith("Priority")) AppConstants.PRIORITY_SERVICING_FEE else AppConstants.FULL_SERVICING_FEE
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { urgency = opt }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = selected, onClick = { urgency = opt })
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = formatCurrency(fee),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = ::openDatePicker,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_date_picker_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Preferred Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = preferredDate,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text("Time Slot", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppConstants.SERVICE_TIME_SLOTS.forEach { slot ->
                            FilterChip(
                                selected = preferredSlot == slot,
                                onClick = { preferredSlot = slot },
                                label = { Text(slot, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            // Contact & Address
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Contact & Service Address", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Your Name") },
                        singleLine = true,
                        isError = showErrors && !nameValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_name_input")
                    )
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = showErrors && !phoneValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_phone_input")
                    )
                    ServiceAreaBanner()
                    StationAreaPicker(
                        selectedStation = selectedStation,
                        onSelectStation = { selectedStation = it }
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Flat / Shop / Street / Landmark") },
                        minLines = 2,
                        maxLines = 3,
                        isError = showErrors && !addressValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("service_address_input")
                    )
                    Text(
                        text = "Pay after watch inspection via UPI QR or Cash — zero platform fees.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
fun ServiceConfirmationScreen(
    request: ServiceRequestEntity,
    shopSettings: ShopSettings,
    onViewTicket: () -> Unit,
    onDone: () -> Unit
) {
    BackHandler(onBack = onDone)
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Service request confirmed",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(52.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Watchmaker Requested!",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "We saved your ${request.serviceType.lowercase()} ticket. A certified specialist will be assigned for your preferred window.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                SummaryLine("Ticket ID", request.ticketNumber, emphasize = true)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryLine("Service", request.serviceType)
                SummaryLine("Schedule", request.preferredDate)
                SummaryLine("Slot", request.preferredSlot)
                SummaryLine(
                    "Est. Visit Fee",
                    if (request.estimatedVisitFee == 0.0) "FREE" else formatCurrency(request.estimatedVisitFee),
                    emphasize = true
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = {
                val shareText = buildString {
                    appendLine("Watch Service Request - ${shopSettings.shopName}")
                    appendLine("Shop Address: ${shopSettings.shopAddress}")
                    appendLine("Ticket ID: ${request.ticketNumber}")
                    appendLine("Service: ${request.serviceType} (${request.applianceCategory})")
                    appendLine("Watch/Clock: ${request.productName}")
                    appendLine("Issue: ${request.issueDescription}")
                    appendLine("Schedule: ${request.preferredDate} • ${request.preferredSlot}")
                    appendLine("Customer: ${request.customerName} (${request.customerPhone})")
                    appendLine("Address: ${request.address}")
                    append("Est. Fee: ${formatCurrency(request.estimatedVisitFee)}")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Send request via WhatsApp"))
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("service_confirm_share_button")
        ) {
            Text("Send Request to Shop (WhatsApp)")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onViewTicket,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("service_confirm_view_button")
        ) {
            Text("View Ticket Status")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onDone,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Back to Services")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceDetailScreen(
    request: ServiceRequestEntity,
    shopSettings: ShopSettings,
    onBack: () -> Unit,
    onEditShopQr: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onAdvanceStatus: (ServiceRequestEntity) -> Unit,
    onCancelRequest: (ServiceRequestEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    val steps = AppConstants.SERVICE_STATUS_STEPS
    val stepIdx = steps.indexOf(request.status)
    val canAdvance = request.status != "Cancelled" && stepIdx in 0 until steps.lastIndex
    val nextLabel = if (canAdvance) steps[stepIdx + 1] else ""
    val canCancel = request.status == "Requested" || request.status == "Technician Assigned"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(request.ticketNumber, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("service_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    StatusChip(
                        status = request.status,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ticket Progress", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Requested ${formatDateTime(request.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ProgressTimeline(
                        steps = steps,
                        currentStatus = request.status
                    )
                }
            }

            if (request.technicianName != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Engineering,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Assigned Watchmaker",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = request.technicianName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = request.technicianSpecialty ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (request.technicianRating != null) {
                                    RatingPill(rating = request.technicianRating)
                                }
                                if (request.technicianPhone != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Phone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = request.technicianPhone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Service Details", style = MaterialTheme.typography.titleMedium)
                    SummaryLine("Type", request.serviceType)
                    SummaryLine("Category", request.applianceCategory)
                    SummaryLine("Equipment", request.productName.ifBlank { "—" })
                    if (request.brandModel.isNotBlank()) {
                        SummaryLine("Brand / Model", request.brandModel)
                    }
                    SummaryLine("Urgency", request.urgency)
                    SummaryLine(
                        "Est. Visit Fee",
                        if (request.estimatedVisitFee == 0.0) "FREE" else formatCurrency(request.estimatedVisitFee),
                        emphasize = true
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Issue Description", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(request.issueDescription, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (!request.photoUri.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Attached Photo", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        AsyncImage(
                            model = Uri.parse(request.photoUri),
                            contentDescription = "Customer attached issue photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${request.preferredDate}  •  ${request.preferredSlot}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${request.customerName}  •  ${request.customerPhone}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(request.address, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (request.estimatedVisitFee > 0 && request.status != "Cancelled") {
                UpiQrPaymentCard(
                    settings = shopSettings,
                    amount = request.estimatedVisitFee,
                    note = "Ticket ${request.ticketNumber}",
                    onEditShopQr = onEditShopQr,
                    onCopiedMessage = onCopiedMessage
                )
            }

            if (canAdvance) {
                Button(
                    onClick = { onAdvanceStatus(request) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("service_detail_advance_button")
                ) {
                    Text(
                        text = if (nextLabel == "Technician Assigned") {
                            "Assign Watchmaker"
                        } else {
                            "Update Status to \"$nextLabel\""
                        }
                    )
                }
            }

            if (canCancel) {
                OutlinedButton(
                    onClick = { onCancelRequest(request) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("service_detail_cancel_button")
                ) {
                    Text("Cancel Request")
                }
            }
        }
    }
}
