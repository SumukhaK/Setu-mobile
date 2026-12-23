package dev.setu.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.setu.mobile.feature.managed.isManagedDevice
import dev.setu.mobile.service.HostingRegistry

/** The app's name and whether this phone hosts in Solo or under device management (A01). */
@Composable
fun SetuHeader() {
    val policy by HostingRegistry.policyStatus.collectAsStateWithLifecycle()
    val connection by HostingRegistry.connectionState.collectAsStateWithLifecycle()
    val restrictions by rememberManagedRestrictions()
    val managed = isManagedDevice(restrictions.applyTo(policy), connection, restrictions.enrollmentToken)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primary) {
            Icon(
                painterResource(R.drawable.ic_setu),
                contentDescription = null,
                modifier = Modifier
                    .padding(6.dp)
                    .size(24.dp),
            )
        }
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
        )
        ModeLabel(managed)
    }
}

@Composable
private fun ModeLabel(managed: Boolean) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(if (managed) R.drawable.ic_organization else R.drawable.ic_device),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(if (managed) R.string.mode_corporate else R.string.mode_solo),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
