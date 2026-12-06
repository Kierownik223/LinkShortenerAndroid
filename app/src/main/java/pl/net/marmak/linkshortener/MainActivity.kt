package pl.net.marmak.linkshortener

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.util.Log
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pl.net.marmak.linkshortener.ui.theme.LinkShortenerTheme
import java.net.URI

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            LinkShortenerApi.initialize(this@MainActivity)
        }
        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsDataStore(context) }

            val dynamicColours by settings.dynamicColours.collectAsStateWithLifecycle(
                initialValue = true
            )

            LinkShortenerTheme(dynamicColor = dynamicColours) {
                LinkShortenerApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@PreviewScreenSizes
@Composable
fun LinkShortenerApp() {
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var stats by remember { mutableStateOf<Stats?>(null) }

    LaunchedEffect(Unit) {
        try {
            stats = LinkShortenerApi.instance.get_stats().body()
        } catch (e: Exception) {
            Log.e("API", "Failed to get stats", e)
        }
    }

    var showMenu by remember { mutableStateOf(false) }
    val localContext = LocalContext.current

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            painterResource(destination.icon),
                            contentDescription = stringResource(destination.messageId)
                        )
                    },
                    label = {
                        Text(stringResource(destination.messageId))
                    },
                    selected = currentRoute == destination.route,
                    onClick = {
                        navController.navigate(destination.route) {
                            launchSingleTop = true
                            restoreState = true
                            popUpTo(
                                navController.graph.findStartDestination().id
                            ) {
                                saveState = true
                            }
                        }
                    }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(stringResource(R.string.app_name))
                    },
                    actions = {
                        OverflowMenu {
                            DropdownMenuItem(text = { Text(stringResource(R.string.settings))}, onClick = {
                                localContext.startActivity(
                                    Intent(localContext, SettingsActivity::class.java)
                                )
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.about))}, onClick = {
                                localContext.startActivity(
                                    Intent(localContext, AboutActivity::class.java)
                                )
                            })
                        }
                    }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppDestinations.SHORTEN.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(AppDestinations.SHORTEN.route,
                    enterTransition = {
                        scaleIntoContainerLeft()
                    },
                    exitTransition = {
                        scaleOutOfContainerRight()
                    }) {
                    ShortenPage(
                        stats = stats
                    )
                }

                composable(AppDestinations.CHECK.route,
                    enterTransition = {
                        scaleIntoContainerRight()
                    },
                    exitTransition = {
                        scaleOutOfContainerLeft()
                    }) {
                    CheckPage()
                }
            }
        }
    }
}

fun scaleOutOfContainerRight(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(500),
        targetOffsetX = { fullWidth -> -fullWidth }
    )
}

fun scaleIntoContainerLeft(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(500),
        initialOffsetX = { fullWidth -> -fullWidth }
    )
}
fun scaleIntoContainerRight(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(500),
        initialOffsetX = { fullWidth -> fullWidth }
    )
}

fun scaleOutOfContainerLeft(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(500),
        targetOffsetX = { fullWidth -> fullWidth }
    )
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun ShortenPage(stats: Stats?) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var textFieldUrl by rememberSaveable { mutableStateOf("") }
    var shortenedUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var showResult by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val isValidUrl = rememberSaveable(textFieldUrl) {
        runCatching {
            val uri = URI(textFieldUrl)
            uri.scheme in listOf("http", "https") &&
                    !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun performShorten(url: String = textFieldUrl) {
        scope.launch {
            showResult = false
            isLoading = true
            try {
                val response = LinkShortenerApi.instance.post_url(
                    UrlBody(url)
                )

                if (response.isSuccessful) {
                    shortenedUrl = response.body()?.link
                    textFieldUrl = ""
                    showResult = true
                } else {
                    showResult = false
                    if (response.code() == 429) {
                        val ratelimitTime = response.headers()["Retry-After"]
                        errorMessage = if (ratelimitTime == null) {
                            context.getString(R.string.ratelimit, context.getString(R.string.later))
                        } else {
                            context.getString(R.string.ratelimit, formatRatelimitString(context, ratelimitTime.toInt()))
                        }
                    } else if (response.code() == 500) {
                        errorMessage = context.getString(R.string.internal_server_error)
                    } else if (response.code() == 502 || response.code() == 503) {
                        errorMessage = context.getString(R.string.service_unavailable)
                    }
                }
            } catch (e: Exception) {
                showResult = false
                if (e.javaClass.name == "java.net.UnknownHostException") {
                    errorMessage = context.getString(R.string.no_internet)
                }
                Log.e(
                    "API",
                    "Request failed: ${e.javaClass.name}: ${e.message}",
                    e
                )
            } finally {
                isLoading = false
            }
        }
    }

    Row(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .imePadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            UriTextField(
                label = stringResource(R.string.long_url),
                value = textFieldUrl,
                onValueChange = { newUrl -> textFieldUrl = newUrl },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                onDone = { url -> performShorten(url) }
            )
            LSButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                enabled = !isLoading && isValidUrl,
                onClick = { performShorten() }
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.shorten_button))
                }
            }

            AnimatedVisibility(
                visible = showResult,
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
                ResultUriTextField(
                    value = shortenedUrl.orEmpty(),
                    label = stringResource(R.string.shortened_link),
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .fillMaxWidth()
                )
            }

            StatsText(stats)
        }
    }

    errorMessage?.let { error ->
        AlertDialog(
            onDismissRequest = {
                errorMessage = null
            },
            title = {
                Text(stringResource(R.string.error))
            },
            text = {
                Text(error)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        errorMessage = null
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}

@Composable
fun CheckPage() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var textFieldUrl by rememberSaveable { mutableStateOf("") }
    var longUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var showResult by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val isValidInput = rememberSaveable(textFieldUrl) {
        runCatching {
            val uri = URI(textFieldUrl)
            uri.scheme in listOf("http", "https") &&
                    !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    @SuppressLint("LocalContextGetResourceValueCall")
    fun performCheck(url: String = textFieldUrl) {
        scope.launch {
            showResult = false
            isLoading = true
            val path = URI(url).path
            val id = path.substring(path.lastIndexOf('/') + 1)
            try {
                val response = LinkShortenerApi.instance.get_url(id)

                if (response.isSuccessful) {
                    longUrl = response.body()?.url
                    textFieldUrl = ""
                    showResult = true
                } else {
                    showResult = false
                    if (response.code() == 404) {
                        errorMessage = context.getString(R.string.short_not_found)
                    } else if (response.code() == 500) {
                        errorMessage = context.getString(R.string.internal_server_error)
                    } else if (response.code() == 502 || response.code() == 503) {
                        errorMessage = context.getString(R.string.service_unavailable)
                    }
                }
            } catch (e: Exception) {
                showResult = false
                if (e.javaClass.name == "java.net.UnknownHostException") {
                    errorMessage = context.getString(R.string.no_internet)
                }
                Log.e(
                    "API",
                    "Request failed: ${e.javaClass.name}: ${e.message}",
                    e
                )
            } finally {
                isLoading = false
            }
        }
    }

    Row(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .imePadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            UriTextField(
                label = stringResource(R.string.short_url),
                value = textFieldUrl,
                onValueChange = { newUrl -> textFieldUrl = newUrl },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                onDone = { url -> performCheck(url) }
            )
            LSButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                enabled = !isLoading && isValidInput,
                onClick = { performCheck() }
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.check_button))
                }
            }

            AnimatedVisibility(
                visible = showResult,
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
                ResultUriTextField(
                    label = stringResource(R.string.long_url),
                    value = longUrl.orEmpty(),
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .fillMaxWidth()
                )
            }
        }
    }

    errorMessage?.let { error ->
        AlertDialog(
            onDismissRequest = {
                errorMessage = null
            },
            title = {
                Text(stringResource(R.string.error))
            },
            text = {
                Text(error)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        errorMessage = null
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }
}

enum class AppDestinations(
    val route: String,
    val messageId: Int,
    val icon: Int,
) {
    SHORTEN(
        route = "shorten",
        messageId = R.string.shorten_page,
        icon = R.drawable.ic_link
    ),
    CHECK(
        route = "check",
        messageId = R.string.check_page,
        icon = R.drawable.ic_search
    ),
}

@Composable
fun UriTextField(label: String, value: String = "", modifier: Modifier = Modifier, onValueChange: (String) -> Unit, onDone: (String) -> Unit) {
    val context = LocalContext.current
    val clipboard = context.getSystemService(
        Context.CLIPBOARD_SERVICE
    ) as ClipboardManager
    val keyboardController = LocalSoftwareKeyboardController.current

    OutlinedTextField(
        value = value,
        onValueChange = { newText: String ->
            onValueChange(newText)
        },
        label = { Text(label) },
        modifier = modifier.onKeyEvent {
            if (it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
                onDone(value)
                true
            }
            false
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Send
        ),
        singleLine = true,
        keyboardActions = KeyboardActions(
            onSend = { keyboardController?.hide(); onDone(value) }
        ),
        trailingIcon = {
            IconButton(
                onClick = {
                    val primaryClip = clipboard.primaryClip
                    if (primaryClip != null) {
                        if (primaryClip.itemCount != 0) {
                            val clipboardText = primaryClip
                                .getItemAt(0)
                                .coerceToText(context)
                                .toString()
                                .trim()

                            if (runCatching {
                                    val uri = URI(clipboardText)
                                    uri.scheme in listOf("http", "https") &&
                                            !uri.host.isNullOrBlank()
                                }.getOrDefault(false)) {

                                onValueChange(clipboardText)
                            }
                        }
                    }
                }
            ) {
                Icon(
                    painterResource(R.drawable.ic_paste),
                    contentDescription = stringResource(R.string.paste)
                )
            }
        }
    )
}

@Composable
fun ResultUriTextField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            label = { Text(label) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            readOnly = true,
            trailingIcon = {
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(
                            Context.CLIPBOARD_SERVICE
                        ) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("URL", value)
                        )
                    }
                ) {
                    Icon(
                        painterResource(R.drawable.ic_copy),
                        contentDescription = stringResource(R.string.copy)
                    )
                }
            }
        )
    }
}

@Composable
fun LSButton(modifier: Modifier = Modifier, onClick: () -> Unit, enabled: Boolean = false, content: @Composable (RowScope.() -> Unit)) {
    Button(onClick = { onClick() }, modifier, content = content, enabled = enabled)
}

@Composable
fun StatsText(
    stats: Stats?,
    modifier: Modifier = Modifier
) {
    if (stats == null) {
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
            .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.links_in_database, pluralStringResource(R.plurals.links, stats.linkCount, stats.linkCount)))
            Text(stringResource(R.string.total_clicks, pluralStringResource(R.plurals.clicks, stats.totalClicks, stats.totalClicks)))
        }
    }
}

@Composable
fun OverflowMenu(content: @Composable () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    IconButton(onClick = {
        showMenu = !showMenu
    }) {
        Icon(
            painterResource(R.drawable.ic_more),
            contentDescription = stringResource(R.string.more),
        )
    }
    DropdownMenu(
        expanded = showMenu,
        onDismissRequest = { showMenu = false }
    ) {
        content()
    }
}

fun formatRatelimitString(context: Context, totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return when {
        minutes == 0 -> {
            context.resources.getQuantityString(
                R.plurals.seconds,
                seconds,
                seconds
            )
        }

        seconds == 0 -> {
            context.resources.getQuantityString(
                R.plurals.minutes,
                minutes,
                minutes
            )
        }

        else -> {
            context.getString(
                R.string.minutes_and_seconds,
                context.resources.getQuantityString(
                    R.plurals.minutes,
                    minutes,
                    minutes
                ),
                context.resources.getQuantityString(
                    R.plurals.seconds,
                    seconds,
                    seconds
                )
            )
        }
    }
}
