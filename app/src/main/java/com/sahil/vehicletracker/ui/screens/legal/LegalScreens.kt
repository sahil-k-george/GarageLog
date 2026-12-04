package com.sahil.vehicletracker.ui.screens.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.sahil.vehicletracker.BuildConfig
import com.sahil.vehicletracker.ui.components.GarageCard
import com.sahil.vehicletracker.ui.components.StatusBadge
import com.sahil.vehicletracker.ui.components.StatusTone

@Composable
fun LegalHubScreen(
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDisclaimer: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenLicences: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LegalNavItem(
            icon = Icons.Rounded.Gavel,
            title = "Terms & Conditions",
            subtitle = "Usage terms, responsibilities, and governing law",
            onClick = onOpenTerms
        )
        LegalNavItem(
            icon = Icons.Rounded.PrivacyTip,
            title = "Privacy Policy",
            subtitle = "Local storage, permissions, and optional integrations",
            onClick = onOpenPrivacy
        )
        LegalNavItem(
            icon = Icons.Rounded.Warning,
            title = "Application Disclaimer",
            subtitle = "Organisational scope, compliance, and reminder notice",
            onClick = onOpenDisclaimer
        )
        LegalNavItem(
            icon = Icons.Rounded.VerifiedUser,
            title = "Credits & Acknowledgements",
            subtitle = "Contributors, illustrations, and ecosystem",
            onClick = onOpenCredits
        )
        LegalNavItem(
            icon = Icons.Rounded.Code,
            title = "Open-Source Licences",
            subtitle = "Third-party libraries and licence attributions",
            onClick = onOpenLicences
        )
        LegalNavItem(
            icon = Icons.Rounded.Info,
            title = "About GarageLog",
            subtitle = "Version, build number, and publisher details",
            onClick = onOpenAbout
        )
        LegalNavItem(
            icon = Icons.Rounded.SupportAgent,
            title = "Contact & Support",
            subtitle = "Support channels and troubleshooting tips",
            onClick = onOpenSupport
        )
    }
}

@Composable
private fun LegalNavItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GarageCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LegalDocumentScreen(
    sections: List<LegalSection>,
    subtitleBanner: String? = LegalContent.LAST_UPDATED_LABEL,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!subtitleBanner.isNullOrBlank()) {
            item {
                StatusBadge(text = subtitleBanner, tone = StatusTone.NEUTRAL)
            }
        }
        items(sections) { section ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = section.heading,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun OpenSourceLicencesScreen(
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "GarageLog incorporates the following open-source libraries, listed with their active build versions and licences.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(LegalContent.openSourceLibraries, key = { it.name }) { lib ->
            GarageCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lib.name, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${lib.group} • v${lib.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(text = lib.license, tone = StatusTone.NEUTRAL)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("GarageLog", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Local-first multi-vehicle management for individuals and families. Track vehicle profiles, document expiries, maintenance schedules, service records, and odometer history without mandatory accounts or cloud storage.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Publisher & Attribution", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = LegalContent.PUBLISHER_PLACEHOLDER,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Text("Official Links", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                text = LegalContent.WEBSITE_PLACEHOLDER,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ContactSupportScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Support Channels", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Text("Email", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(LegalContent.SUPPORT_EMAIL_PLACEHOLDER, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Text("Website / Issue Tracker", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(LegalContent.WEBSITE_PLACEHOLDER, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Note: Publisher contact details above are placeholders to be confirmed prior to public store distribution.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        GarageCard(modifier = Modifier.fillMaxWidth()) {
            Text("Before Requesting Support", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "• Include your app version (${BuildConfig.VERSION_NAME}, build ${BuildConfig.VERSION_CODE}), device model, and Android version.\n" +
                    "• Describe the steps that led to the issue.\n" +
                    "• Do not attach personal vehicle registration certificates, insurance policies, or private documents to support emails.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
