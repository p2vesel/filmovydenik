package cz.utb.filmovydenik

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.data.RoomDiaryRepository
import cz.utb.filmovydenik.data.local.DiaryDatabase
import cz.utb.filmovydenik.data.location.CurrentLocationProvider
import cz.utb.filmovydenik.data.remote.TmdbMovieRepository
import cz.utb.filmovydenik.ui.theme.FilmovyDenikTheme
import cz.utb.filmovydenik.viewmodel.DiaryViewModel
import cz.utb.filmovydenik.viewmodel.DiaryViewModelFactory
import cz.utb.filmovydenik.viewmodel.LocationCaptureState
import cz.utb.filmovydenik.viewmodel.TmdbSearchState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val diaryDateFormatter = DateTimeFormatter.ofPattern("d. M. yyyy")

private object DiaryRoutes {
    const val DIARY = "diary"
    const val ADD_ENTRY = "add_entry"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val diaryEntryDao = DiaryDatabase.getInstance(applicationContext).diaryEntryDao()
        val diaryRepository = RoomDiaryRepository(diaryEntryDao)
        val currentLocationProvider = CurrentLocationProvider(applicationContext)
        val tmdbMovieRepository = TmdbMovieRepository(BuildConfig.TMDB_ACCESS_TOKEN)
        val diaryViewModel = ViewModelProvider(
            this,
            DiaryViewModelFactory(diaryRepository, currentLocationProvider, tmdbMovieRepository)
        )[DiaryViewModel::class.java]

        setContent {
            FilmovyDenikTheme {
                FilmovyDenikApp(diaryViewModel = diaryViewModel)
            }
        }
    }
}

@Composable
fun FilmovyDenikApp(diaryViewModel: DiaryViewModel) {
    val navController = rememberNavController()
    val entries = diaryViewModel.entries.collectAsState().value
    val locationState = diaryViewModel.locationState.collectAsState().value
    val tmdbSearchState = diaryViewModel.tmdbSearchState.collectAsState().value

    NavHost(
        navController = navController,
        startDestination = DiaryRoutes.DIARY
    ) {
        composable(DiaryRoutes.DIARY) {
            DiaryScreen(
                entries = entries,
                onDeleteEntry = { entryId -> diaryViewModel.deleteEntry(entryId) },
                onAddClick = {
                    diaryViewModel.clearLocation()
                    diaryViewModel.clearTmdbSearch()
                    navController.navigate(DiaryRoutes.ADD_ENTRY)
                }
            )
        }
        composable(DiaryRoutes.ADD_ENTRY) {
            AddEntryScreen(
                locationState = locationState,
                tmdbSearchState = tmdbSearchState,
                onSearchMovies = { query -> diaryViewModel.searchTmdbMovies(query) },
                onMovieSelected = { diaryViewModel.clearTmdbSearch() },
                onLocationClick = { diaryViewModel.requestCurrentLocation() },
                onLocationPermissionDenied = { diaryViewModel.locationPermissionDenied() },
                onBackClick = {
                    diaryViewModel.clearLocation()
                    diaryViewModel.clearTmdbSearch()
                    navController.popBackStack()
                },
                onSaveClick = { movieTitle, watchedOn, latitude, longitude ->
                    diaryViewModel.addEntry(movieTitle, watchedOn, latitude, longitude)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun DiaryScreen(
    entries: List<DiaryEntry>,
    onDeleteEntry: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showAboutDialog = remember { mutableStateOf(false) }
    val entryToDelete = remember { mutableStateOf<DiaryEntry?>(null) }
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick
            ) {
                Text("Přidat film")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (entries.isEmpty()) {
                Arrangement.Center
            } else {
                Arrangement.Top
            }
        ) {
            Text(
                text = "Filmový deník",
                style = MaterialTheme.typography.headlineMedium
            )
            TextButton(onClick = { showAboutDialog.value = true }) {
                Text("O aplikaci")
            }

            if (entries.isEmpty()) {
                Text(text = "Zatím tu nejsou žádné záznamy.")
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = entries, key = { entry -> entry.id }) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Zhlédnuto ${entry.watchedOn.format(diaryDateFormatter)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (entry.latitude != null && entry.longitude != null) {
                                    Text(
                                        text = "Poloha: ${formatCoordinate(entry.latitude)}, " +
                                            formatCoordinate(entry.longitude),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    TextButton(
                                        onClick = {
                                            uriHandler.openUri(
                                                createGoogleMapsUrl(
                                                    entry.latitude,
                                                    entry.longitude
                                                )
                                            )
                                        },
                                        modifier = Modifier.align(Alignment.Start)
                                    ) {
                                        Text("Otevřít v Mapách")
                                    }
                                }
                                TextButton(
                                    onClick = { entryToDelete.value = entry },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Smazat")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    entryToDelete.value?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete.value = null },
            title = { Text("Smazat záznam?") },
            text = { Text("Opravdu chceš odstranit film „${entry.title}“ z deníku?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(entry.id)
                        entryToDelete.value = null
                    }
                ) {
                    Text("Smazat")
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete.value = null }) {
                    Text("Zrušit")
                }
            }
        )
    }

    if (showAboutDialog.value) {
        AlertDialog(
            onDismissRequest = { showAboutDialog.value = false },
            title = { Text("O aplikaci") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.tmdb_logo),
                        contentDescription = "Logo TMDB",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 72.dp, height = 52.dp)
                    )
                    Text("Vyhledávání filmů používá API služby TMDB.")
                    Text(
                        "Tato aplikace využívá API TMDB. TMDB ji neschválila ani necertifikovala."
                    )
                    Text(
                        text = "This product uses the TMDB API but is not endorsed or certified by TMDB.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog.value = false }) {
                    Text("Zavřít")
                }
            },
            dismissButton = {
                TextButton(onClick = { uriHandler.openUri("https://www.themoviedb.org") }) {
                    Text("Web TMDB")
                }
            }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddEntryScreen(
    locationState: LocationCaptureState,
    tmdbSearchState: TmdbSearchState,
    onSearchMovies: (String) -> Unit,
    onMovieSelected: () -> Unit,
    onLocationClick: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onBackClick: () -> Unit,
    onSaveClick: (String, LocalDate, Double?, Double?) -> Unit
) {
    val movieTitle = remember { mutableStateOf("") }
    val movieSearchQuery = remember { mutableStateOf("") }
    val watchedOn = remember { mutableStateOf(LocalDate.now()) }
    val showDatePicker = remember { mutableStateOf(false) }
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            onLocationClick()
        } else {
            onLocationPermissionDenied()
        }
    }

    val requestLocation = {
        val hasFineLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFineLocationPermission || hasCoarseLocationPermission) {
            onLocationClick()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nový záznam",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = movieSearchQuery.value,
                onValueChange = { movieSearchQuery.value = it },
                label = { Text("Hledat film v TMDB") },
                singleLine = true
            )
            Button(
                onClick = { onSearchMovies(movieSearchQuery.value) },
                enabled = movieSearchQuery.value.isNotBlank() &&
                    tmdbSearchState !is TmdbSearchState.Loading
            ) {
                Text("Hledat film")
            }
            when (val state = tmdbSearchState) {
                TmdbSearchState.Idle -> Unit
                TmdbSearchState.Loading -> Text("Hledám filmy…")
                is TmdbSearchState.Results -> Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    state.movies.forEach { movie ->
                        TextButton(
                            onClick = {
                                movieTitle.value = movie.title
                                movieSearchQuery.value = ""
                                onMovieSelected()
                            }
                        ) {
                            Text(
                                movie.releaseYear?.let { "${movie.title} ($it)" }
                                    ?: movie.title
                            )
                        }
                    }
                }
                TmdbSearchState.Empty -> Text("Žádné filmy jsem nenašel. Zkus jiný název.")
                TmdbSearchState.MissingToken -> Text(
                    "Doplň TMDB_ACCESS_TOKEN do local.properties a synchronizuj Gradle."
                )
                TmdbSearchState.Failure -> Text(
                    "Vyhledávání se nezdařilo. Zkontroluj připojení a zkus to znovu."
                )
            }
            OutlinedTextField(
                value = movieTitle.value,
                onValueChange = { movieTitle.value = it },
                label = { Text("Název filmu") },
                singleLine = true
            )
            Button(onClick = { showDatePicker.value = true }) {
                Text("Datum zhlédnutí: ${watchedOn.value.format(diaryDateFormatter)}")
            }
            Button(
                onClick = requestLocation,
                enabled = locationState !is LocationCaptureState.Loading
            ) {
                Text(
                    if (locationState is LocationCaptureState.Ready) {
                        "Načíst polohu znovu"
                    } else {
                        "Přidat aktuální polohu"
                    }
                )
            }
            when (val state = locationState) {
                LocationCaptureState.Idle -> Unit
                LocationCaptureState.Loading -> Text("Zjišťuji aktuální polohu…")
                is LocationCaptureState.Ready -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Uloží se poloha: ${formatCoordinate(state.latitude)}, " +
                            formatCoordinate(state.longitude)
                    )
                    TextButton(
                        onClick = {
                            uriHandler.openUri(
                                createGoogleMapsUrl(state.latitude, state.longitude)
                            )
                        }
                    ) {
                        Text("Otevřít v Mapách")
                    }
                }
                LocationCaptureState.PermissionDenied -> Text(
                    "Přístup k poloze nebyl povolen. Záznam můžeš uložit i bez ní."
                )
                LocationCaptureState.Unavailable -> Text(
                    "Poloha není dostupná. Zkus to znovu nebo záznam ulož bez ní."
                )
                LocationCaptureState.Error -> Text(
                    "Polohu se nepodařilo načíst. Zkus to znovu nebo pokračuj bez ní."
                )
            }
            Button(
                onClick = {
                    val location = locationState as? LocationCaptureState.Ready
                    onSaveClick(
                        movieTitle.value,
                        watchedOn.value,
                        location?.latitude,
                        location?.longitude
                    )
                },
                enabled = movieTitle.value.isNotBlank()
            ) {
                Text("Uložit záznam")
            }
            Button(onClick = onBackClick) {
                Text("Zpět do deníku")
            }
        }
    }

    if (showDatePicker.value) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = watchedOn.value
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker.value = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis ->
                            watchedOn.value = Instant.ofEpochMilli(selectedDateMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker.value = false
                    }
                ) {
                    Text("Potvrdit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker.value = false }) {
                    Text("Zrušit")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatCoordinate(value: Double): String =
    String.format(java.util.Locale.US, "%.5f°", value)

private fun createGoogleMapsUrl(latitude: Double, longitude: Double): String {
    val coordinates = "$latitude,$longitude"
    return "https://www.google.com/maps/search/?api=1&query=${Uri.encode(coordinates)}"
}

@Preview(showBackground = true)
@Composable
fun DiaryScreenPreview() {
    FilmovyDenikTheme {
        DiaryScreen(
            entries = emptyList(),
            onDeleteEntry = {},
            onAddClick = {}
        )
    }
}
