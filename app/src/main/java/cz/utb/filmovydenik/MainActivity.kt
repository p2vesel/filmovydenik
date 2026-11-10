package cz.utb.filmovydenik

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.ui.theme.FilmovyDenikTheme
import cz.utb.filmovydenik.viewmodel.DiaryViewModel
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
        val diaryViewModel = ViewModelProvider(this)[DiaryViewModel::class.java]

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

    NavHost(
        navController = navController,
        startDestination = DiaryRoutes.DIARY
    ) {
        composable(DiaryRoutes.DIARY) {
            DiaryScreen(
                entries = entries,
                onAddClick = { navController.navigate(DiaryRoutes.ADD_ENTRY) }
            )
        }
        composable(DiaryRoutes.ADD_ENTRY) {
            AddEntryScreen(
                onBackClick = { navController.popBackStack() },
                onSaveClick = { movieTitle ->
                    diaryViewModel.addEntry(movieTitle)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun DiaryScreen(
    entries: List<DiaryEntry>,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddEntryScreen(
    onBackClick: () -> Unit,
    onSaveClick: (String) -> Unit
) {
    val movieTitle = remember { mutableStateOf("") }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Nový záznam",
                style = MaterialTheme.typography.headlineMedium
            )
            OutlinedTextField(
                value = movieTitle.value,
                onValueChange = { movieTitle.value = it },
                label = { Text("Název filmu") },
                singleLine = true
            )
            Button(
                onClick = { onSaveClick(movieTitle.value) },
                enabled = movieTitle.value.isNotBlank()
            ) {
                Text("Uložit záznam")
            }
            Button(onClick = onBackClick) {
                Text("Zpět do deníku")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DiaryScreenPreview() {
    FilmovyDenikTheme {
        DiaryScreen(
            entries = emptyList(),
            onAddClick = {}
        )
    }
}
