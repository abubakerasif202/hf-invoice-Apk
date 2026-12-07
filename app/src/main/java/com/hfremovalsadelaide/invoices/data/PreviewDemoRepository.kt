package com.hfremovalsadelaide.invoices.data

import com.hfremovalsadelaide.invoices.BuildConfig
import com.hfremovalsadelaide.invoices.auth.SessionUser
import com.hfremovalsadelaide.invoices.auth.UserRole
import com.hfremovalsadelaide.invoices.jobs.BookingStatus
import com.hfremovalsadelaide.invoices.jobs.ConditionReportItem
import com.hfremovalsadelaide.invoices.jobs.CrewEventItem
import com.hfremovalsadelaide.invoices.jobs.InventoryItem
import com.hfremovalsadelaide.invoices.jobs.InventoryRoom
import com.hfremovalsadelaide.invoices.jobs.InventoryStatus
import com.hfremovalsadelaide.invoices.jobs.Job
import com.hfremovalsadelaide.invoices.jobs.JobAssignment
import com.hfremovalsadelaide.invoices.jobs.JobFormat
import com.hfremovalsadelaide.invoices.jobs.JobInventoryState
import com.hfremovalsadelaide.invoices.jobs.JobMilestones
import com.hfremovalsadelaide.invoices.jobs.JobPriority
import com.hfremovalsadelaide.invoices.jobs.JobState
import com.hfremovalsadelaide.invoices.jobs.JobStop
import com.hfremovalsadelaide.invoices.jobs.JobsGateway
import com.hfremovalsadelaide.invoices.jobs.JobsResult
import com.hfremovalsadelaide.invoices.jobs.JobsSnapshot
import com.hfremovalsadelaide.invoices.jobs.NotificationCategory
import com.hfremovalsadelaide.invoices.jobs.PackingRule
import com.hfremovalsadelaide.invoices.jobs.SignoffStatus
import com.hfremovalsadelaide.invoices.jobs.StopDraft
import com.hfremovalsadelaide.invoices.jobs.TimelineEntry
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Isolated in-memory demonstration repository for debug/QA builds ONLY.
 *
 * Available only in the separate, offline QA application.
 * Contains only synthetic Adelaide demonstration records (non-routable `.invalid` addresses and
 * fictional contacts), never writes to production endpoints, never sends emails, never modifies
 * Google Calendar events, and never records real financial transactions.
 */
object PreviewDemoRepository {

    val isAvailable: Boolean
        get() = BuildConfig.BUILD_TYPE == "qa"

    private val adelaideZone = JobFormat.zone

    private fun today(): LocalDate = LocalDate.now(adelaideZone)

    private fun atTime(dayOffset: Long, hour: Int, minute: Int = 0): Instant =
        ZonedDateTime.of(today().plusDays(dayOffset), LocalTime.of(hour, minute), adelaideZone).toInstant()

    val demoUser: SessionUser = SessionUser(
        id = "demo-owner-001",
        name = "Alex Mercer",
        email = "alex.mercer@demo.hfremovals.invalid",
        role = UserRole.OWNER,
        isLegacyAdmin = false,
        permissions = setOf(
            "jobs.read",
            "jobs.assign",
            "jobs.write",
            "invoices.read",
            "invoices.manage",
            "invoice.draft",
            "crm.read",
            "crm.manage",
            "fleet.read",
            "fleet.manage",
            "staff.manage",
            "reports.read",
            "calendar.sync",
            "settings.manage",
            "timesheets.manage"
        )
    )

    val demoCustomers: List<CustomerSummary> = listOf(
        CustomerSummary(
            id = "demo-cust-1",
            name = "Eleanor & David Thornton",
            address = "42 Osmond Terrace, Norwood SA 5067",
            email = "thornton.family@demo.hfremovals.invalid",
            phone = "0400 000 101",
            kind = "Individual",
            notes = "Repeat residential client. Baby grand piano requires 3-mover trolley team."
        ),
        CustomerSummary(
            id = "demo-cust-2",
            name = "Harbourside Architecture Studio",
            address = "118 Jetty Road, Glenelg SA 5045",
            email = "operations@harbourside.demo.invalid",
            phone = "0400 000 102",
            kind = "Business",
            notes = "Commercial office relocation — lift booking confirmed 08:00–15:00."
        ),
        CustomerSummary(
            id = "demo-cust-3",
            name = "Priya Subramanian",
            address = "19 Greenhill Road, Burnside SA 5066",
            email = "priya.subramanian@demo.hfremovals.invalid",
            phone = "0400 000 103",
            kind = "Individual",
            notes = "Full pre-pack + fragile art crates."
        ),
        CustomerSummary(
            id = "demo-cust-4",
            name = "Bayside Medical Consulting",
            address = "245 Seaview Road, Henley Beach SA 5022",
            email = "admin@baysidemedical.demo.invalid",
            phone = "0400 000 104",
            kind = "Business",
            notes = "After-hours suite move. Requires COI on file."
        ),
        CustomerSummary(
            id = "demo-cust-5",
            name = "Liam & Hannah Gallagher",
            address = "88 O'Connell Street, North Adelaide SA 5006",
            email = "gallagher.move@demo.hfremovals.invalid",
            phone = "0400 000 105",
            kind = "Individual",
            notes = "Interstate Adelaide -> Melbourne express run."
        ),
        CustomerSummary(
            id = "demo-cust-6",
            name = "Kensington Wine Cellars Pty Ltd",
            address = "14 King William Road, Unley SA 5061",
            email = "logistics@kensingtoncellars.demo.invalid",
            phone = "0400 000 106",
            kind = "Business",
            notes = "Temperature-sensitive stock & display shelving transfer."
        )
    )

    val demoStaff: List<StaffMember> = listOf(
        StaffMember("demo-staff-1", "Alex Mercer", "alex.mercer@demo.hfremovals.invalid", "0400 000 201", "owner", "full_time", "", "65.00", "1.50", true, true, true),
        StaffMember("demo-staff-2", "Lachlan Reid", "lachlan.reid@demo.hfremovals.invalid", "0400 000 202", "driver", "full_time", "", "42.00", "1.50", true, true, false),
        StaffMember("demo-staff-3", "Mateo Alvarez", "mateo.alvarez@demo.hfremovals.invalid", "0400 000 203", "driver", "full_time", "", "40.50", "1.50", true, true, false),
        StaffMember("demo-staff-4", "Jack Kowalski", "jack.kowalski@demo.hfremovals.invalid", "0400 000 204", "mover", "casual", "", "36.00", "1.50", true, true, false),
        StaffMember("demo-staff-5", "Noah Patel", "noah.patel@demo.hfremovals.invalid", "0400 000 205", "mover", "full_time", "", "35.50", "1.50", true, true, false),
        StaffMember("demo-staff-6", "Southern Cross Logistics (Sub)", "dispatch@southerncross.demo.invalid", "0400 000 206", "subcontractor", "subcontractor", "12 345 678 901", "110.00", "1.50", true, true, false)
    )

    val demoSubcontractors: List<SubcontractorProfileRecord> = listOf(
        SubcontractorProfileRecord(
            staffId = "demo-staff-6",
            companyName = "Southern Cross Logistics SA Pty Ltd",
            contactName = "Shane Henderson",
            contactPhone = "0400 000 206",
            licenceNumber = "HC-SA-884210",
            insuranceProvider = "NTI Commercial Transport",
            insurancePolicy = "NTI-2026-88412",
            insuranceExpiry = today().plusDays(24).toString(),
            paymentTermsDays = 14,
            notes = "Preferred interstate & heavy commercial partner.",
            insuranceExpired = false,
            insuranceExpiringSoon = true
        )
    )

    fun buildFleetSnapshot(): FleetSnapshot {
        val d = today()
        val vehicles = listOf(
            VehicleRecord(
                id = "demo-veh-1",
                name = "HF-01 Isuzu FVR 16T",
                registration = "S124-HFR",
                vehicleClass = "Large 16t",
                capacityTonnes = "16.0",
                capacityM3 = "56",
                defaultDriverId = "demo-staff-2",
                defaultDriverName = "Lachlan Reid",
                status = "active",
                regoExpiry = d.plusDays(145).toString(),
                nextServiceDate = d.plusDays(38).toString(),
                notes = "Tail-lift fitted, piano skid & 120 blankets on board.",
                truckCategory = "16T Pantech",
                insuranceExpiry = d.plusDays(210).toString()
            ),
            VehicleRecord(
                id = "demo-veh-2",
                name = "HF-02 Hino 500 12T",
                registration = "S248-HFR",
                vehicleClass = "Medium 12t",
                capacityTonnes = "12.0",
                capacityM3 = "42",
                defaultDriverId = "demo-staff-3",
                defaultDriverName = "Mateo Alvarez",
                status = "active",
                regoExpiry = d.plusDays(92).toString(),
                nextServiceDate = d.plusDays(9).toString(),
                notes = "Ideal for narrow Norwood & North Adelaide streets.",
                truckCategory = "12T Pantech",
                insuranceExpiry = d.plusDays(195).toString()
            ),
            VehicleRecord(
                id = "demo-veh-3",
                name = "HF-03 Isuzu NPR 8T",
                registration = "S372-HFR",
                vehicleClass = "Small 8t",
                capacityTonnes = "8.0",
                capacityM3 = "30",
                defaultDriverId = "demo-staff-4",
                defaultDriverName = "Jack Kowalski",
                status = "active",
                regoExpiry = d.plusDays(22).toString(),
                nextServiceDate = d.plusDays(64).toString(),
                notes = "Apartment & inner-city express unit.",
                truckCategory = "8T Express",
                insuranceExpiry = d.plusDays(180).toString()
            ),
            VehicleRecord(
                id = "demo-veh-4",
                name = "HF-04 Fuso Fighter 14T",
                registration = "S496-HFR",
                vehicleClass = "Large 14t",
                capacityTonnes = "14.0",
                capacityM3 = "48",
                defaultDriverId = null,
                defaultDriverName = null,
                status = "maintenance",
                regoExpiry = d.plusDays(160).toString(),
                nextServiceDate = d.plusDays(1).toString(),
                notes = "Scheduled brake & hydraulic tail-lift inspection at Regency Park.",
                truckCategory = "14T Pantech",
                insuranceExpiry = d.plusDays(175).toString(),
                outOfServiceReason = "Scheduled tail-lift hydraulic service"
            )
        )
        val logs = listOf(
            VehicleLogRecord("demo-vlog-1", "demo-veh-1", "inspection", d.minusDays(2).toString(), "0.00", 142850, "In-house Pre-Start", "All tyres, straps & tail-lift passed.", true, d.plusDays(28).toString()),
            VehicleLogRecord("demo-vlog-2", "demo-veh-2", "fuel", d.minusDays(1).toString(), "214.60", 98410, "BP Port Road", "Diesel refill 112L", null, null),
            VehicleLogRecord("demo-vlog-3", "demo-veh-4", "maintenance", d.toString(), "680.00", 168200, "Adelaide Truck & Tail-Lift", "Hydraulic seal replacement & safety check.", null, d.plusDays(90).toString())
        )
        val alerts = listOf(
            FleetAlert("demo-veh-2", "HF-02 Hino 500 12T", "service_due", d.plusDays(9).toString(), "100,000 km service due in 9 days"),
            FleetAlert("demo-veh-3", "HF-03 Isuzu NPR 8T", "rego_due", d.plusDays(22).toString(), "SA registration renewal due in 22 days")
        )
        val utilisation = listOf(
            FleetUtilisationRecord("demo-veh-1", "HF-01 Isuzu FVR 16T", "16T Pantech", "active", 18, 16, 114.5, 86, "1480.00", "420.00", 12, d.minusDays(2).toString()),
            FleetUtilisationRecord("demo-veh-2", "HF-02 Hino 500 12T", "12T Pantech", "active", 15, 14, 92.0, 74, "1120.50", "290.00", 10, d.minusDays(3).toString()),
            FleetUtilisationRecord("demo-veh-3", "HF-03 Isuzu NPR 8T", "8T Express", "active", 12, 11, 68.5, 62, "760.00", "180.00", 9, d.minusDays(4).toString()),
            FleetUtilisationRecord("demo-veh-4", "HF-04 Fuso Fighter 14T", "14T Pantech", "maintenance", 4, 4, 24.0, 28, "340.00", "680.00", 4, d.minusDays(6).toString())
        )
        return FleetSnapshot(vehicles = vehicles, logs = logs, alerts = alerts, overlaps = emptyList(), utilisation = utilisation, trackingConnected = true)
    }

    val demoRateCards: List<RateCard> = listOf(
        RateCard("demo-rc-1", "Small 8t · 2 Movers", "residential", "Small 8t", 2, "138.00", "0.5", "69.00", "2026-01-01", true, "172.50", notes = "Apartments & 1–2 bedroom units"),
        RateCard("demo-rc-2", "Medium 12t · 2 Movers", "residential", "Medium 12t", 2, "148.00", "0.5", "74.00", "2026-01-01", true, "185.00", notes = "Standard 2–3 bedroom Adelaide homes"),
        RateCard("demo-rc-3", "Large 16t · 3 Movers", "residential", "Large 16t", 3, "198.00", "0.5", "99.00", "2026-01-01", true, "247.50", notes = "4+ bedroom family homes & heavy items"),
        RateCard("demo-rc-4", "Commercial Fleet · 3 Movers", "commercial", "Large 16t", 3, "225.00", "1.0", "112.50", "2026-01-01", true, "280.00", notes = "Office & commercial relocations incl. COI")
    )

    val demoPricingPolicies: List<PricingPolicyRecord> = listOf(
        PricingPolicyRecord("demo-pol-1", "residential", "rates_include_gst", "true", "2026-01-01", "approved", "Residential published rates include 10% GST", approvedBy = "Alex Mercer", approvedAt = "2026-01-01T00:00:00Z"),
        PricingPolicyRecord("demo-pol-2", "residential", "minimum_hours", "2.0", "2026-01-01", "approved", "2-hour minimum charge", approvedBy = "Alex Mercer", approvedAt = "2026-01-01T00:00:00Z"),
        PricingPolicyRecord("demo-pol-3", "residential", "billing_increment_minutes", "30", "2026-01-01", "approved", "Half-hour increments after minimum", approvedBy = "Alex Mercer", approvedAt = "2026-01-01T00:00:00Z"),
        PricingPolicyRecord("demo-pol-4", "commercial", "rates_include_gst", "false", "2026-01-01", "approved", "Commercial quotes exclude GST (added at 10%)", approvedBy = "Alex Mercer", approvedAt = "2026-01-01T00:00:00Z")
    )

    val demoServiceCatalogue: List<ServiceCatalogueItem> = listOf(
        ServiceCatalogueItem("demo-svc-1", "Full Pre-Pack Service", "2 experienced packers with eco cartons & butcher paper", "residential", ServiceUnit.HOURLY, "130.00", GstTreatment.INCLUSIVE, "2026-01-01", null, true),
        ServiceCatalogueItem("demo-svc-2", "Upright / Baby Grand Piano Handling", "Dedicated piano trolley, skid board & quilted protection", null, ServiceUnit.FIXED, "240.00", GstTreatment.INCLUSIVE, "2026-01-01", null, true),
        ServiceCatalogueItem("demo-svc-3", "Heavy-Duty Removal Cartons (Bundle of 20)", "Delivered ahead of move day, refundable on return", "residential", ServiceUnit.PER_ITEM, "95.00", GstTreatment.INCLUSIVE, "2026-01-01", null, true),
        ServiceCatalogueItem("demo-svc-4", "Short-Term Climate Storage (Per Week)", "Secure Mile End warehouse module", null, ServiceUnit.PER_DAY, "45.00", GstTreatment.EXCLUSIVE, "2026-01-01", null, true)
    )

    val demoTermsVersions: List<TermsVersionRecord> = listOf(
        TermsVersionRecord(
            id = "demo-terms-1",
            segment = "residential",
            title = "HF Removals Adelaide — Standard Residential Terms v4",
            body = "2-hour minimum booking plus depot-to-depot travel. Half-hour billing increments thereafter. Transit protection and public liability certificates available on request.",
            versionNumber = 4,
            effectiveFrom = "2026-01-01",
            status = "approved"
        )
    )

    fun buildAnalyticsSnapshot(): AnalyticsSnapshot {
        val d = today()
        return AnalyticsSnapshot(
            jobsToday = 3,
            jobsThisWeek = 14,
            upcomingBookings = 9,
            completedJobs = 46,
            averageJobDurationMinutes = 255,
            crewHours = 318.5,
            revenueInvoicedExclGst = "44,418.18",
            gstInvoiced = "4,441.82",
            revenueInvoicedInclGst = "48,860.00",
            paymentsReceived = "41,240.00",
            outstandingBalance = "7,620.00",
            overdueInvoices = 1,
            overdueBalance = "1,485.00",
            additionalCharges = "2,340.00",
            customerRepeatRate = 34.8,
            truckUtilisation = listOf(
                TruckUtilItem("HF-01 Isuzu FVR 16T", 18, 6870),
                TruckUtilItem("HF-02 Hino 500 12T", 15, 5520),
                TruckUtilItem("HF-03 Isuzu NPR 8T", 12, 4110),
                TruckUtilItem("HF-04 Fuso Fighter 14T", 4, 1440)
            ),
            monthlyTrends = listOf(
                MonthlyTrendPoint(d.minusMonths(5).toString().take(7), "36420.00", "33109.09", "35800.00", 34),
                MonthlyTrendPoint(d.minusMonths(4).toString().take(7), "41250.00", "37500.00", "39900.00", 39),
                MonthlyTrendPoint(d.minusMonths(3).toString().take(7), "38900.00", "35363.64", "38450.00", 36),
                MonthlyTrendPoint(d.minusMonths(2).toString().take(7), "44680.00", "40618.18", "43120.00", 42),
                MonthlyTrendPoint(d.minusMonths(1).toString().take(7), "46150.00", "41954.55", "44800.00", 44),
                MonthlyTrendPoint(d.toString().take(7), "48860.00", "44418.18", "41240.00", 46)
            ),
            operations = OperationsSnapshot(
                confirmedToday = 3,
                tentativeToday = 0,
                confirmedTomorrow = 2,
                tentativeTomorrow = 1,
                activeJobs = 1,
                unassignedBookings = 1,
                unassignedCrew = 1,
                unassignedTruck = 1,
                trucksTotal = 4,
                trucksUnavailable = 1,
                trucksOnJobsToday = 3,
                trucksAvailableToday = 0,
                staffScheduledToday = 5,
                staffWorkingNow = 3,
                staffOnLeaveToday = 0,
                crewConflicts = emptyList(),
                maintenanceDue = listOf(
                    OpsMaintenanceItem("demo-veh-2", "HF-02 Hino 500 12T", "service_due", d.plusDays(9).toString(), "HF-02 Hino 500 12T: 100k km service due in 9 days"),
                    OpsMaintenanceItem("demo-veh-3", "HF-03 Isuzu NPR 8T", "rego_due", d.plusDays(22).toString(), "HF-03 Isuzu NPR 8T: SA rego due in 22 days")
                )
            )
        )
    }

    fun buildCrmSnapshot(): CrmSnapshot {
        val d = today()
        val quotes = listOf(
            QuoteRecord(
                id = "demo-qt-1", reference = "QT-2026-412", customerId = "demo-cust-3", customerName = "Priya Subramanian",
                stage = "quote_sent", segment = "residential", preferredDate = d.plusDays(4).toString(),
                pickup = "19 Greenhill Rd, Burnside SA", delivery = "62 Tynte St, North Adelaide SA",
                truckClass = "Large 16t", movers = 3, estimatedHours = "5.5", quotedRate = "198.00", estimatedTotal = "1,290.00",
                notes = "Includes fragile art crate pack & 20 cartons.", followUpDate = d.plusDays(1).toString(),
                duplicateOfCustomerId = null, revisionCount = 1, currentRevisionId = "rev-1"
            ),
            QuoteRecord(
                id = "demo-qt-2", reference = "QT-2026-415", customerId = "demo-cust-4", customerName = "Bayside Medical Consulting",
                stage = "accepted", segment = "commercial", preferredDate = d.plusDays(2).toString(),
                pickup = "245 Seaview Rd, Henley Beach SA", delivery = "90 King William St, Adelaide SA",
                truckClass = "Large 16t", movers = 3, estimatedHours = "6.0", quotedRate = "225.00", estimatedTotal = "1,650.00",
                notes = "Evening relocation after 17:30.", followUpDate = null,
                duplicateOfCustomerId = null, revisionCount = 2, currentRevisionId = "rev-2", acceptedRevisionId = "rev-2",
                acceptedAt = d.minusDays(1).toString(), acceptanceMethod = "portal_signoff"
            ),
            QuoteRecord(
                id = "demo-qt-3", reference = "QT-2026-418", customerId = "demo-cust-6", customerName = "Kensington Wine Cellars Pty Ltd",
                stage = "enquiry", segment = "commercial", preferredDate = d.plusDays(8).toString(),
                pickup = "14 King William Rd, Unley SA", delivery = "32 Magill Rd, Norwood SA",
                truckClass = "Medium 12t", movers = 2, estimatedHours = "4.0", quotedRate = "165.00", estimatedTotal = "790.00",
                notes = "Display racking + 35 boxed cases.", followUpDate = d.toString(),
                duplicateOfCustomerId = null, revisionCount = 0
            ),
            QuoteRecord(
                id = "demo-qt-4", reference = "QT-2026-409", customerId = "demo-cust-1", customerName = "Eleanor & David Thornton",
                stage = "booked", segment = "residential", preferredDate = d.toString(),
                pickup = "42 Osmond Tce, Norwood SA", delivery = "18 Esplanade, Brighton SA",
                truckClass = "Large 16t", movers = 3, estimatedHours = "5.0", quotedRate = "198.00", estimatedTotal = "1,330.00",
                notes = "Booked for today's morning slot.", followUpDate = null,
                duplicateOfCustomerId = null, revisionCount = 1, jobId = "demo-job-1"
            )
        )
        val followUps = listOf(
            FollowUpRecord("demo-fu-1", "demo-cust-3", "Priya Subramanian", d.plusDays(1).toString(), "Confirm Burnside driveway clearance", "Check overhead tree clearance for 16T truck.", null),
            FollowUpRecord("demo-fu-2", "demo-cust-6", "Kensington Wine Cellars Pty Ltd", d.toString(), "Send commercial quote QT-2026-418", "Include COI & weekend surcharge breakdown.", null)
        )
        val portalSubmissions = listOf(
            PortalSubmissionRecord("demo-ps-1", "demo-cust-3", "Priya Subramanian", "demo-job-4", "inventory_update", "Added 1× Marble Dining Table (6-seat) & 8 book cartons", "pending_review", d.toString())
        )
        val portalLinks = listOf(
            PortalLinkRecord("demo-pl-1", "demo-cust-1", "Eleanor & David Thornton", "demo-job-1", "demo-qt-4", d.plusDays(14).toString(), null, d.minusDays(1).toString())
        )
        return CrmSnapshot(
            customers = demoCustomers,
            quotes = quotes,
            followUps = followUps,
            portalSubmissions = portalSubmissions,
            approvedTerms = demoTermsVersions,
            portalLinks = portalLinks
        )
    }

    fun buildEnquiriesSnapshot(): EnquiriesSnapshot {
        val d = today()
        val list = listOf(
            GmailEnquiryRecord(
                id = "demo-enq-1", senderName = "Claire & Ben Foster", senderEmail = "foster.family@demo.hfremovals.invalid",
                subject = "4BR Move — Aldgate to Glenelg North next Friday", receivedAt = "${d}T08:12:00+09:30",
                rawExcerpt = "Hi HF team, looking for a 3-mover truck from Aldgate to Glenelg North. Steep driveway at pickup plus outdoor spa cover.",
                status = "pending_review", parsedName = "Claire & Ben Foster", parsedPhone = "0400 000 311",
                parsedDate = d.plusDays(6).toString(), parsedPickup = "Aldgate SA 5154", parsedDelivery = "Glenelg North SA 5045",
                parsedMovers = 3, quoteId = null, category = "residential_move", priority = "high", confidence = 0.94,
                details = EnquiryDetailsRecord(
                    movingDates = listOf(d.plusDays(6).toString()),
                    propertySize = "4 bedroom house",
                    inventory = listOf("King bed", "Leather modular lounge", "Double fridge", "Outdoor timber table"),
                    accessRestrictions = listOf("Steep gravel driveway at Aldgate"),
                    requestedServices = listOf("3 movers + 16T truck", "Mattress protectors")
                )
            ),
            GmailEnquiryRecord(
                id = "demo-enq-2", senderName = "Marcus Chen — Adelaide Law", senderEmail = "m.chen@adelaidelaw.demo.invalid",
                subject = "Office suite transfer — Pirie St (12 workstations)", receivedAt = "${d.minusDays(1)}T16:40:00+09:30",
                rawExcerpt = "Need weekend commercial move across CBD floors. Building management requires $20M public liability certificate.",
                status = "pending_review", parsedName = "Marcus Chen", parsedPhone = "0400 000 312",
                parsedDate = d.plusDays(11).toString(), parsedPickup = "115 Pirie St, Adelaide SA 5000", parsedDelivery = "45 Grenfell St, Adelaide SA 5000",
                parsedMovers = 3, quoteId = null, category = "commercial_move", priority = "urgent", confidence = 0.91,
                details = EnquiryDetailsRecord(
                    movingDates = listOf(d.plusDays(11).toString()),
                    propertySize = "12-desk CBD suite",
                    inventory = listOf("12 standing desks", "Boardroom table", "4 filing cabinets", "IT monitor crates"),
                    accessRestrictions = listOf("Goods lift booking mandatory"),
                    requestedServices = listOf("Commercial COI", "IT crate hire")
                )
            ),
            GmailEnquiryRecord(
                id = "demo-enq-3", senderName = "Sophie Lindqvist", senderEmail = "sophie.l@demo.hfremovals.invalid",
                subject = "Follow up on pre-pack cartons", receivedAt = "${d.minusDays(2)}T11:05:00+09:30",
                rawExcerpt = "Could you drop off 20 extra tea-chest cartons to Unley on Tuesday afternoon?",
                status = "reviewed", parsedName = "Sophie Lindqvist", parsedPhone = "0400 000 313",
                parsedDate = d.plusDays(3).toString(), parsedPickup = "Unley SA 5061", parsedDelivery = "Hyde Park SA 5061",
                parsedMovers = 2, quoteId = "demo-qt-3", category = "packing", priority = "normal", confidence = 0.88
            )
        )
        return EnquiriesSnapshot(
            enquiries = list,
            gmailConfigured = true,
            readOnly = true,
            summary = EnquirySummaryRecord(pending = 2, urgent = 1, unanswered = 2, followUpDue = 1),
            sync = GmailSyncStatusRecord("enquiries@demo.hfremovals.invalid", false, true, "${d}T08:30:00+09:30", null, null)
        )
    }

    fun buildTimesheetsSnapshot(): TimesheetsSnapshot {
        val d = today()
        return TimesheetsSnapshot(
            timesheets = listOf(
                TimesheetRecord("demo-ts-1", "demo-staff-2", "Lachlan Reid", "driver", "full_time", "Thornton Family — Norwood -> Brighton", d.minusDays(1).toString(), 30, 480, 45, "42.00", "0.00", "", "approved", "Completed ahead of schedule"),
                TimesheetRecord("demo-ts-2", "demo-staff-3", "Mateo Alvarez", "driver", "full_time", "Harbourside Architecture — Glenelg", d.minusDays(1).toString(), 30, 450, 0, "40.50", "28.50", "Parking fee Adelaide CBD", "submitted", "Awaiting supervisor review"),
                TimesheetRecord("demo-ts-3", "demo-staff-4", "Jack Kowalski", "mover", "casual", "Thornton Family — Norwood -> Brighton", d.minusDays(1).toString(), 30, 480, 45, "36.00", "0.00", "", "submitted", "Piano handling assist")
            ),
            statements = listOf(
                PaymentStatementRecord("demo-stmt-1", "PAY-2026-089", "demo-staff-2", "Lachlan Reid", "full_time", d.minusDays(14).toString(), d.minusDays(1).toString(), "3,420.00", "0.00", "3,420.00", "paid", "EFT-HFR-8821"),
                PaymentStatementRecord("demo-stmt-2", "PAY-2026-090", "demo-staff-6", "Southern Cross Logistics (Sub)", "subcontractor", d.minusDays(14).toString(), d.minusDays(1).toString(), "2,420.00", "0.00", "2,420.00", "approved", "Pending EFT batch")
            )
        )
    }

    fun buildReconciliationOverview(): ReconciliationOverviewRecord {
        val d = today()
        return ReconciliationOverviewRecord(
            summary = ReconciliationSummaryRecord(
                issuedInvoicedTotal = "48,860.00",
                collectedCashTotal = "41,240.00",
                outstandingReceivables = "7,620.00",
                subcontractorApprovedPayables = "2,420.00",
                subcontractorPaidTotal = "6,840.00",
                unmatchedInboundCount = 2,
                unmatchedOutboundCount = 1,
                reconciledInboundTotal = "38,720.00",
                reconciledOutboundTotal = "6,840.00"
            ),
            entries = listOf(
                BankReconciliationEntryRecord("demo-bank-1", "inbound", d.toString(), "1,650.00", "EFT HARBOURSIDE INV-2604", "Harbourside Architecture Studio", "OSKO instant settlement", "unmatched", null, null),
                BankReconciliationEntryRecord("demo-bank-2", "inbound", d.minusDays(1).toString(), "870.00", "GALLAGHER DEPOSIT", "Liam Gallagher", "50% interstate booking deposit", "unmatched", null, null),
                BankReconciliationEntryRecord("demo-bank-3", "outbound", d.minusDays(2).toString(), "2,420.00", "SOUTHERN CROSS SUB-090", "Southern Cross Logistics SA", "Fortnightly subcontractor run", "unmatched", null, null)
            ),
            openInvoices = listOf(
                OpenInvoiceShort("demo-inv-2", "INV-2604", "Harbourside Architecture Studio", "Issued", d.plusDays(4).toString(), "1,650.00", "1,650.00"),
                OpenInvoiceShort("demo-inv-3", "INV-2601", "Bayside Medical Consulting", "Overdue", d.minusDays(5).toString(), "1,485.00", "1,485.00"),
                OpenInvoiceShort("demo-inv-4", "INV-2605", "Liam & Hannah Gallagher", "Partially Paid", d.plusDays(3).toString(), "3,480.00", "1,740.00")
            ),
            unpaidStatements = listOf(
                UnpaidStatementShort("demo-stmt-2", "PAY-2026-090", "demo-staff-6", "Southern Cross Logistics (Sub)", "2,420.00")
            ),
            manualTransferRequired = true,
            policyNote = "Preview mode — reconciliation actions update local demo state only. No bank transfers or production ledger writes occur."
        )
    }

    fun buildDispatchBoardSnapshot(): DispatchBoardSnapshot {
        return DispatchBoardSnapshot(
            todayDate = today().toString(),
            counts = DispatchBoardCounts(
                todayJobs = 3,
                tomorrowJobs = 2,
                weeklyJobs = 14,
                monthlyJobs = 46,
                confirmedBookings = 5,
                pendingBookings = 1,
                unassignedBookings = 1,
                jobsInProgress = 1,
                completedJobs = 1,
                cancelledBookings = 0,
                rescheduledBookings = 1,
                availableTrucks = 3,
                availableMovers = 4,
                availableSubcontractors = 1,
                outstandingTasks = 3,
                schedulingConflicts = 0,
                complianceAlerts = 1
            ),
            complianceAlerts = listOf(
                DispatchAlertRecord("subcontractor", "Southern Cross Logistics SA", "warning", "Public liability insurance expires in 24 days")
            )
        )
    }

    fun buildCalendarReconSnapshot(): CalendarReconSnapshot {
        val d = today()
        return CalendarReconSnapshot(
            discrepancies = listOf(
                CalendarDiscrepancyRecord(
                    discrepancyKey = "demo-cal-disc-1",
                    kind = "time_mismatch",
                    matchConfidence = "high",
                    summary = "Bayside Medical suite move shows 17:30 in Google Calendar vs 17:00 in dispatch board",
                    jobId = "demo-job-4",
                    quoteId = "demo-qt-2",
                    googleEventId = "gcal-demo-882",
                    evidenceJson = "{\"calendarStart\":\"${d.plusDays(1)}T17:30:00+09:30\"}",
                    reviewStatus = "pending",
                    resolutionNote = "",
                    reviewVersion = "v1-demo",
                    applyAction = CalendarApplyAction.ACCEPT_TIME
                )
            ),
            liveChecked = true,
            liveError = null
        )
    }

    fun buildDocumentsList(): List<DocumentCenterEntryRecord> {
        val d = today()
        return listOf(
            DocumentCenterEntryRecord("demo-doc-1", "invoice", "Tax Invoice INV-2604", "Harbourside Architecture Studio · $1,650.00", "/demo/inv-2604.pdf", "application/pdf", d.toString()),
            DocumentCenterEntryRecord("demo-doc-2", "quote", "Quotation QT-2026-412 (Rev 1)", "Priya Subramanian · Burnside -> North Adelaide", "/demo/qt-412.pdf", "application/pdf", d.minusDays(1).toString()),
            DocumentCenterEntryRecord("demo-doc-3", "job_sheet", "Job Completion Sheet · Thornton Move", "Norwood -> Brighton · 16T Truck", "/demo/job-1.pdf", "application/pdf", d.toString()),
            DocumentCenterEntryRecord("demo-doc-4", "statement", "Pay Statement PAY-2026-089", "Lachlan Reid · $3,420.00 (Paid)", "/demo/pay-089.pdf", "application/pdf", d.minusDays(2).toString())
        )
    }

    fun buildNotifications(): List<NotificationFeedItem> {
        val d = today()
        return listOf(
            NotificationFeedItem("demo-notif-1", "job_confirmed", "Crew arrived at Norwood pickup", "Lachlan Reid marked HF-01 arrived at 42 Osmond Tce, Norwood.", "demo-job-1", null, null, "${d}T08:05:00+09:30"),
            NotificationFeedItem("demo-notif-2", "signoff_pending", "Customer sign-off pending", "Unley wine display move finished — awaiting final customer signature.", "demo-job-3", null, null, "${d}T11:42:00+09:30"),
            NotificationFeedItem("demo-notif-3", "invoice_overdue", "Invoice INV-2601 overdue (5 days)", "Bayside Medical Consulting · $1,485.00 AUD remaining.", null, "demo-inv-3", null, "${d.minusDays(1)}T09:00:00+09:30"),
            NotificationFeedItem("demo-notif-4", "vehicle_maintenance", "HF-02 service due in 9 days", "Schedule 100,000 km logbook service for Hino 500 12T.", null, null, "${d.minusDays(1)}T14:00:00+09:30", "${d.minusDays(2)}T10:00:00+09:30")
        )
    }

    fun buildAssistantBriefing(): AssistantBriefingRecord {
        val d = today()
        return AssistantBriefingRecord(
            generatedAt = "${d}T08:30:00+09:30",
            adelaideDate = d.toString(),
            pushStatus = PushDeliveryStatusRecord(
                fcmConfigured = true,
                registeredDeviceCount = 4,
                verifiedDeviceCount = 4,
                operational = true,
                mode = "preview_simulated",
                note = "Interactive preview mode active — synthetic Adelaide operations briefing."
            ),
            highPriorityCount = 2,
            totalItems = 4,
            unassignedUpcomingJobs = 1,
            pendingAssignmentApprovals = 0,
            pendingEnquiries = 2,
            pendingPortalSubmissions = 1,
            dueFollowUps = 2,
            overdueInvoices = 1,
            pendingTimesheets = 2,
            expiringSubcontractors = 1,
            items = listOf(
                AssistantItemRecord("demo-ai-1", "dispatch", "high", "Assign crew & truck for tomorrow's Glenelg tentative move", "1 booking tomorrow still needs vehicle & 2-mover allocation.", "job", "demo-job-5", false),
                AssistantItemRecord("demo-ai-2", "invoices", "high", "Follow up overdue invoice INV-2601 ($1,485.00)", "Bayside Medical Consulting invoice is 5 days past due.", "invoice", "demo-inv-3", false),
                AssistantItemRecord("demo-ai-3", "enquiries", "medium", "Review 2 new Gmail enquiries", "Aldgate 4BR home move & Pirie St CBD office suite awaiting quote.", "enquiry", "demo-enq-1", false),
                AssistantItemRecord("demo-ai-4", "fleet", "medium", "HF-02 Hino 500 service due in 9 days", "Book Regency Park workshop slot before peak weekend.", "vehicle", "demo-veh-2", false)
            )
        )
    }

    fun buildComplianceRecords(): List<ComplianceRecord> {
        val d = today()
        return listOf(
            ComplianceRecord("demo-comp-1", "demo-staff-2", "Lachlan Reid", "Heavy Rigid Licence", "HR-SA-442918", d.plusDays(420).toString(), "valid", d.minusDays(60).toString()),
            ComplianceRecord("demo-comp-2", "demo-staff-6", "Southern Cross Logistics (Sub)", "Public Liability ($20M)", "NTI-2026-88412", d.plusDays(24).toString(), "expiring_soon", d.minusDays(180).toString())
        )
    }

    fun createDemoJobsGateway(): JobsGateway = DemoJobsGatewayImpl()

    fun createDemoInvoiceRepository(): InvoiceApiRepository = DemoInvoiceRepositoryImpl()

    /** Isolated in-memory JobsGateway allowing full interactive testing without touching live APIs. */
    private class DemoJobsGatewayImpl : JobsGateway {
        private val jobs = mutableListOf<Job>()
        private val inventories = mutableMapOf<String, JobInventoryState>()
        private var prefs = NotificationCategory.entries.associateWith { true }

        init {
            seedJobs()
        }

        private fun seedJobs() {
            val d = today()
            jobs.clear()
            jobs += listOf(
                Job(
                    id = "demo-job-1",
                    title = "Thornton Family — 4BR House + Piano",
                    scheduledStart = atTime(0, 8, 0),
                    scheduledEnd = atTime(0, 13, 30),
                    dateOnly = false,
                    serviceDate = d.toString(),
                    bookingStatus = BookingStatus.CONFIRMED,
                    cancelled = false,
                    state = JobState.IN_PROGRESS,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26041",
                    customerName = "Eleanor & David Thornton",
                    customerPhone = "0400 000 101",
                    pickup = "42 Osmond Terrace, Norwood SA 5067",
                    destination = "18 Esplanade, Brighton SA 5048",
                    truck = "HF-01 Isuzu FVR 16T",
                    crewSize = 3,
                    notes = "Baby grand piano in front lounge; skid board loaded. Clear driveway parking.",
                    assignees = listOf("Lachlan Reid", "Jack Kowalski", "Noah Patel"),
                    actualStart = atTime(0, 8, 5),
                    actualFinish = null,
                    elapsedMinutes = 145,
                    breakMinutes = 0,
                    workingMinutes = 145,
                    vehicleId = "demo-veh-1",
                    staffIds = listOf("demo-staff-2", "demo-staff-4", "demo-staff-5"),
                    travelNotes = "25 min depot to Norwood via Magill Rd",
                    dispatchNotes = "Confirmed 3-mover piano crew.",
                    priority = JobPriority.HIGH,
                    milestones = JobMilestones(travellingAt = atTime(0, 7, 35), arrivedAt = atTime(0, 8, 2), travelMinutes = 27),
                    stops = listOf(
                        JobStop("stop-1", 0, com.hfremovalsadelaide.invoices.jobs.StopKind.PICKUP, "42 Osmond Terrace, Norwood SA 5067", "Charlotte Vance", "0400 000 101", "Front double doors, ramp ready", atTime(0, 8, 2), null),
                        JobStop("stop-2", 1, com.hfremovalsadelaide.invoices.jobs.StopKind.DELIVERY, "18 Esplanade, Brighton SA 5048", "Charlotte Vance", "0400 000 101", "Ground floor entry via side gate", null, null)
                    ),
                    assignmentDetails = listOf(
                        JobAssignment("demo-staff-2", "Lachlan Reid", "driver", "confirmed"),
                        JobAssignment("demo-staff-4", "Jack Kowalski", "mover", "confirmed"),
                        JobAssignment("demo-staff-5", "Noah Patel", "mover", "confirmed")
                    ),
                    timeline = listOf(
                        TimelineEntry("milestone", "${d}T07:35:00+09:30", "Crew travelling to pickup", "Lachlan Reid", "Departed Mile End depot"),
                        TimelineEntry("milestone", "${d}T08:02:00+09:30", "Arrived at pickup", "Lachlan Reid", "42 Osmond Tce, Norwood"),
                        TimelineEntry("state", "${d}T08:05:00+09:30", "Job started", "Lachlan Reid", "Pre-load walkthrough completed")
                    )
                ),
                Job(
                    id = "demo-job-2",
                    title = "Harbourside Architecture — Studio Fit-Out",
                    scheduledStart = atTime(0, 13, 0),
                    scheduledEnd = atTime(0, 17, 0),
                    dateOnly = false,
                    serviceDate = d.toString(),
                    bookingStatus = BookingStatus.CONFIRMED,
                    cancelled = false,
                    state = JobState.SCHEDULED,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26042",
                    customerName = "Harbourside Architecture Studio",
                    customerPhone = "0400 000 102",
                    pickup = "118 Jetty Road, Glenelg SA 5045",
                    destination = "220 Franklin Street, Adelaide SA 5000",
                    truck = "HF-02 Hino 500 12T",
                    crewSize = 2,
                    notes = "8 drafting tables, 12 ergonomic chairs & architectural models in crates.",
                    assignees = listOf("Mateo Alvarez", "Noah Patel"),
                    actualStart = null,
                    actualFinish = null,
                    elapsedMinutes = 0,
                    breakMinutes = 0,
                    workingMinutes = 0,
                    vehicleId = "demo-veh-2",
                    staffIds = listOf("demo-staff-3", "demo-staff-5"),
                    travelNotes = "Loading zone reserved on Franklin St",
                    dispatchNotes = "Lift key collected from concierge.",
                    priority = JobPriority.NORMAL,
                    stops = listOf(
                        JobStop("stop-3", 0, com.hfremovalsadelaide.invoices.jobs.StopKind.PICKUP, "118 Jetty Road, Glenelg SA 5045", "Daniel Brooks", "0400 000 102", "Rear laneway access", null, null),
                        JobStop("stop-4", 1, com.hfremovalsadelaide.invoices.jobs.StopKind.DELIVERY, "220 Franklin Street, Adelaide SA 5000", "Daniel Brooks", "0400 000 102", "Goods lift level 4", null, null)
                    ),
                    assignmentDetails = listOf(
                        JobAssignment("demo-staff-3", "Mateo Alvarez", "driver", "confirmed"),
                        JobAssignment("demo-staff-5", "Noah Patel", "mover", "confirmed")
                    )
                ),
                Job(
                    id = "demo-job-3",
                    title = "Kensington Wine Cellars — Unley Display Move",
                    scheduledStart = atTime(0, 7, 30),
                    scheduledEnd = atTime(0, 11, 30),
                    dateOnly = false,
                    serviceDate = d.toString(),
                    bookingStatus = BookingStatus.CONFIRMED,
                    cancelled = false,
                    state = JobState.COMPLETED,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26040",
                    customerName = "Kensington Wine Cellars Pty Ltd",
                    customerPhone = "0400 000 106",
                    pickup = "14 King William Road, Unley SA 5061",
                    destination = "32 Magill Road, Norwood SA 5067",
                    truck = "HF-03 Isuzu NPR 8T",
                    crewSize = 2,
                    notes = "Finished unloading. Customer manager reviewing final sign-off sheet.",
                    assignees = listOf("Mateo Alvarez", "Jack Kowalski"),
                    actualStart = atTime(0, 7, 35),
                    actualFinish = atTime(0, 11, 20),
                    elapsedMinutes = 225,
                    breakMinutes = 15,
                    workingMinutes = 210,
                    vehicleId = "demo-veh-3",
                    staffIds = listOf("demo-staff-3", "demo-staff-4"),
                    priority = JobPriority.NORMAL,
                    assignmentDetails = listOf(
                        JobAssignment("demo-staff-3", "Mateo Alvarez", "driver", "confirmed"),
                        JobAssignment("demo-staff-4", "Jack Kowalski", "mover", "confirmed")
                    )
                ),
                Job(
                    id = "demo-job-4",
                    title = "Bayside Medical — Evening Clinic Relocation",
                    scheduledStart = atTime(1, 17, 0),
                    scheduledEnd = atTime(1, 21, 30),
                    dateOnly = false,
                    serviceDate = d.plusDays(1).toString(),
                    bookingStatus = BookingStatus.CONFIRMED,
                    cancelled = false,
                    state = JobState.SCHEDULED,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26043",
                    customerName = "Bayside Medical Consulting",
                    customerPhone = "0400 000 104",
                    pickup = "245 Seaview Road, Henley Beach SA 5022",
                    destination = "90 King William Street, Adelaide SA 5000",
                    truck = "HF-01 Isuzu FVR 16T",
                    crewSize = 3,
                    notes = "Medical reception joinery + exam beds. Wrap all glass panels.",
                    assignees = listOf("Lachlan Reid", "Jack Kowalski", "Southern Cross Logistics (Sub)"),
                    actualStart = null,
                    actualFinish = null,
                    elapsedMinutes = 0,
                    breakMinutes = 0,
                    workingMinutes = 0,
                    vehicleId = "demo-veh-1",
                    staffIds = listOf("demo-staff-2", "demo-staff-4", "demo-staff-6"),
                    priority = JobPriority.HIGH,
                    assignmentDetails = listOf(
                        JobAssignment("demo-staff-2", "Lachlan Reid", "driver", "confirmed"),
                        JobAssignment("demo-staff-4", "Jack Kowalski", "mover", "confirmed"),
                        JobAssignment("demo-staff-6", "Southern Cross Logistics (Sub)", "subcontractor", "confirmed")
                    )
                ),
                Job(
                    id = "demo-job-5",
                    title = "Priya Subramanian — Burnside Pre-Pack & Move",
                    scheduledStart = atTime(1, 8, 30),
                    scheduledEnd = atTime(1, 14, 0),
                    dateOnly = false,
                    serviceDate = d.plusDays(1).toString(),
                    bookingStatus = BookingStatus.UNCONFIRMED,
                    cancelled = false,
                    state = JobState.SCHEDULED,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26044",
                    customerName = "Priya Subramanian",
                    customerPhone = "0400 000 103",
                    pickup = "19 Greenhill Road, Burnside SA 5066",
                    destination = "62 Tynte Street, North Adelaide SA 5006",
                    truck = null,
                    crewSize = 3,
                    notes = "Awaiting truck and crew confirmation on Dispatch Board.",
                    assignees = emptyList(),
                    actualStart = null,
                    actualFinish = null,
                    elapsedMinutes = 0,
                    breakMinutes = 0,
                    workingMinutes = 0,
                    missingInfo = listOf("truck", "crew"),
                    priority = JobPriority.URGENT,
                    assignmentDetails = emptyList()
                ),
                Job(
                    id = "demo-job-6",
                    title = "Gallagher Family — Adelaide -> Melbourne Express",
                    scheduledStart = atTime(2, 6, 30),
                    scheduledEnd = atTime(2, 18, 30),
                    dateOnly = false,
                    serviceDate = d.plusDays(2).toString(),
                    bookingStatus = BookingStatus.CONFIRMED,
                    cancelled = false,
                    state = JobState.SCHEDULED,
                    signoff = SignoffStatus.NONE,
                    reference = "JOB-26045",
                    customerName = "Liam & Hannah Gallagher",
                    customerPhone = "0400 000 105",
                    pickup = "88 O'Connell Street, North Adelaide SA 5006",
                    destination = "142 Fitzroy Street, St Kilda VIC 3182",
                    truck = "HF-01 Isuzu FVR 16T",
                    crewSize = 2,
                    notes = "Interstate dedicated express load. 50% deposit cleared.",
                    assignees = listOf("Lachlan Reid", "Southern Cross Logistics (Sub)"),
                    actualStart = null,
                    actualFinish = null,
                    elapsedMinutes = 0,
                    breakMinutes = 0,
                    workingMinutes = 0,
                    vehicleId = "demo-veh-1",
                    staffIds = listOf("demo-staff-2", "demo-staff-6"),
                    priority = JobPriority.NORMAL,
                    assignmentDetails = listOf(
                        JobAssignment("demo-staff-2", "Lachlan Reid", "driver", "confirmed"),
                        JobAssignment("demo-staff-6", "Southern Cross Logistics (Sub)", "subcontractor", "confirmed")
                    )
                )
            )
            inventories["demo-job-1"] = JobInventoryState(
                rooms = listOf(
                    InventoryRoom("room-1", "Front Lounge", 0, "Timber floor runners laid"),
                    InventoryRoom("room-2", "Master Bedroom", 1, "King ensemble + tallboy")
                ),
                items = listOf(
                    InventoryItem("item-1", "room-1", "Yamaha Baby Grand Piano", "Heavy / Fragile", 1, "150x150x101cm", true, true, "Quilted blanket + skid", "240.00", "HFR-1001", InventoryStatus.LOADED, "Mint finish", "", ""),
                    InventoryItem("item-2", "room-1", "Framed Oils (Crate #1)", "Artwork", 3, "110x85cm", true, false, "Art mirror carton", "45.00", "HFR-1002", InventoryStatus.PACKED, "Intact frames", "", ""),
                    InventoryItem("item-3", "room-2", "King Mattress & Base", "Bedroom", 1, "183x203cm", false, true, "Sealed mattress bag", "18.00", "HFR-1003", InventoryStatus.LOADED, "Clean", "", "")
                ),
                packingRules = listOf(
                    PackingRule("pr-1", "Piano Skid & Quilts", "Heavy", "240.00", "inclusive"),
                    PackingRule("pr-2", "Art Picture Carton", "Fragile", "25.00", "inclusive")
                )
            )
        }

        private fun buildSnapshot(): JobsSnapshot {
            val d = today()
            val todayConfirmed = jobs.filter { !it.cancelled && it.bookingStatus == BookingStatus.CONFIRMED && JobFormat.coversDate(it, d) }.map { it.id }.toSet()
            val upcoming = jobs.filter { !it.cancelled && it.state == JobState.SCHEDULED && !JobFormat.coversDate(it, d) }.map { it.id }.toSet()
            val inProgress = jobs.filter { !it.cancelled && (it.state == JobState.IN_PROGRESS || it.state == JobState.PAUSED) }.map { it.id }.toSet()
            val completed = jobs.filter { !it.cancelled && it.state == JobState.COMPLETED }.map { it.id }.toSet()
            val awaitingSignoff = jobs.filter { !it.cancelled && it.state == JobState.COMPLETED && it.signoff == SignoffStatus.NONE }.map { it.id }.toSet()
            val unconfirmed = jobs.filter { !it.cancelled && it.bookingStatus != BookingStatus.CONFIRMED }.map { it.id }.toSet()
            val missing = jobs.filter { !it.cancelled && it.missingInfo.isNotEmpty() }.map { it.id }.toSet()
            return JobsSnapshot(
                jobs = jobs.toList(),
                todayConfirmed = todayConfirmed,
                upcoming = upcoming,
                inProgress = inProgress,
                completed = completed,
                awaitingSignoff = awaitingSignoff,
                unconfirmed = unconfirmed,
                conflicts = emptyList(),
                calendarConnected = true,
                lastSyncedAt = Instant.now().toString(),
                lastError = null,
                missingInfoIds = missing,
                twoWaySyncEnabled = false
            )
        }

        override suspend fun snapshot(): JobsResult<JobsSnapshot> = JobsResult.Success(buildSnapshot())

        override suspend fun detail(id: String): JobsResult<Job> =
            jobs.firstOrNull { it.id == id }?.let { JobsResult.Success(it) } ?: JobsResult.Failure("Demo job not found")

        override suspend fun sync(): JobsResult<String> = JobsResult.Success("Preview calendar refreshed (local demo data)")

        override suspend fun act(id: String, action: String): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx < 0) return JobsResult.Failure("Job not found")
            val cur = jobs[idx]
            val now = Instant.now()
            val updated = when (action) {
                "start" -> cur.copy(state = JobState.IN_PROGRESS, actualStart = cur.actualStart ?: now)
                "pause" -> cur.copy(state = JobState.PAUSED)
                "resume" -> cur.copy(state = JobState.IN_PROGRESS)
                "finish" -> cur.copy(state = JobState.COMPLETED, actualFinish = now)
                "wait_start" -> cur.copy(waitActive = true)
                "wait_end" -> cur.copy(waitActive = false)
                "travelling" -> cur.copy(milestones = (cur.milestones ?: JobMilestones(null, null, null)).copy(travellingAt = now))
                "arrived" -> cur.copy(milestones = (cur.milestones ?: JobMilestones(null, null, null)).copy(arrivedAt = now))
                else -> cur
            }
            jobs[idx] = updated
            return JobsResult.Success("ok")
        }

        override suspend fun correct(id: String, field: String, atIso: String, reason: String): JobsResult<String> =
            JobsResult.Success("ok")

        override suspend fun signoff(id: String, customerName: String, pngBase64: String): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) jobs[idx] = jobs[idx].copy(signoff = SignoffStatus.SIGNED)
            return JobsResult.Success("ok")
        }

        override suspend fun skipSignoff(id: String, reason: String): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) jobs[idx] = jobs[idx].copy(signoff = SignoffStatus.SKIPPED)
            return JobsResult.Success("ok")
        }

        override suspend fun invoiceDraft(id: String): JobsResult<JSONObject> {
            val job = jobs.firstOrNull { it.id == id } ?: return JobsResult.Failure("Job not found")
            val payload = JSONObject()
                .put("workingMinutes", job.workingMinutes.coerceAtLeast(180))
                .put("warnings", JSONArray())
                .put(
                    "input",
                    JSONObject()
                        .put("serviceFrom", job.serviceDate ?: today().toString())
                        .put("serviceTo", job.serviceDate ?: today().toString())
                        .put("job", job.id)
                        .put("customerId", "")
                        .put("internal", "Created from job ${job.id}")
                        .put("pickup", job.pickup.orEmpty())
                        .put("delivery", job.destination.orEmpty())
                        .put(
                            "days",
                            JSONArray().put(
                                JSONObject()
                                    .put("date", job.serviceDate ?: today().toString())
                                    .put("start", "08:00")
                                    .put("finish", "12:00")
                                    .put("breakMinutes", job.breakMinutes)
                                    .put("increment", 1)
                                    .put("hours", "")
                                    .put("rate", "198.00")
                                    .put("movers", job.crewSize ?: 2)
                                    .put("truck", job.truck.orEmpty())
                                    .put("callHours", "0")
                                    .put("callFee", "0")
                                    .put("tax", "none")
                                    .put("note", "")
                            )
                        )
                        .put("items", JSONArray())
                )
                .put("newCustomer", JSONObject().put("name", job.customerName ?: "Demo Customer").put("phone", job.customerPhone.orEmpty()))
                .put("jobId", job.id)
            return JobsResult.Success(payload)
        }

        /** Demo-only draft invoices, kept in memory and totalled with the same maths the server uses. */
        private val demoDrafts = linkedMapOf<String, JSONObject>()

        override suspend fun invoiceRecords(): JobsResult<JSONObject> {
            val records = JSONArray()
            demoDrafts.forEach { (id, data) ->
                val review = com.hfremovalsadelaide.invoices.charges.ChargeReviewJson
                    .fromSavedRecord(JSONObject().put("data", data), emptyMap())
                val b = com.hfremovalsadelaide.invoices.charges.ChargeBreakdown
                    .of(review, com.hfremovalsadelaide.invoices.charges.GstRegistration.UNREGISTERED)
                records.put(
                    JSONObject().put("id", id).put("number", data.optString("number")).put("status", "Draft").put("data", data)
                        .put("totals", JSONObject().put("subtotal", b.subtotal).put("gst", b.gst).put("total", b.total).put("paid", "0.00").put("balance", b.total))
                )
            }
            return JobsResult.Success(
                JSONObject()
                    .put("config", JSONObject().put("gst", "unregistered").put("defaultTax", "none"))
                    .put("customers", JSONArray())
                    .put("records", records)
            )
        }

        override suspend fun updateInvoiceDraft(id: String, input: JSONObject): JobsResult<String> {
            val old = demoDrafts[id] ?: return JobsResult.Failure("Invoice not found.")
            demoDrafts[id] = JSONObject(input.toString()).put("number", old.optString("number")).put("customerId", old.optString("customerId"))
            return JobsResult.Success(JSONObject().put("id", id).toString())
        }

        override suspend fun notificationPreferences(): JobsResult<Map<NotificationCategory, Boolean>> =
            JobsResult.Success(prefs)

        override suspend fun savePreferences(prefs: Map<NotificationCategory, Boolean>): JobsResult<String> {
            this.prefs = prefs
            return JobsResult.Success("ok")
        }

        override suspend fun saveInvoiceDraft(input: JSONObject, newCustomer: JSONObject?): JobsResult<String> {
            val id = "demo-draft-${UUID.randomUUID().toString().take(6)}"
            val customerId = input.optString("customerId").ifBlank { "demo-customer-${demoDrafts.size + 1}" }
            demoDrafts[id] = JSONObject(input.toString()).put("number", "DEMO-INV-${100 + demoDrafts.size}").put("customerId", customerId)
            return JobsResult.Success(JSONObject().put("id", id).toString())
        }

        override suspend fun assignJob(
            id: String,
            staffAssignments: List<Triple<String?, String, String>>,
            vehicleId: String?,
            truck: String?,
            travelNotes: String,
            dispatchNotes: String,
            overrideReason: String?
        ): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx < 0) return JobsResult.Failure("Job not found")
            val cur = jobs[idx]
            val details = staffAssignments.map { (sid, name, role) -> JobAssignment(sid, name, role, "confirmed") }
            val resolvedTruck = truck?.takeIf { it.isNotBlank() } ?: cur.truck
            val missing = buildList {
                if (resolvedTruck.isNullOrBlank()) add("truck")
                if (details.isEmpty()) add("crew")
            }
            jobs[idx] = cur.copy(
                truck = resolvedTruck,
                vehicleId = vehicleId ?: cur.vehicleId,
                assignees = details.map { it.assignee },
                staffIds = details.mapNotNull { it.staffId },
                assignmentDetails = details,
                travelNotes = travelNotes,
                dispatchNotes = dispatchNotes,
                missingInfo = missing,
                bookingStatus = if (missing.isEmpty()) BookingStatus.CONFIRMED else cur.bookingStatus
            )
            return JobsResult.Success("ok")
        }

        override suspend fun rescheduleJob(id: String, startIso: String, endIso: String, reason: String, overrideReason: String?): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx < 0) return JobsResult.Failure("Job not found")
            val start = runCatching { Instant.parse(startIso) }.getOrNull()
            val end = runCatching { Instant.parse(endIso) }.getOrNull()
            if (start != null && end != null) {
                jobs[idx] = jobs[idx].copy(appScheduledStart = start, appScheduledEnd = end)
            }
            return JobsResult.Success("ok")
        }

        override suspend fun setPriority(id: String, priority: JobPriority): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) jobs[idx] = jobs[idx].copy(priority = priority)
            return JobsResult.Success("ok")
        }

        override suspend fun cancelBooking(id: String, reason: String): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) jobs[idx] = jobs[idx].copy(cancelled = true)
            return JobsResult.Success("ok")
        }

        override suspend fun saveStops(id: String, stops: List<StopDraft>): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) {
                jobs[idx] = jobs[idx].copy(
                    stops = stops.mapIndexed { i, s -> JobStop("stop-${UUID.randomUUID().toString().take(6)}", i, s.kind, s.address, s.contactName, s.contactPhone, s.notes, null, null) }
                )
            }
            return JobsResult.Success("ok")
        }

        override suspend fun stopEvent(id: String, stopId: String, event: String): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val now = Instant.now()
                jobs[idx] = jobs[idx].copy(
                    stops = jobs[idx].stops.map { s ->
                        if (s.id != stopId) s else if (event == "arrived") s.copy(arrivedAt = s.arrivedAt ?: now) else s.copy(completedAt = s.completedAt ?: now)
                    }
                )
            }
            return JobsResult.Success("ok")
        }

        override suspend fun recordCrewEvent(
            id: String,
            memberName: String,
            eventType: String,
            customerAcknowledged: Boolean,
            acknowledgmentName: String,
            notes: String,
            at: Instant?
        ): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val ev = CrewEventItem("ce-${UUID.randomUUID().toString().take(6)}", memberName, eventType, at ?: Instant.now(), customerAcknowledged, acknowledgmentName, notes)
                jobs[idx] = jobs[idx].copy(crewEvents = jobs[idx].crewEvents + ev)
            }
            return JobsResult.Success("ok")
        }

        override suspend fun fetchInventory(id: String): JobsResult<JobInventoryState> =
            JobsResult.Success(inventories[id] ?: JobInventoryState(emptyList(), emptyList(), emptyList()))

        override suspend fun addRoom(id: String, name: String): JobsResult<String> {
            val cur = inventories[id] ?: JobInventoryState(emptyList(), emptyList(), emptyList())
            val next = cur.copy(rooms = cur.rooms + InventoryRoom("room-${UUID.randomUUID().toString().take(6)}", name, cur.rooms.size, ""))
            inventories[id] = next
            return JobsResult.Success("ok")
        }

        override suspend fun saveInventoryItem(id: String, item: InventoryItem): JobsResult<String> {
            val cur = inventories[id] ?: JobInventoryState(emptyList(), emptyList(), emptyList())
            val stored = if (item.id.isBlank()) item.copy(id = "item-${UUID.randomUUID().toString().take(6)}") else item
            val nextItems = if (cur.items.any { it.id == stored.id }) cur.items.map { if (it.id == stored.id) stored else it } else cur.items + stored
            inventories[id] = cur.copy(items = nextItems)
            return JobsResult.Success("ok")
        }

        override suspend fun scanBarcode(id: String, barcode: String, status: InventoryStatus, note: String): JobsResult<String> {
            val cur = inventories[id] ?: return JobsResult.Success("ok")
            inventories[id] = cur.copy(
                items = cur.items.map { if (it.barcode.equals(barcode, ignoreCase = true)) it.copy(status = status, exceptionNote = note) else it }
            )
            return JobsResult.Success("ok")
        }

        override suspend fun saveConditionReport(id: String, report: ConditionReportItem): JobsResult<String> {
            val idx = jobs.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val saved = report.copy(id = report.id.ifBlank { "cond-${UUID.randomUUID().toString().take(6)}" })
                jobs[idx] = jobs[idx].copy(conditionReports = jobs[idx].conditionReports + saved)
            }
            return JobsResult.Success("ok")
        }

        override suspend fun uploadPhoto(id: String, phase: String, caption: String, imageBase64: String, inventoryItemId: String?, idempotencyKey: String?): JobsResult<String> =
            JobsResult.Success("ok")

        override suspend fun respondAssignment(id: String, decision: String, note: String): JobsResult<String> = JobsResult.Success("ok")
        override suspend fun approveAssignment(id: String, staffId: String?, assignee: String, decision: String, note: String): JobsResult<String> = JobsResult.Success("ok")
    }

    /** Isolated in-memory InvoiceApiRepository allowing interactive create/pay/void/duplicate in preview mode. */
    private class DemoInvoiceRepositoryImpl : InvoiceApiRepository() {
        private val invoices = mutableListOf<InvoiceSummary>()
        private val customers = demoCustomers.toMutableList()
        private var nextInvoiceSeq = 2608

        init {
            seedInvoices()
        }

        private fun seedInvoices() {
            val d = today()
            invoices.clear()
            invoices += listOf(
                InvoiceSummary(
                    id = "demo-inv-1",
                    number = "INV-2603",
                    customerName = "Eleanor & David Thornton",
                    customerAddress = "42 Osmond Terrace, Norwood SA 5067",
                    issuedDate = d.minusDays(9).toString(),
                    dueDate = d.minusDays(2).toString(),
                    status = InvoiceStatus.PAID,
                    servicesDescription = "4BR Residential Move + Baby Grand Piano Handling · 16T Truck (3 Movers)",
                    totalAmount = BigDecimal("1420.00"),
                    balanceAmount = BigDecimal.ZERO,
                    gstAmount = BigDecimal("129.09"),
                    paidAmount = BigDecimal("1420.00"),
                    subtotalAmount = BigDecimal("1290.91"),
                    payments = listOf(InvoicePaymentRecord("1420.00", d.minusDays(6).toString(), "OSKO-THORNTON", "Paid in full")),
                    pickup = "42 Osmond Tce, Norwood SA",
                    delivery = "18 Esplanade, Brighton SA"
                ),
                InvoiceSummary(
                    id = "demo-inv-2",
                    number = "INV-2604",
                    customerName = "Harbourside Architecture Studio",
                    customerAddress = "118 Jetty Road, Glenelg SA 5045",
                    issuedDate = d.minusDays(3).toString(),
                    dueDate = d.plusDays(4).toString(),
                    status = InvoiceStatus.ISSUED,
                    servicesDescription = "Commercial Studio Fit-Out Relocation · Glenelg to Adelaide CBD",
                    totalAmount = BigDecimal("1650.00"),
                    balanceAmount = BigDecimal("1650.00"),
                    gstAmount = BigDecimal("150.00"),
                    paidAmount = BigDecimal.ZERO,
                    subtotalAmount = BigDecimal("1500.00"),
                    pickup = "118 Jetty Rd, Glenelg SA",
                    delivery = "220 Franklin St, Adelaide SA"
                ),
                InvoiceSummary(
                    id = "demo-inv-3",
                    number = "INV-2601",
                    customerName = "Bayside Medical Consulting",
                    customerAddress = "245 Seaview Road, Henley Beach SA 5022",
                    issuedDate = d.minusDays(19).toString(),
                    dueDate = d.minusDays(5).toString(),
                    status = InvoiceStatus.OVERDUE,
                    servicesDescription = "Medical Suite Relocation & Specialist Joinery Wrapping",
                    totalAmount = BigDecimal("1485.00"),
                    balanceAmount = BigDecimal("1485.00"),
                    gstAmount = BigDecimal("135.00"),
                    paidAmount = BigDecimal.ZERO,
                    subtotalAmount = BigDecimal("1350.00"),
                    pickup = "245 Seaview Rd, Henley Beach SA",
                    delivery = "90 King William St, Adelaide SA"
                ),
                InvoiceSummary(
                    id = "demo-inv-4",
                    number = "INV-2605",
                    customerName = "Liam & Hannah Gallagher",
                    customerAddress = "88 O'Connell Street, North Adelaide SA 5006",
                    issuedDate = d.minusDays(2).toString(),
                    dueDate = d.plusDays(3).toString(),
                    status = InvoiceStatus.PARTIALLY_PAID,
                    servicesDescription = "Interstate Dedicated Express · Adelaide to St Kilda VIC",
                    totalAmount = BigDecimal("3480.00"),
                    balanceAmount = BigDecimal("1740.00"),
                    gstAmount = BigDecimal("316.36"),
                    paidAmount = BigDecimal("1740.00"),
                    subtotalAmount = BigDecimal("3163.64"),
                    payments = listOf(InvoicePaymentRecord("1740.00", d.minusDays(1).toString(), "EFT-GALLAGHER-50", "50% booking deposit")),
                    pickup = "88 O'Connell St, North Adelaide SA",
                    delivery = "142 Fitzroy St, St Kilda VIC"
                ),
                InvoiceSummary(
                    id = "demo-inv-5",
                    number = "INV-2606",
                    customerName = "Kensington Wine Cellars Pty Ltd",
                    customerAddress = "14 King William Road, Unley SA 5061",
                    issuedDate = d.toString(),
                    dueDate = d.plusDays(7).toString(),
                    status = InvoiceStatus.DRAFT,
                    servicesDescription = "Unley to Norwood Cellar & Display Shelving Transfer (8T Express)",
                    totalAmount = BigDecimal("790.00"),
                    balanceAmount = BigDecimal("790.00"),
                    gstAmount = BigDecimal("71.82"),
                    paidAmount = BigDecimal.ZERO,
                    subtotalAmount = BigDecimal("718.18"),
                    pickup = "14 King William Rd, Unley SA",
                    delivery = "32 Magill Rd, Norwood SA"
                ),
                InvoiceSummary(
                    id = "demo-inv-6",
                    number = "INV-2599",
                    customerName = "Priya Subramanian",
                    customerAddress = "19 Greenhill Road, Burnside SA 5066",
                    issuedDate = d.minusDays(14).toString(),
                    dueDate = d.minusDays(7).toString(),
                    status = InvoiceStatus.PAID,
                    servicesDescription = "Pre-Pack Cartons (Bundle of 20) & Fine Art Crating Prep",
                    totalAmount = BigDecimal("540.00"),
                    balanceAmount = BigDecimal.ZERO,
                    gstAmount = BigDecimal("49.09"),
                    paidAmount = BigDecimal("540.00"),
                    subtotalAmount = BigDecimal("490.91"),
                    payments = listOf(InvoicePaymentRecord("540.00", d.minusDays(12).toString(), "CARD-SUBRAMANIAN", "Settled on delivery")),
                    pickup = "19 Greenhill Rd, Burnside SA",
                    delivery = "62 Tynte St, North Adelaide SA"
                )
            )
        }

        override suspend fun fetchInvoices(): InvoiceRepositoryResult<InvoicesSnapshot> =
            InvoiceRepositoryResult.Success(
                InvoicesSnapshot(
                    invoices = invoices.toList(),
                    customers = customers.toList(),
                    config = WorkspaceCompanyConfig(
                        terms = "Payment due within 7 days via EFT or card. Preview demo configuration.",
                        defaultTax = "inclusive",
                        gstStatus = "registered"
                    )
                )
            )

        override suspend fun createInvoice(request: CreateInvoiceRequest, config: WorkspaceCompanyConfig): InvoiceRepositoryResult<String> {
            val id = "demo-inv-${UUID.randomUUID().toString().take(6)}"
            val number = "INV-${nextInvoiceSeq++}"
            val extrasTotal = request.extraItems.fold(BigDecimal.ZERO) { acc, item ->
                val qty = item.quantity.toBigDecimalOrNull() ?: BigDecimal.ONE
                val rate = item.rate.toBigDecimalOrNull() ?: BigDecimal.ZERO
                val line = qty.multiply(rate)
                if (item.discount) acc.subtract(line) else acc.add(line)
            }
            val total = request.totalAmount.add(extrasTotal).coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            val gst = total.divide(BigDecimal("11"), 2, RoundingMode.HALF_UP)
            val subtotal = total.subtract(gst)
            val status = if (request.issueImmediately) InvoiceStatus.ISSUED else InvoiceStatus.DRAFT
            invoices.add(
                0,
                InvoiceSummary(
                    id = id,
                    number = number,
                    customerName = request.customerName,
                    customerAddress = request.customerAddress,
                    issuedDate = request.issuedDate,
                    dueDate = request.dueDate,
                    status = status,
                    servicesDescription = request.servicesPerformed,
                    totalAmount = total,
                    balanceAmount = total,
                    gstAmount = gst,
                    paidAmount = BigDecimal.ZERO,
                    subtotalAmount = subtotal,
                    pickup = request.pickup,
                    delivery = request.delivery
                )
            )
            return InvoiceRepositoryResult.Success(id)
        }

        override suspend fun recordPayment(
            invoiceId: String,
            amount: String,
            date: String,
            reference: String,
            notes: String,
            requestId: String,
            identicalPaymentReason: String?
        ): InvoiceRepositoryResult<String> {
            val idx = invoices.indexOfFirst { it.id == invoiceId }
            if (idx < 0) return InvoiceRepositoryResult.ServerError("Invoice not found")
            val cur = invoices[idx]
            val pay = amount.toBigDecimalOrNull()?.setScale(2, RoundingMode.HALF_UP) ?: BigDecimal.ZERO
            val newPaid = cur.paidAmount.add(pay).min(cur.totalAmount)
            val newBal = cur.totalAmount.subtract(newPaid).coerceAtLeast(BigDecimal.ZERO)
            val newStatus = if (newBal.compareTo(BigDecimal.ZERO) == 0) InvoiceStatus.PAID else InvoiceStatus.PARTIALLY_PAID
            invoices[idx] = cur.copy(
                paidAmount = newPaid,
                balanceAmount = newBal,
                status = newStatus,
                payments = cur.payments + InvoicePaymentRecord(pay.toPlainString(), date, reference.ifBlank { "DEMO-EFT" }, notes)
            )
            return InvoiceRepositoryResult.Success(invoiceId)
        }

        override suspend fun markPaid(
            invoiceId: String,
            date: String,
            reference: String,
            identicalPaymentReason: String?,
            requestId: String?
        ): InvoiceRepositoryResult<String> {
            val idx = invoices.indexOfFirst { it.id == invoiceId }
            if (idx < 0) return InvoiceRepositoryResult.ServerError("Invoice not found")
            val cur = invoices[idx]
            val remaining = cur.balanceAmount
            invoices[idx] = cur.copy(
                paidAmount = cur.totalAmount,
                balanceAmount = BigDecimal.ZERO,
                status = InvoiceStatus.PAID,
                payments = cur.payments + InvoicePaymentRecord(remaining.toPlainString(), date, reference.ifBlank { "DEMO-SETTLED" }, "Marked paid in preview")
            )
            return InvoiceRepositoryResult.Success(invoiceId)
        }

        override suspend fun voidInvoice(invoiceId: String): InvoiceRepositoryResult<String> {
            val idx = invoices.indexOfFirst { it.id == invoiceId }
            if (idx >= 0) invoices[idx] = invoices[idx].copy(status = InvoiceStatus.VOID, balanceAmount = BigDecimal.ZERO)
            return InvoiceRepositoryResult.Success(invoiceId)
        }

        override suspend fun duplicateInvoice(invoiceId: String): InvoiceRepositoryResult<String> {
            val cur = invoices.firstOrNull { it.id == invoiceId } ?: return InvoiceRepositoryResult.ServerError("Invoice not found")
            val copyId = "demo-inv-${UUID.randomUUID().toString().take(6)}"
            invoices.add(
                0,
                cur.copy(
                    id = copyId,
                    number = "INV-${nextInvoiceSeq++}",
                    status = InvoiceStatus.DRAFT,
                    paidAmount = BigDecimal.ZERO,
                    balanceAmount = cur.totalAmount,
                    payments = emptyList(),
                    issuedDate = today().toString()
                )
            )
            return InvoiceRepositoryResult.Success(copyId)
        }
    }
}

/**
 * Delegating [JobsGateway] that routes to the live production [JobsApi] by default and only switches
 * to the isolated in-memory [PreviewDemoRepository] when debug preview mode is explicitly active.
 */
class SwitchableJobsGateway(
    private val live: JobsGateway,
    private val demo: JobsGateway,
    private val isDemoActive: () -> Boolean
) : JobsGateway {
    private fun active(): JobsGateway = if (PreviewDemoRepository.isAvailable && isDemoActive()) demo else live

    override suspend fun snapshot(): JobsResult<JobsSnapshot> = active().snapshot()
    override suspend fun detail(id: String): JobsResult<Job> = active().detail(id)
    override suspend fun sync(): JobsResult<String> = active().sync()
    override suspend fun act(id: String, action: String): JobsResult<String> = active().act(id, action)
    override suspend fun correct(id: String, field: String, atIso: String, reason: String): JobsResult<String> = active().correct(id, field, atIso, reason)
    override suspend fun signoff(id: String, customerName: String, pngBase64: String): JobsResult<String> = active().signoff(id, customerName, pngBase64)
    override suspend fun signoff(id: String, customerName: String, pngBase64: String, chargesAcknowledged: Boolean, damageNotes: String, outstandingItems: String): JobsResult<String> =
        active().signoff(id, customerName, pngBase64, chargesAcknowledged, damageNotes, outstandingItems)
    override suspend fun skipSignoff(id: String, reason: String): JobsResult<String> = active().skipSignoff(id, reason)
    override suspend fun skipSignoff(id: String, reason: String, damageNotes: String, outstandingItems: String): JobsResult<String> =
        active().skipSignoff(id, reason, damageNotes, outstandingItems)
    override suspend fun invoiceDraft(id: String): JobsResult<JSONObject> = active().invoiceDraft(id)
    override suspend fun notificationPreferences(): JobsResult<Map<NotificationCategory, Boolean>> = active().notificationPreferences()
    override suspend fun savePreferences(prefs: Map<NotificationCategory, Boolean>): JobsResult<String> = active().savePreferences(prefs)
    override suspend fun saveInvoiceDraft(input: JSONObject, newCustomer: JSONObject?): JobsResult<String> = active().saveInvoiceDraft(input, newCustomer)
    override suspend fun invoiceRecords(): JobsResult<JSONObject> = active().invoiceRecords()
    override suspend fun updateInvoiceDraft(id: String, input: JSONObject): JobsResult<String> = active().updateInvoiceDraft(id, input)
    override suspend fun assignJob(id: String, staffAssignments: List<Triple<String?, String, String>>, vehicleId: String?, truck: String?, travelNotes: String, dispatchNotes: String, overrideReason: String?): JobsResult<String> =
        active().assignJob(id, staffAssignments, vehicleId, truck, travelNotes, dispatchNotes, overrideReason)
    override suspend fun rescheduleJob(id: String, startIso: String, endIso: String, reason: String, overrideReason: String?): JobsResult<String> =
        active().rescheduleJob(id, startIso, endIso, reason, overrideReason)
    override suspend fun setPriority(id: String, priority: JobPriority): JobsResult<String> = active().setPriority(id, priority)
    override suspend fun cancelBooking(id: String, reason: String): JobsResult<String> = active().cancelBooking(id, reason)
    override suspend fun saveStops(id: String, stops: List<StopDraft>): JobsResult<String> = active().saveStops(id, stops)
    override suspend fun stopEvent(id: String, stopId: String, event: String): JobsResult<String> = active().stopEvent(id, stopId, event)
    override suspend fun recordCrewEvent(id: String, memberName: String, eventType: String, customerAcknowledged: Boolean, acknowledgmentName: String, notes: String, at: Instant?): JobsResult<String> =
        active().recordCrewEvent(id, memberName, eventType, customerAcknowledged, acknowledgmentName, notes, at)
    override suspend fun fetchInventory(id: String): JobsResult<JobInventoryState> = active().fetchInventory(id)
    override suspend fun addRoom(id: String, name: String): JobsResult<String> = active().addRoom(id, name)
    override suspend fun saveInventoryItem(id: String, item: InventoryItem): JobsResult<String> = active().saveInventoryItem(id, item)
    override suspend fun scanBarcode(id: String, barcode: String, status: InventoryStatus, note: String): JobsResult<String> =
        active().scanBarcode(id, barcode, status, note)
    override suspend fun saveConditionReport(id: String, report: ConditionReportItem): JobsResult<String> = active().saveConditionReport(id, report)
    override suspend fun uploadPhoto(id: String, phase: String, caption: String, imageBase64: String, inventoryItemId: String?, idempotencyKey: String?): JobsResult<String> =
        active().uploadPhoto(id, phase, caption, imageBase64, inventoryItemId, idempotencyKey)
    override suspend fun respondAssignment(id: String, decision: String, note: String): JobsResult<String> = active().respondAssignment(id, decision, note)
    override suspend fun approveAssignment(id: String, staffId: String?, assignee: String, decision: String, note: String): JobsResult<String> =
        active().approveAssignment(id, staffId, assignee, decision, note)
}

/**
 * Delegating [InvoiceApiRepository] that routes to production by default and switches to the
 * isolated in-memory demo repository only when debug preview mode is active.
 */
class SwitchableInvoiceRepository(
    private val live: InvoiceApiRepository,
    private val demo: InvoiceApiRepository,
    private val isDemoActive: () -> Boolean
) : InvoiceApiRepository() {
    private fun active(): InvoiceApiRepository = if (PreviewDemoRepository.isAvailable && isDemoActive()) demo else live

    override suspend fun fetchInvoices(): InvoiceRepositoryResult<InvoicesSnapshot> = active().fetchInvoices()
    override suspend fun createInvoice(request: CreateInvoiceRequest, config: WorkspaceCompanyConfig): InvoiceRepositoryResult<String> =
        active().createInvoice(request, config)
    override suspend fun recordPayment(invoiceId: String, amount: String, date: String, reference: String, notes: String, requestId: String, identicalPaymentReason: String?): InvoiceRepositoryResult<String> =
        active().recordPayment(invoiceId, amount, date, reference, notes, requestId, identicalPaymentReason)
    override suspend fun markPaid(invoiceId: String, date: String, reference: String, identicalPaymentReason: String?, requestId: String?): InvoiceRepositoryResult<String> =
        active().markPaid(invoiceId, date, reference, identicalPaymentReason, requestId)
    override suspend fun voidInvoice(invoiceId: String): InvoiceRepositoryResult<String> = active().voidInvoice(invoiceId)
    override suspend fun duplicateInvoice(invoiceId: String): InvoiceRepositoryResult<String> = active().duplicateInvoice(invoiceId)
}
