
package pl.net.marmak.linkshortener

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat.startActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.net.marmak.linkshortener.ui.theme.LinkShortenerTheme
import androidx.core.net.toUri


class AboutActivity : ComponentActivity() {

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
                AboutPage()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun AboutPage() {
    val activity = LocalContext.current as? Activity
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var version by remember { mutableStateOf<Version?>(null) }

    val localContext = LocalContext.current

    LaunchedEffect(Unit) {
        try {
            version = LinkShortenerApi.instance.get_version().body()
        } catch (e: Exception) {
            Log.e("API", "Failed to get version", e)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.about))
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
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(80.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
                )
                Column() {
                    Text(
                        text = "LinkShortener",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = stringResource(R.string.author),
                    )
                }

            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.server_software_author),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
            Text(
                text = stringResource(R.string.app_author),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
            LSButton(
                modifier = Modifier
                    .fillMaxWidth(),
                enabled = true,
                onClick = {
                    localContext.startActivity(
                        Intent(Intent.ACTION_VIEW, "https://github.com/Olek47/LinkShortener".toUri())
                    )
                }
            ) {
                Text(stringResource(R.string.server_github_button))
            }
            LSButton(
                modifier = Modifier
                    .fillMaxWidth(),
                enabled = true,
                onClick = {
                    localContext.startActivity(
                        Intent(Intent.ACTION_VIEW, "https://github.com/Kierownik223/LinkShortenerAndroid".toUri())
                    )
                }
            ) {
                Text(stringResource(R.string.app_github_button))
            }
            VersionText(version)
        }
    }
}

@Composable
fun VersionText(
    version: Version?,
    modifier: Modifier = Modifier
) {
    if (version == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp
            )
        }
    } else {
        Column(Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
        ) {
            Text(stringResource(R.string.server_version, version.version))
            Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME))
        }
    }
}
