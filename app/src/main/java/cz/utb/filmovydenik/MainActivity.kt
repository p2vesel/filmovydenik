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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.data.RoomDiaryRepository
import cz.utb.filmovydenik.data.local.DiaryDatabase
import cz.utb.filmovydenik.data.location.CurrentLocationProvider
import cz.utb.filmovydenik.data.remote.TmdbMovie
import cz.utb.filmovydenik.data.remote.TmdbMovieRepository
import cz.utb.filmovydenik.ui.theme.FilmovyDenikTheme
import cz.utb.filmovydenik.viewmodel.DiaryViewModel
import cz.utb.filmovydenik.viewmodel.DiaryViewModelFactory
import cz.utb.filmovydenik.viewmodel.LocationCaptureState
import cz.utb.filmovydenik.viewmodel.TmdbMovieDetailsState
import cz.utb.filmovydenik.viewmodel.TmdbSearchState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val diaryDateFormatter = DateTimeFormatter.ofPattern("d. M. yyyy")

private object DiaryRoutes {
    const val DIARY = "diary"
    const val ADD_ENTRY = "add_entry"
    const val MOVIE_DETAILS = "movie_details"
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
    val entryToEdit = remember { mutableStateOf<DiaryEntry?>(null) }
    val selectedTmdbMovie = remember { mutableStateOf<TmdbMovie?>(null) }
    val selectedMovieTitleForEntry = remember { mutableStateOf<String?>(null) }
    val entries = diaryViewModel.entries.collectAsState().value
    val locationState = diaryViewModel.locationState.collectAsState().value
    val tmdbSearchState = diaryViewModel.tmdbSearchState.collectAsState().value
    val tmdbMovieDetailsState = diaryViewModel.tmdbMovieDetailsState.collectAsState().value

    NavHost(
        navController = navController,
        startDestination = DiaryRoutes.DIARY
    ) {
        composable(DiaryRoutes.DIARY) {
            DiaryScreen(
                entries = entries,
                onDeleteEntry = { entryId -> diaryViewModel.deleteEntry(entryId) },
                onEditEntry = { entry ->
                    diaryViewModel.clearLocation()
                    diaryViewModel.clearTmdbSearch()
                    entryToEdit.value = entry
                    navController.navigate(DiaryRoutes.ADD_ENTRY)
                },
                onAddClick = {
                    entryToEdit.value = null
                    diaryViewModel.clearLocation()
                    diaryViewModel.clearTmdbSearch()
                    navController.navigate(DiaryRoutes.ADD_ENTRY)
                }
            )
        }
        composable(DiaryRoutes.ADD_ENTRY) {
            AddEntryScreen(
                entryToEdit = entryToEdit.value,
                selectedMovieTitle = selectedMovieTitleForEntry.value,
                locationState = locationState,
                tmdbSearchState = tmdbSearchState,
                onSearchMovies = { query -> diaryViewModel.searchTmdbMovies(query) },
                onLoadMoreMovies = { diaryViewModel.loadMoreTmdbMovies() },
                onMoviePreview = { movie ->
                    selectedTmdbMovie.value = movie
                    diaryViewModel.loadTmdbMovieDetails(movie.id)
                    navController.navigate(DiaryRoutes.MOVIE_DETAILS)
                },
                onMovieTitleApplied = { selectedMovieTitleForEntry.value = null },
                onLocationClick = { diaryViewModel.requestCurrentLocation() },
                onLocationPermissionDenied = { diaryViewModel.locationPermissionDenied() },
                onBackClick = {
                    entryToEdit.value = null
                    diaryViewModel.clearLocation()
                    diaryViewModel.clearTmdbSearch()
                    navController.popBackStack()
                },
                onUpdateClick = { updatedEntry ->
                    diaryViewModel.updateEntry(updatedEntry)
                    entryToEdit.value = null
                    navController.popBackStack()
                },
                onSaveClick = { movieTitle, watchedOn, latitude, longitude ->
                    diaryViewModel.addEntry(movieTitle, watchedOn, latitude, longitude)
                    navController.popBackStack()
                }
            )
        }
        composable(DiaryRoutes.MOVIE_DETAILS) {
            TmdbMovieDetailsScreen(
                selectedMovie = selectedTmdbMovie.value,
                state = tmdbMovieDetailsState,
                onBackClick = {
                    selectedTmdbMovie.value = null
                    diaryViewModel.clearTmdbMovieDetails()
                    navController.popBackStack()
                },
                onUseMovie = {
                    val loadedTitle =
                        (tmdbMovieDetailsState as? TmdbMovieDetailsState.Loaded)?.movie?.title
                    selectedMovieTitleForEntry.value =
                        loadedTitle ?: selectedTmdbMovie.value?.title
                    selectedTmdbMovie.value = null
                    diaryViewModel.clearTmdbMovieDetails()
                    diaryViewModel.clearTmdbSearch()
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
    onEditEntry: (DiaryEntry) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showAboutDialog = remember { mutableStateOf(false) }
    val entryToDelete = remember { mutableStateOf<DiaryEntry?>(null) }
    val searchQuery = remember { mutableStateOf("") }
    val filteredEntries = remember(entries, searchQuery.value) {
        val query = searchQuery.value.trim()
        entries.filter { entry -> entry.title.contains(query, ignoreCase = true) }
    }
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Deník je zatím prázdný",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "První film přidáš tlačítkem „Přidat film“.",
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                OutlinedTextField(
                    value = searchQuery.value,
                    onValueChange = { searchQuery.value = it },
                    label = { Text("Hledat film v deníku") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filteredEntries.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Žádný záznam jsme nenašli",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Zkus jiný název, nebo hledání vymaž.",
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = { searchQuery.value = "" }) {
                                    Text("Vymazat hledání")
                                }
                            }
                        }
                    }
                    items(items = filteredEntries, key = { entry -> entry.id }) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onEditEntry(entry) }) {
                                        Text("Upravit")
                                    }
                                    TextButton(onClick = { entryToDelete.value = entry }) {
                                        Text("Smazat")
                                    }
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
    entryToEdit: DiaryEntry?,
    selectedMovieTitle: String?,
    locationState: LocationCaptureState,
    tmdbSearchState: TmdbSearchState,
    onSearchMovies: (String) -> Unit,
    onLoadMoreMovies: () -> Unit,
    onMoviePreview: (TmdbMovie) -> Unit,
    onMovieTitleApplied: () -> Unit,
    onLocationClick: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onBackClick: () -> Unit,
    onUpdateClick: (DiaryEntry) -> Unit,
    onSaveClick: (String, LocalDate, Double?, Double?) -> Unit
) {
    val movieTitle = remember(entryToEdit?.id) {
        mutableStateOf(entryToEdit?.title.orEmpty())
    }
    val movieSearchQuery = remember(entryToEdit?.id) { mutableStateOf("") }
    val watchedOn = remember(entryToEdit?.id) {
        mutableStateOf(entryToEdit?.watchedOn ?: LocalDate.now())
    }
    val showDatePicker = remember(entryToEdit?.id) { mutableStateOf(false) }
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

    LaunchedEffect(selectedMovieTitle) {
        selectedMovieTitle?.let { title ->
            movieTitle.value = title
            movieSearchQuery.value = ""
            onMovieTitleApplied()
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
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (entryToEdit == null) "Nový záznam" else "Upravit záznam",
                style = MaterialTheme.typography.headlineMedium
            )
            if (entryToEdit == null) {
                OutlinedTextField(
                    value = movieSearchQuery.value,
                    onValueChange = { movieSearchQuery.value = it },
                    label = { Text("Hledat film v TMDB") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onSearchMovies(movieSearchQuery.value) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = movieSearchQuery.value.isNotBlank() &&
                        tmdbSearchState !is TmdbSearchState.Loading
                ) {
                    Text("Hledat film")
                }
                when (val state = tmdbSearchState) {
                    TmdbSearchState.Idle -> Unit
                    TmdbSearchState.Loading -> Text("Hledám filmy…")
                    is TmdbSearchState.Results -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        state.movies.forEach { movie ->
                            TextButton(
                                onClick = { onMoviePreview(movie) }
                            ) {
                                Text(
                                    movie.releaseYear?.let { "${movie.title} ($it)" }
                                        ?: movie.title
                                )
                            }
                        }
                        if (state.loadMoreFailed) {
                            Text("Další výsledky se nepodařilo načíst.")
                        }
                        if (state.currentPage < state.totalPages || state.loadMoreFailed) {
                            OutlinedButton(
                                onClick = onLoadMoreMovies,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !state.isLoadingMore
                            ) {
                                Text(
                                    when {
                                        state.isLoadingMore -> "Načítám další výsledky…"
                                        state.loadMoreFailed -> "Zkusit znovu"
                                        else -> "Načíst další výsledky"
                                    }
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
            }
            OutlinedTextField(
                value = movieTitle.value,
                onValueChange = { movieTitle.value = it },
                label = { Text("Název filmu") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { showDatePicker.value = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Datum zhlédnutí: ${watchedOn.value.format(diaryDateFormatter)}")
            }
            if (entryToEdit == null) {
                OutlinedButton(
                    onClick = requestLocation,
                    modifier = Modifier.fillMaxWidth(),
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
            } else if (entryToEdit.latitude != null && entryToEdit.longitude != null) {
                Text(
                    text = "Uložená poloha zůstane zachována.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Button(
                onClick = {
                    val editedEntry = entryToEdit
                    if (editedEntry == null) {
                        val location = locationState as? LocationCaptureState.Ready
                        onSaveClick(
                            movieTitle.value,
                            watchedOn.value,
                            location?.latitude,
                            location?.longitude
                        )
                    } else {
                        onUpdateClick(
                            editedEntry.copy(
                                title = movieTitle.value,
                                watchedOn = watchedOn.value
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = movieTitle.value.isNotBlank()
            ) {
                Text(if (entryToEdit == null) "Uložit záznam" else "Uložit změny")
            }
            TextButton(
                onClick = onBackClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (entryToEdit == null) "Zpět do deníku" else "Zrušit úpravy")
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

@Composable
fun TmdbMovieDetailsScreen(
    selectedMovie: TmdbMovie?,
    state: TmdbMovieDetailsState,
    onBackClick: () -> Unit,
    onUseMovie: () -> Unit
) {
    val details = (state as? TmdbMovieDetailsState.Loaded)?.movie

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextButton(onClick = onBackClick) {
                Text("Zpět k výsledkům")
            }
            if (details != null) {
                val movieDetails = details
                movieDetails.backdropPath?.let { backdropPath ->
                    AsyncImage(
                        model = tmdbImageUrl(backdropPath, "w780"),
                        contentDescription = "Pozadí filmu ${movieDetails.title}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    movieDetails.posterPath?.let { posterPath ->
                        AsyncImage(
                            model = tmdbImageUrl(posterPath, "w500"),
                            contentDescription = "Plakát filmu ${movieDetails.title}",
                            modifier = Modifier
                                .width(112.dp)
                                .height(168.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = movieDetails.title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        movieDetails.releaseYear?.let { year ->
                            Text("Rok vydání: $year")
                        }
                        movieDetails.voteAverage?.let { rating ->
                            Text("Hodnocení TMDB: ${"%.1f".format(rating)} / 10")
                            Text(
                                "Počet hodnocení: ${movieDetails.voteCount}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        } ?: Text("Hodnocení není k dispozici.")
                        Button(onClick = onUseMovie, enabled = selectedMovie != null) {
                            Text("Použít tento film")
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Popis", style = MaterialTheme.typography.titleMedium)
                        Text(movieDetails.overview ?: "Popis není k dispozici.")
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Obsazení", style = MaterialTheme.typography.titleMedium)
                        if (movieDetails.cast.isEmpty()) {
                            Text("Obsazení není k dispozici.")
                        } else {
                            movieDetails.cast.forEach { castMember ->
                                Text(
                                    castMember.character?.let { character ->
                                        "${castMember.name} jako $character"
                                    } ?: castMember.name
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = selectedMovie?.title ?: "Detail filmu",
                    style = MaterialTheme.typography.headlineMedium
                )
                Button(onClick = onUseMovie, enabled = selectedMovie != null) {
                    Text("Použít tento film")
                }

                when (state) {
                    TmdbMovieDetailsState.Idle -> Text("Vyber film z výsledků vyhledávání.")
                    TmdbMovieDetailsState.Loading -> Text("Načítám podrobnosti filmu…")
                    is TmdbMovieDetailsState.Loaded -> Unit
                    TmdbMovieDetailsState.MissingToken -> Text(
                        "Doplň TMDB_ACCESS_TOKEN do local.properties a synchronizuj Gradle."
                    )
                    TmdbMovieDetailsState.Failure -> Text(
                        "Podrobnosti filmu se nepodařilo načíst. Zkus to znovu."
                    )
                }
            }
        }
    }
}

private fun tmdbImageUrl(path: String, size: String): String =
    "https://image.tmdb.org/t/p/$size$path"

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
            onEditEntry = {},
            onAddClick = {}
        )
    }
}
