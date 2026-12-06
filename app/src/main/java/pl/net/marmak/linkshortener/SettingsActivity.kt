
package pl.net.marmak.linkshortener

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pl.net.marmak.linkshortener.ui.theme.LinkShortenerTheme

class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsDataStore(context) }

            val dynamicColours by settings.dynamicColours.collectAsStateWithLifecycle(
                initialValue = true
            )

            LinkShortenerTheme(dynamicColor = dynamicColours) {
                SettingsPage()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage() {
    val activity = LocalContext.current as? Activity
    val context = LocalContext.current
    val settings = remember { SettingsDataStore(context) }
    val scope = rememberCoroutineScope()

    val serverUrl by settings.serverUrl.collectAsStateWithLifecycle(
        initialValue = "https://short.marmak.net.pl/api"
    )
    val dynamicColours by settings.dynamicColours.collectAsStateWithLifecycle(
        initialValue = true
    )

    var serverUrlInput by remember(serverUrl) {
        mutableStateOf(serverUrl)
    }

    var serverUrlError by remember {
        mutableStateOf(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.settings))
                },
                navigationIcon = {
                    IconButton(onClick = { activity?.finish() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_back),
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {

            Text(
                text = "SERVER URL",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(
                    start = 4.dp,
                    bottom = 8.dp
                )
            )

            OutlinedTextField(
                value = serverUrlInput,
                onValueChange = {
                    serverUrlInput = it
                    serverUrlError = false
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri
                ),
                isError = serverUrlError,
                supportingText = {
                    AnimatedVisibility(
                        visible = serverUrlError,
                        enter = slideInVertically(
                            initialOffsetY = { -it },
                            animationSpec = tween(500)
                        ) + expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = tween(500)
                        ) + fadeIn(
                            animationSpec = tween(300)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { -it },
                            animationSpec = tween(500)
                        ) + shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = tween(500)
                        ) + fadeOut(
                            animationSpec = tween(300)
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.invalid_server_url),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )

            Button(
                onClick = {
                    val url = serverUrlInput.trim()
                    if (url.startsWith("https://") || url.startsWith("http://")
                    ) {
                        scope.launch {
                            try {
                                settings.setServerUrl(url)
                                LinkShortenerApi.setBaseUrl(url, context.getString(R.string.invalid_server_url))
                                serverUrlError = false
                            } catch (e: Exception) {
                                serverUrlError = true
                            }
                        }
                    } else {
                        serverUrlError = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text("Change server URL")
            }

            Spacer(modifier = Modifier.height(24.dp))

            HorizontalDivider()

            SettingsSwitch(
                title = "Dynamic colours",
                description = "Use dynamic colours based on your device's wallpaper and system colour scheme.",
                checked = dynamicColours,
                onCheckedChange = {
                    scope.launch {
                        settings.setDynamicColours(it)
                    }
                }
            )

            HorizontalDivider()
        }
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
