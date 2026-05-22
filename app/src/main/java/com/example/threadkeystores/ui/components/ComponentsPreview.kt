package com.example.threadkeystores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.threadkeystores.ui.theme.ThreadKeystoresTheme

/**
 * Gallery preview — one tap of "Split"/"Design" in Android Studio shows every
 * shared component on a single canvas. Real data values pulled from the Amazon
 * Echo border router (CLAUDE.md).
 */
@Preview(
    name = "Components — light",
    showBackground = true,
    backgroundColor = 0xFFF4F6FA,
    widthDp = 412,
    heightDp = 1600,
)
@Composable
private fun ComponentsGalleryLight() {
    ThreadKeystoresTheme(darkTheme = false) { Gallery() }
}

@Preview(
    name = "Components — dark",
    showBackground = true,
    backgroundColor = 0xFF0A1424,
    widthDp = 412,
    heightDp = 1600,
)
@Composable
private fun ComponentsGalleryDark() {
    ThreadKeystoresTheme(darkTheme = true) { Gallery() }
}

@Composable
private fun Gallery() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KeystoreStatusHero(
            gpsAvailable = true,
            credentialCount = 3,
            routerCount = 2,
            refreshedAgo = "12s ago",
            onProbeClick = {},
        )

        CredentialHero(
            networkName = "AMZN-Thread-3918",
            subtitle = "amazon · echo · Thread 1.1.1",
            isPreferred = true,
            channel = 11,
            panIdHex = "0x3918",
            channelPage = 0,
        )

        CredentialCard(
            networkName = "AMZN-Thread-3918",
            vendor = "amazon · echo",
            channel = 11,
            panIdHex = "0x3918",
            extPanHex = "6899 13E9 D96E 7021",
            borderAgentIdHex = "DF9A D494 BAAE A942 D5E8 EB0C 85B9 DF97",
            isPreferred = false,
            matchesPreferred = true,
            lastSeen = "active · 1m ago",
        )

        CredentialCard(
            networkName = "Test-Random",
            vendor = "random",
            channel = 20,
            panIdHex = "0xA1B2",
            extPanHex = "0102 0304 0506 0708",
            borderAgentIdHex = "A4B6 C8D9 E1F2",
            hasRandomPskc = true,
        )

        BorderRouterCard(
            vendor = "amazon",
            model = "echo",
            serviceName = "AMZN-Thread-3918",
            host = "192.168.4.152",
            port = 49154,
            extPanIdHex = "6899 13E9 D96E 7021",
            borderAgentIdHex = "DF9A D494 BAAE A942 D5E8 EB0C 85B9 DF97",
            channel = "11",
            panIdHex = "0x3918",
            threadVersion = "1.1.1",
            isCompliant = true,
            onPrefill = {},
            onToggleTxt = {},
        )

        BorderRouterCard(
            vendor = "google",
            model = "nest-hub",
            serviceName = "Hearth",
            host = "192.168.4.214",
            port = 49152,
            extPanIdHex = null,
            borderAgentIdHex = "A4FC93",
            channel = "—",
            panIdHex = null,
            threadVersion = "1.3",
            isCompliant = false,
            onPrefill = {},
            onToggleTxt = {},
        )

        DetailSection(
            title = "Identifiers",
            icon = Icons.Filled.Public,
        ) {
            Text("(Hex field rows land in Phase 3)")
        }

        DetailSection(
            title = "Security",
            icon = Icons.Filled.Key,
            tone = SectionTone.Amber,
            trailing = { PillStatus("KEYS", tone = PillTone.Amber, soft = true) },
        ) {
            Text("(Network Key + PSKc render here)")
        }

        DangerZone {
            Text("Remove credential — Phase 3 wires the actual action.")
        }
    }
}
