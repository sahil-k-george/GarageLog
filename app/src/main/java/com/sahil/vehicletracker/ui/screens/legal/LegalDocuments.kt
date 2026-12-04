package com.sahil.vehicletracker.ui.screens.legal

data class LegalSection(
    val heading: String,
    val body: String
)

data class OpenSourceLibrary(
    val name: String,
    val version: String,
    val license: String,
    val group: String
)

object LegalContent {

    const val PUBLISHER_PLACEHOLDER = "[Publisher / Legal Entity Name — Pending Confirmation]"
    const val SUPPORT_EMAIL_PLACEHOLDER = "[Support Email — Pending Confirmation]"
    const val WEBSITE_PLACEHOLDER = "[Official Website / Support URL — Pending Confirmation]"
    const val ADDRESS_PLACEHOLDER = "[Registered Business Address — Pending Confirmation]"
    const val JURISDICTION_PLACEHOLDER = "[Applicable Governing Law & Jurisdiction (e.g., India) — Pending Legal Review]"
    const val LAST_UPDATED_LABEL = "Draft for Legal Review — Version 2.0"

    val termsSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Application Purpose",
            body = "GarageLog is a personal and family vehicle management utility designed to help you organize vehicle profiles, document expiry dates, maintenance schedules, service history, and odometer readings locally on your device."
        ),
        LegalSection(
            heading = "2. User Responsibilities & Acceptable Use",
            body = "You are solely responsible for the accuracy, completeness, and legality of all vehicle details, document numbers, dates, odometer entries, and attachments you store in the application. You agree to use GarageLog only for lawful personal or household record-keeping purposes."
        ),
        LegalSection(
            heading = "3. Accuracy of Information & Reminder Limitations",
            body = "Status indicators and reminders are computed strictly from the dates, intervals, and odometer readings you enter. Android background scheduling (WorkManager) and device battery optimization settings may delay, defer, or suppress notifications. Do not rely exclusively on GarageLog alerts for statutory renewals or safety-critical servicing."
        ),
        LegalSection(
            heading = "4. Optional External Calendar Integration",
            body = "If you choose to enable Android Calendar integration (when available), GarageLog creates, updates, or removes calendar events only for the categories you select in your chosen device calendar. Synchronisation across devices depends on your device's calendar provider and account settings, not on GarageLog."
        ),
        LegalSection(
            heading = "5. Optional Online Image Retrieval",
            body = "Online vehicle model image lookup is strictly optional and disabled by default. When you explicitly enable or trigger it, GarageLog queries Wikimedia Commons using only the vehicle manufacturer, model, and category—never your registration number, nickname, documents, or maintenance records."
        ),
        LegalSection(
            heading = "6. Intellectual Property",
            body = "The GarageLog application name, user interface design, bundled illustrations, and source code remain the intellectual property of $PUBLISHER_PLACEHOLDER, subject to the open-source licences listed in the Open-Source Licences section. User-uploaded photos and documents remain your property."
        ),
        LegalSection(
            heading = "7. Application Updates",
            body = "Updates may introduce new features, schema migrations, or bug fixes. While reasonable care is taken to preserve local data across updates, you are encouraged to create periodic local backups before major updates."
        ),
        LegalSection(
            heading = "8. Limitation of Liability",
            body = "To the maximum extent permitted by applicable law, GarageLog is provided on an \"as is\" and \"as available\" basis. Nothing in these terms excludes or limits any liability that cannot lawfully be excluded or limited under applicable consumer protection or statutory law. Subject to the foregoing, the publisher is not liable for indirect, incidental, or consequential losses arising from missed reminders, inaccurate user entries, or device/OS restrictions."
        ),
        LegalSection(
            heading = "9. Changes to Terms",
            body = "These Terms & Conditions may be updated alongside future application releases. Continued use of the application after an update constitutes acceptance of the revised terms."
        ),
        LegalSection(
            heading = "10. Governing Law & Dispute Handling",
            body = "These terms are governed by $JURISDICTION_PLACEHOLDER. This document is prepared for review by a qualified legal professional familiar with applicable distribution jurisdictions, including India where relevant, prior to public release."
        )
    )

    val privacySections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Overview",
            body = "GarageLog is built with a local-first architecture. All core features work without internet connectivity, user accounts, or application-owned cloud servers. However, optional external features (such as online vehicle image lookup or Android Calendar integration) interact with external providers when you explicitly enable them."
        ),
        LegalSection(
            heading = "2. Information Stored Locally",
            body = "Vehicle profiles (nicknames, make, model, registration numbers, fuel type, odometer readings, notes), document metadata (types, numbers, issue/expiry dates), maintenance schedules, service records, and notification preferences are stored locally on your device in an app-private Room (SQLite) database and Jetpack DataStore."
        ),
        LegalSection(
            heading = "3. Attachment Storage",
            body = "Photos and PDF documents you attach are copied via Android's Storage Access Framework into app-private internal storage and are never uploaded to any GarageLog server."
        ),
        LegalSection(
            heading = "4. Device Permissions",
            body = "• Notifications (POST_NOTIFICATIONS): Used to display local document expiry and maintenance reminders.\n" +
                "• Boot Completed (RECEIVE_BOOT_COMPLETED): Used to reschedule local reminders after device reboot or time changes.\n" +
                "• Internet (INTERNET): Used solely when you explicitly enable or trigger optional online vehicle model image lookup.\n" +
                "• Calendar (READ_CALENDAR / WRITE_CALENDAR, when enabled in V2): Optional runtime permissions used only to manage your chosen reminder events in Android Calendar."
        ),
        LegalSection(
            heading = "5. Optional Online Image Requests",
            body = "If you opt in to Online Vehicle Image Lookup, GarageLog sends HTTP requests to the Wikimedia Commons MediaWiki API containing only the manufacturer, model, and vehicle category keywords. No registration numbers, personal names, document details, or maintenance records are transmitted. Selected images are cached locally with attribution."
        ),
        LegalSection(
            heading = "6. Backups & Exported Files",
            body = "Local backups and PDF/CSV exports (when used) are written only to locations you explicitly choose via Android's Storage Access Framework or shared through your chosen app. You are responsible for safeguarding exported or backed-up files."
        ),
        LegalSection(
            heading = "7. Data Deletion",
            body = "You can delete individual vehicles, documents, attachments, or records inside the app at any time. Deleting a vehicle removes its associated database records and local attachment files. Uninstalling the app removes app-private data (subject to your device's Android Backup settings)."
        ),
        LegalSection(
            heading = "8. Third-Party Libraries & Services",
            body = "GarageLog uses standard AndroidX and Kotlin libraries locally on-device. When optional online image lookup is used, Wikimedia Commons is contacted subject to Wikimedia's privacy policy and terms of use."
        ),
        LegalSection(
            heading = "9. Contact Information",
            body = "For privacy questions or publisher inquiries, contact: $SUPPORT_EMAIL_PLACEHOLDER ($PUBLISHER_PLACEHOLDER, $ADDRESS_PLACEHOLDER)."
        )
    )

    val disclaimerSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "Organisational Tool Only",
            body = "GarageLog is strictly a personal tracking and organisational tool. It is not a diagnostic system, compliance authority, or certified inspection service."
        ),
        LegalSection(
            heading = "No Certification of Roadworthiness or Legal Compliance",
            body = "Tracking a document (such as Insurance, PUCC, Registration Certificate, Road Tax, or Fitness Certificate) in GarageLog does not certify vehicle roadworthiness or guarantee legal compliance. You must independently verify all expiry dates, policy terms, and regulatory requirements with official authorities and service providers."
        ),
        LegalSection(
            heading = "Manufacturer Schedules & Professional Advice",
            body = "GarageLog does not replace your vehicle manufacturer's owner manual or maintenance recommendations, and it does not provide professional mechanical, automotive, or legal advice. Always consult a qualified mechanic or legal professional for mechanical or regulatory decisions."
        ),
        LegalSection(
            heading = "Local Laws & Notification Delivery",
            body = "You are solely responsible for complying with applicable local traffic, registration, emissions, and insurance laws. Local notifications may be delayed, blocked, or missed due to device power-saving modes, OS restrictions, or disabled permissions."
        )
    )

    val creditsSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "Application & Design",
            body = "GarageLog is developed for local-first multi-vehicle management on Android using Kotlin and Jetpack Compose.\n\nPublisher Attribution: $PUBLISHER_PLACEHOLDER"
        ),
        LegalSection(
            heading = "Bundled Vehicle Illustrations",
            body = "Category fallback illustrations (Car, Two-Wheeler, Electric Vehicle, Other Four-Wheeler) are original vector assets bundled directly with the application."
        ),
        LegalSection(
            heading = "Optional Online Vehicle Imagery",
            body = "When enabled by the user, vehicle model image searches query Wikimedia Commons. Each retrieved image retains its original creator and Creative Commons / open licence attribution displayed alongside the vehicle."
        ),
        LegalSection(
            heading = "Platform & Open-Source Ecosystem",
            body = "Built on the Android Open Source Project (AOSP), AndroidX Jetpack libraries, Material Design 3, and Kotlin."
        )
    )

    val openSourceLibraries: List<OpenSourceLibrary> = listOf(
        OpenSourceLibrary("Kotlin Standard Library", "2.2.10", "Apache License 2.0", "JetBrains"),
        OpenSourceLibrary("Kotlinx Coroutines Android", "1.10.1", "Apache License 2.0", "JetBrains"),
        OpenSourceLibrary("AndroidX Core KTX", "1.15.0", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX Lifecycle (Runtime & ViewModel Compose)", "2.8.7", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX Activity Compose", "1.10.1", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("Jetpack Compose BOM (UI, Graphics, Material 3, Icons)", "2025.02.00", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX Navigation Compose", "2.8.8", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX Room (Runtime, KTX, Compiler)", "2.7.0", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX DataStore Preferences", "1.1.3", "Apache License 2.0", "Android Jetpack"),
        OpenSourceLibrary("AndroidX WorkManager", "2.10.0", "Apache License 2.0", "Android Jetpack")
    )
}
