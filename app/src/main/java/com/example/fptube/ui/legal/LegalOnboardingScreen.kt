package br.com.fpagency.fptube.ui.legal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.fpagency.fptube.core.ui.R as UiR

@Composable
fun LegalOnboardingScreen(
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var isChecked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var activeDocument by remember { mutableStateOf<Pair<String, String>?>(null) }

    val privacyTitle = stringResource(UiR.string.privacy_policy)
    val termsTitle = stringResource(UiR.string.terms_of_service)
    val copyrightTitle = stringResource(UiR.string.copyright_policy)
    val noticeTitle = stringResource(UiR.string.legal_notice)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(UiR.string.legal_onboarding_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(UiR.string.legal_onboarding_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(UiR.string.legal_onboarding_highlights_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(UiR.string.legal_onboarding_highlights_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = stringResource(UiR.string.legal_onboarding_docs_header),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                LegalDocItem(
                    icon = Icons.Default.Description,
                    title = termsTitle,
                    onClick = { activeDocument = termsTitle to LegalContent.TERMS_OF_SERVICE }
                )
                LegalDocItem(
                    icon = Icons.Default.Lock,
                    title = privacyTitle,
                    onClick = { activeDocument = privacyTitle to LegalContent.PRIVACY_POLICY }
                )
                LegalDocItem(
                    icon = Icons.Default.Gavel,
                    title = copyrightTitle,
                    onClick = { activeDocument = copyrightTitle to LegalContent.COPYRIGHT_POLICY }
                )
                LegalDocItem(
                    icon = Icons.Default.Warning,
                    title = noticeTitle,
                    onClick = { activeDocument = noticeTitle to LegalContent.LEGAL_NOTICE }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isChecked = !isChecked }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { isChecked = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(UiR.string.legal_onboarding_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(UiR.string.legal_onboarding_decline))
                }
                Button(
                    onClick = onAccept,
                    enabled = isChecked,
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text(stringResource(UiR.string.legal_onboarding_accept))
                }
            }
        }
    }

    activeDocument?.let { (docTitle, docContent) ->
        AlertDialog(
            onDismissRequest = { activeDocument = null },
            title = { Text(docTitle) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = docContent,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDocument = null }) {
                    Text(stringResource(UiR.string.close))
                }
            }
        )
    }
}

@Composable
private fun LegalDocItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(UiR.string.legal_onboarding_read),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
