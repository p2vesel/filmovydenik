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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import cz.utb.filmovydenik.data.DiaryEntry
import cz.utb.filmovydenik.ui.theme.FilmovyDenikTheme
import cz.utb.filmovydenik.viewmodel.DiaryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val diaryViewModel = ViewModelProvider(this)[DiaryViewModel::class.java]

        setContent {
            FilmovyDenikTheme {
                val entries = diaryViewModel.entries.collectAsState().value
                DiaryScreen(entries = entries)
            }
        }
    }
}

@Composable
fun DiaryScreen(
    entries: List<DiaryEntry>,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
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
                            Text(
                                text = entry.title,
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DiaryScreenPreview() {
    FilmovyDenikTheme {
        DiaryScreen(entries = emptyList())
    }
}
