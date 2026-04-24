package com.example.myapplication

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CocktailApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CocktailApp(vm: CocktailViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()

    val navigator = rememberListDetailPaneScaffoldNavigator<Cocktail>()
    val scope = rememberCoroutineScope()

    when (val state = uiState) {
        is CocktailUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is CocktailUiState.Error -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Błąd: ${state.message}")
            }
        }
        is CocktailUiState.Success -> {
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                listPane = {
                    CocktailListScreen(
                        cocktails = state.cocktails,
                        isOffline = state.isOffline,
                        onClick = { selected ->
                            scope.launch {
                                navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, selected)
                            }
                        }
                    )
                },
                detailPane = {
                    val selectedCocktail = navigator.currentDestination?.contentKey
                    if (selectedCocktail != null) {
                        CocktailDetailScreen(
                            cocktail = selectedCocktail,
                            vm = vm,
                            onBack = {
                                scope.launch {
                                    if (navigator.canNavigateBack()) {
                                        navigator.navigateBack()
                                    }
                                }
                            }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Wybierz koktajl z listy po lewej", color = Color.Gray)
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CocktailListScreen(cocktails: List<Cocktail>, isOffline: Boolean, onClick: (Cocktail) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("Koktajle") }) }) { p ->
        Column(modifier = Modifier.padding(p)) {
            if (isOffline) {
                Text(
                    text = "Brak połączenia. Wyświetlam dane zapasowe.",
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Red.copy(alpha = 0.7f))
                        .padding(8.dp)
                )
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(cocktails) { item ->
                    ListItem(
                        headlineContent = { Text(item.name) },
                        modifier = Modifier.clickable { onClick(item) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CocktailDetailScreen(
    cocktail: Cocktail,
    vm: CocktailViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Obserwujemy czasy dla tego konkretnego koktajlu z bazy danych
    val savedTimes by vm.getSavedTimes(context, cocktail.id).collectAsState(initial = emptyList())

    // Obserwujemy stan aktualnie tykającego stopera
    val stopwatchStates by vm.stopwatchStates.collectAsState()
    val currentSeconds = stopwatchStates[cocktail.id] ?: 0

    // Po wejściu w dany koktajl ładujemy ewentualnie trwający pomiar z bazy
    LaunchedEffect(cocktail.id) {
        vm.loadActiveStopwatch(context, cocktail.id)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(cocktail.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { p ->
        Column(
            modifier = Modifier
                .padding(p)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {

            StopwatchComponent(
                seconds = currentSeconds,
                onStart = { vm.startStopwatch(context, cocktail.id) },
                onPause = { vm.pauseStopwatch(context, cocktail.id) },
                onReset = { vm.resetStopwatch(context, cocktail.id) },
                onSave = {
                    vm.saveCocktailTime(context, cocktail, currentSeconds)
                    vm.resetStopwatch(context, cocktail.id) // Zatrzymujemy po zapisie
                    Toast.makeText(context, "Zapisano czas: $currentSeconds sekund!", Toast.LENGTH_SHORT).show()
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            Text("Instrukcja przygotowania:", style = MaterialTheme.typography.titleMedium)
            Text(cocktail.instructions, style = MaterialTheme.typography.bodyLarge)

            Spacer(modifier = Modifier.height(20.dp))

            Text("Składniki:", style = MaterialTheme.typography.titleMedium)
            cocktail.getIngredientsList().forEach { ingredient ->
                Text("• $ingredient", modifier = Modifier.padding(vertical = 2.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

            Text("Historia przygotowań:", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))

            if (savedTimes.isEmpty()) {
                Text(
                    text = "Brak zapisanych czasów. Zmierz czas, aby go tu zobaczyć!",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

                savedTimes.forEach { timeEntity ->
                    val minutes = timeEntity.timeInSeconds / 60
                    val seconds = timeEntity.timeInSeconds % 60
                    val timeFormatted = String.format("%02d:%02d", minutes, seconds)
                    val dateString = dateFormat.format(Date(timeEntity.dateSaved))

                    ListItem(
                        headlineContent = {
                            Text(
                                text = timeFormatted,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        supportingContent = { Text("Zapisano: $dateString") },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}