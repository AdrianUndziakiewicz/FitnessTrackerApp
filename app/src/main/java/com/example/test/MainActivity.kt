package com.example.test

import android.os.Bundle

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.test.db.CalorieRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AplikacjaLicznikKalorii()
        }
    }
}


// --- Nawigacja ---

@Composable
fun AplikacjaLicznikKalorii() {
    val navController = rememberNavController()

    val items = listOf(
        Screen.Today,
        Screen.Przepisy,
        Screen.Dodaj,
        Screen.Dziennik
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Today.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Today.route) { EkranDzis(navController) }
            composable(Screen.Przepisy.route) { EkranPrzepisy(navController) }
            composable(Screen.Dodaj.route) { EkranDodaj(navController) }
            composable(Screen.Dziennik.route) { EkranDziennik() }
            composable(Screen.Skladniki.route) { EkranBazySkladnikow(navController) }
            composable(
                route = "przepis_szczegoly/{przepisId}",
                arguments = listOf(navArgument("przepisId") { type = NavType.IntType })
            ) { backStackEntry ->
                val przepisId = backStackEntry.arguments?.getInt("przepisId") ?: 0
                EkranSzczegolyPrzepisu(navController, przepisId)
            }
        }
    }
}


sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Today : Screen("today", "Dziś", Icons.Default.Home)
    object Przepisy : Screen("przepisy", "Przepisy", Icons.Default.Menu)
    object Dodaj : Screen("dodaj", "Dodaj", Icons.Default.Add)
    object Dziennik : Screen("dziennik", "Dziennik", Icons.Default.DateRange)
    object Skladniki : Screen("skladniki", "Składniki", Icons.Default.Menu)
}


// --- Ekran: Dziś ---

@Composable
fun EkranDzis(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var podsumowanie by remember { mutableStateOf<PodsumowanieDzienne?>(null) }
    var cele by remember { mutableStateOf<CeleDzienne?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showEditDialog by remember { mutableStateOf(false) }

    fun odswiezDane() {
        isLoading = true
        scope.launch {
            try {
                cele = repository.pobierzCeleDzienne(1)
                podsumowanie = repository.pobierzPodsumowanieDzis(1)
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd ładowania danych", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        odswiezDane()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.Dodaj.route) },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(Icons.Default.Add, contentDescription = "Dodaj posiłek")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Dziś",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = formatujDate(podsumowanie?.data ?: java.time.LocalDate.now().toString()),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edytuj cele",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                val makro = podsumowanie?.podsumowanie ?: PodsumowanieMakro(0f, 0f, 0f, 0f)
                val celeDzienne = cele ?: CeleDzienne(2000f, 150f, 250f, 70f)

                PasekMakro(
                    nazwa = "Kalorie",
                    wartosc = makro.kcal,
                    cel = celeDzienne.cel_kcal,
                    jednostka = "kcal",
                    kolor = Color(0xFFFF6B6B),
                    icon = "🔥"
                )

                Spacer(modifier = Modifier.height(16.dp))

                PasekMakro(
                    nazwa = "Białko",
                    wartosc = makro.bialko,
                    cel = celeDzienne.cel_bialko,
                    jednostka = "g",
                    kolor = Color(0xFF4ECDC4),
                    icon = "💪"
                )

                Spacer(modifier = Modifier.height(16.dp))

                PasekMakro(
                    nazwa = "Węglowodany",
                    wartosc = makro.weglowodany,
                    cel = celeDzienne.cel_weglowodany,
                    jednostka = "g",
                    kolor = Color(0xFFFFA500),
                    icon = "🍞"
                )

                Spacer(modifier = Modifier.height(16.dp))

                PasekMakro(
                    nazwa = "Tłuszcze",
                    wartosc = makro.tluszcze,
                    cel = celeDzienne.cel_tluszcze,
                    jednostka = "g",
                    kolor = Color(0xFF95E1D3),
                    icon = "🧈"
                )

                Spacer(modifier = Modifier.height(32.dp))

                if (makro.kcal == 0f) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Jeszcze nie dodałeś dzisiaj żadnego posiłku",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Użyj przycisku + aby dodać swój pierwszy posiłek",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Dobra robota! 💪",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kontynuuj śledzenie swoich posiłków",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        DialogEdycjiCelow(
            aktualneCele = cele ?: CeleDzienne(2000f, 150f, 250f, 70f),
            onDismiss = { showEditDialog = false },
            onConfirm = { noweCele ->
                scope.launch {
                    try {
                        repository.aktualizujCeleDzienne(1, noweCele)
                        Toast.makeText(context, "✅ Cele zaktualizowane!", Toast.LENGTH_SHORT).show()
                        showEditDialog = false
                        odswiezDane()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Błąd aktualizacji", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

@Composable
fun PasekMakro(
    nazwa: String,
    wartosc: Float,
    cel: Float,
    jednostka: String,
    kolor: Color,
    icon: String
) {
    val postep = (wartosc / cel).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = icon,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = nazwa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${wartosc.toInt()} / ${cel.toInt()} $jednostka",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFEEEEEE))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(postep)
                    .clip(RoundedCornerShape(12.dp))
                    .background(kolor)
            )

            Text(
                text = "${(postep * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (postep > 0.3f) Color.White else Color.Gray,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogEdycjiCelow(
    aktualneCele: CeleDzienne,
    onDismiss: () -> Unit,
    onConfirm: (CeleDzienne) -> Unit
) {
    val context = LocalContext.current
    var celKcal by remember { mutableStateOf(aktualneCele.cel_kcal.toInt().toString()) }
    var celBialko by remember { mutableStateOf(aktualneCele.cel_bialko.toInt().toString()) }
    var celWeglowodany by remember { mutableStateOf(aktualneCele.cel_weglowodany.toInt().toString()) }
    var celTluszcze by remember { mutableStateOf(aktualneCele.cel_tluszcze.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Edytuj Cele Dzienne", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = celKcal,
                    onValueChange = { celKcal = it },
                    label = { Text("🔥 Cel Kalorii") },
                    suffix = { Text("kcal") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = celBialko,
                    onValueChange = { celBialko = it },
                    label = { Text("💪 Cel Białka") },
                    suffix = { Text("g") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = celWeglowodany,
                    onValueChange = { celWeglowodany = it },
                    label = { Text("🍞 Cel Węglowodanów") },
                    suffix = { Text("g") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = celTluszcze,
                    onValueChange = { celTluszcze = it },
                    label = { Text("🧈 Cel Tłuszczy") },
                    suffix = { Text("g") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Anuluj")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val kcal = celKcal.toFloatOrNull()
                            val bialko = celBialko.toFloatOrNull()
                            val weglowodany = celWeglowodany.toFloatOrNull()
                            val tluszcze = celTluszcze.toFloatOrNull()

                            if (kcal == null || bialko == null || weglowodany == null || tluszcze == null) {
                                Toast.makeText(context, "Podaj poprawne wartości", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (kcal <= 0 || bialko <= 0 || weglowodany <= 0 || tluszcze <= 0) {
                                Toast.makeText(context, "Wartości muszą być większe od 0", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            onConfirm(CeleDzienne(kcal, bialko, weglowodany, tluszcze))
                        }
                    ) {
                        Text("Zapisz")
                    }
                }
            }
        }
    }
}

fun formatujDate(dataISO: String): String {
    return try {
        val data = java.time.LocalDate.parse(dataISO)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale("pl", "PL"))
        data.format(formatter)
    } catch (e: Exception) {
        dataISO
    }
}

// --- Ekran: Przepisy ---

@Composable
fun EkranPrzepisy(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var listaPrzepisow by remember { mutableStateOf(listOf<PrzepisResponse>()) }
    var showDialog by remember { mutableStateOf(false) }

    fun odswiezListe() {
        scope.launch {
            try {
                listaPrzepisow = repository.pobierzPrzepisy()
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd pobierania przepisów", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        odswiezListe()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Nowy Przepis")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            OutlinedButton(
                onClick = { navController.navigate(Screen.Skladniki.route) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Text("Zarządzaj Bazą Składników")
            }

            Text("Twoje Przepisy", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn {
                items(listaPrzepisow) { przepis ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                navController.navigate("przepis_szczegoly/${przepis.przepisid}")
                            },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE1F5FE))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(przepis.nazwaprzepisu, style = MaterialTheme.typography.titleMedium)
                            if (!przepis.opis.isNullOrEmpty()) {
                                Text(przepis.opis, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        DialogTworzeniaPrzepisuZSkladnikami(
            navController = navController,
            onDismiss = { showDialog = false },
            onConfirm = { nazwa, opis, skladniki ->
                stworzPrzepisZSkladnikami(scope, repository, context, nazwa, opis, skladniki) {
                    odswiezListe()
                    showDialog = false
                }
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogTworzeniaPrzepisuZSkladnikami(
    navController: NavController,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<SkladnikWPrzepisieRequest>) -> Unit
) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    var nazwa by remember { mutableStateOf("") }
    var opis by remember { mutableStateOf("") }
    var dostepneSkladniki by remember { mutableStateOf(listOf<Skladnik>()) }
    var wybraneSkladniki by remember { mutableStateOf(listOf<WyborSkladnika>()) }

    LaunchedEffect(Unit) {
        try {
            dostepneSkladniki = repository.pobierzSkladniki()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd ładowania składników", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text("Nowy Przepis", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = nazwa,
                    onValueChange = { nazwa = it },
                    label = { Text("Nazwa przepisu") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = opis,
                    onValueChange = { opis = it },
                    label = { Text("Opis (opcjonalnie)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Składniki:", style = MaterialTheme.typography.titleMedium)

                    IconButton(onClick = {
                        wybraneSkladniki = wybraneSkladniki + WyborSkladnika(null, "")
                    }) {
                        Icon(Icons.Default.Add, "Dodaj składnik")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 250.dp)
                ) {
                    itemsIndexed(wybraneSkladniki) { index, wybor ->
                        WierszWyboruSkladnika(
                            wybor = wybor,
                            dostepneSkladniki = dostepneSkladniki,
                            onSkladnikChange = { nowyId ->
                                wybraneSkladniki = wybraneSkladniki.toMutableList().apply {
                                    this[index] = this[index].copy(skladnikId = nowyId)
                                }
                            },
                            onIloscChange = { nowaIlosc ->
                                wybraneSkladniki = wybraneSkladniki.toMutableList().apply {
                                    this[index] = this[index].copy(ilosc = nowaIlosc)
                                }
                            },
                            onUsun = {
                                wybraneSkladniki = wybraneSkladniki.filterIndexed { i, _ -> i != index }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        navController.navigate(Screen.Skladniki.route)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Dodaj nowy składnik do bazy", style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Anuluj")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (nazwa.isEmpty()) {
                                Toast.makeText(context, "Podaj nazwę przepisu", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val skladnikiDoWyslania = wybraneSkladniki.mapNotNull { wybor ->
                                val id = wybor.skladnikId
                                val ilosc = wybor.ilosc.toFloatOrNull()

                                if (id != null && ilosc != null && ilosc > 0) {
                                    SkladnikWPrzepisieRequest(id, ilosc)
                                } else null
                            }

                            if (skladnikiDoWyslania.isEmpty()) {
                                Toast.makeText(context, "Dodaj przynajmniej 1 składnik", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            onConfirm(nazwa, opis, skladnikiDoWyslania)
                        }
                    ) {
                        Text("Utwórz")
                    }
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WierszWyboruSkladnika(
    wybor: WyborSkladnika,
    dostepneSkladniki: List<Skladnik>,
    onSkladnikChange: (Int?) -> Unit,
    onIloscChange: (String) -> Unit,
    onUsun: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val wybranyNazwa = dostepneSkladniki.find { it.skladnikid == wybor.skladnikId }?.nazwa ?: "Wybierz składnik"
    val jednostka = dostepneSkladniki.find { it.skladnikid == wybor.skladnikId }?.jednostka ?: ""

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
                modifier = Modifier.weight(1.5f)
            ) {
                OutlinedTextField(
                    value = wybranyNazwa,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Składnik") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    dostepneSkladniki.forEach { skladnik ->
                        DropdownMenuItem(
                            text = { Text("${skladnik.nazwa} (${skladnik.jednostka})") },
                            onClick = {
                                onSkladnikChange(skladnik.skladnikid)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = wybor.ilosc,
                onValueChange = onIloscChange,
                label = { Text("Ilość $jednostka") },
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onUsun) {
                Icon(Icons.Default.Close, "Usuń", tint = Color.Red)
            }
        }
    }
}


data class WyborSkladnika(
    val skladnikId: Int?,
    val ilosc: String
)

// --- Repozytorium: przepisy ---

fun stworzPrzepisZSkladnikami(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    nazwa: String,
    opis: String,
    skladniki: List<SkladnikWPrzepisieRequest>,
    onSuccess: () -> Unit
) {
    scope.launch {
        try {
            repository.stworzPrzepisZSkladnikami(nazwa, opis, skladniki)
            Toast.makeText(context, "✅ Przepis utworzony!", Toast.LENGTH_SHORT).show()
            onSuccess()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

fun pobierzListePrzepisow(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    onSuccess: (List<PrzepisResponse>) -> Unit
) {
    scope.launch {
        try {
            onSuccess(repository.pobierzPrzepisy())
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd pobierania przepisów", Toast.LENGTH_SHORT).show()
        }
    }
}

// --- Ekran: Dodaj ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EkranDodaj(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var typPosilku by remember { mutableStateOf<TypPosilku?>(null) }

    var listaSkladnikow by remember { mutableStateOf(listOf<Skladnik>()) }
    var listaPrzepisow by remember { mutableStateOf(listOf<PrzepisResponse>()) }

    var wybranySkładnik by remember { mutableStateOf<Skladnik?>(null) }
    var wybranyPrzepis by remember { mutableStateOf<PrzepisResponse?>(null) }
    var ilosc by remember { mutableStateOf("") }

    var expandedSkladnik by remember { mutableStateOf(false) }
    var expandedPrzepis by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            listaSkladnikow = repository.pobierzSkladniki()
            listaPrzepisow = repository.pobierzPrzepisy()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd ładowania danych", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "Dodaj Posiłek",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Co chcesz dodać?",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(120.dp)
                    .clickable {
                        typPosilku = TypPosilku.SKLADNIK
                        wybranyPrzepis = null
                        ilosc = ""
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (typPosilku == TypPosilku.SKLADNIK) Color(0xFF4ECDC4) else Color(0xFFF5F5F5)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "🥗",
                        style = MaterialTheme.typography.displaySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Składnik",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (typPosilku == TypPosilku.SKLADNIK) Color.White else Color.Black
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(120.dp)
                    .clickable {
                        typPosilku = TypPosilku.PRZEPIS
                        wybranySkładnik = null
                        ilosc = ""
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (typPosilku == TypPosilku.PRZEPIS) Color(0xFFFF6B6B) else Color(0xFFF5F5F5)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "🍽️",
                        style = MaterialTheme.typography.displaySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Przepis",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (typPosilku == TypPosilku.PRZEPIS) Color.White else Color.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        when (typPosilku) {
            TypPosilku.SKLADNIK -> {
                Text(
                    text = "Wybierz składnik",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedSkladnik,
                    onExpandedChange = { expandedSkladnik = it }
                ) {
                    OutlinedTextField(
                        value = wybranySkładnik?.nazwa ?: "Wybierz składnik",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Składnik") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSkladnik) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedSkladnik,
                        onDismissRequest = { expandedSkladnik = false }
                    ) {
                        listaSkladnikow.forEach { skladnik ->
                            DropdownMenuItem(
                                text = { Text("${skladnik.nazwa} (${skladnik.typJednostki().opisKalorii(skladnik.kalorie_na_100)})") },
                                onClick = {
                                    wybranySkładnik = skladnik
                                    expandedSkladnik = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (wybranySkładnik != null) {
                    OutlinedTextField(
                        value = ilosc,
                        onValueChange = { ilosc = it },
                        label = { Text("Ilość (${wybranySkładnik?.jednostka})") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val iloscFloat = ilosc.toFloatOrNull() ?: 0f
                    if (iloscFloat > 0 && wybranySkładnik != null) {
                        val mnoznik = wybranySkładnik!!.mnoznikMakro(iloscFloat)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Wartości odżywcze:", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("🔥 ${(wybranySkładnik!!.kalorie_na_100 * mnoznik).toInt()} kcal")
                                Text("💪 ${String.format("%.1f", wybranySkładnik!!.bialko!! * mnoznik)}g białka")
                                Text("🍞 ${String.format("%.1f", wybranySkładnik!!.weglowodany!! * mnoznik)}g węglowodanów")
                                Text("🧈 ${String.format("%.1f", wybranySkładnik!!.tluszcze!! * mnoznik)}g tłuszczy")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { navController.navigate(Screen.Skladniki.route) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dodaj nowy składnik")
                }
            }

            TypPosilku.PRZEPIS -> {
                Text(
                    text = "Wybierz przepis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedPrzepis,
                    onExpandedChange = { expandedPrzepis = it }
                ) {
                    OutlinedTextField(
                        value = wybranyPrzepis?.nazwaprzepisu ?: "Wybierz przepis",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Przepis") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPrzepis) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expandedPrzepis,
                        onDismissRequest = { expandedPrzepis = false }
                    ) {
                        listaPrzepisow.forEach { przepis ->
                            DropdownMenuItem(
                                text = { Text(przepis.nazwaprzepisu) },
                                onClick = {
                                    wybranyPrzepis = przepis
                                    expandedPrzepis = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (wybranyPrzepis != null) {
                    OutlinedTextField(
                        value = ilosc,
                        onValueChange = { ilosc = it },
                        label = { Text("Liczba porcji") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = { navController.navigate(Screen.Przepisy.route) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dodaj nowy przepis")
                }
            }

            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⬆️ Wybierz typ posiłku powyżej",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                val iloscFloat = ilosc.toFloatOrNull()

                if (iloscFloat == null || iloscFloat <= 0) {
                    Toast.makeText(context, "Podaj prawidłową ilość", Toast.LENGTH_SHORT).show()
                    return@Button
                }

                val wpis = when (typPosilku) {
                    TypPosilku.SKLADNIK -> {
                        if (wybranySkładnik == null) {
                            Toast.makeText(context, "Wybierz składnik", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        NowyWpisDziennika(1, iloscFloat, wybranySkładnik!!.skladnikid, null)
                    }
                    TypPosilku.PRZEPIS -> {
                        if (wybranyPrzepis == null) {
                            Toast.makeText(context, "Wybierz przepis", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        NowyWpisDziennika(1, iloscFloat, null, wybranyPrzepis!!.przepisid)
                    }
                    null -> {
                        Toast.makeText(context, "Wybierz typ posiłku", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                }

                scope.launch {
                    try {
                        repository.dodajWpisDoDziennika(wpis)
                        Toast.makeText(context, "✅ Dodano do dziennika!", Toast.LENGTH_SHORT).show()
                        navController.navigate(Screen.Today.route) {
                            popUpTo(Screen.Today.route) { inclusive = true }
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = typPosilku != null && ilosc.isNotEmpty()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Dodaj do Dziennika", style = MaterialTheme.typography.titleMedium)
        }
    }
}

enum class TypPosilku {
    SKLADNIK,
    PRZEPIS
}

// --- Ekran: Dziennik ---

@Composable
fun EkranDziennik() {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var listaWpisow by remember { mutableStateOf(listOf<WpisDziennika>()) }
    var isLoading by remember { mutableStateOf(true) }
    var wpisDoEdycji by remember { mutableStateOf<WpisDziennika?>(null) }
    var wpisDoUsuniecia by remember { mutableStateOf<WpisDziennika?>(null) }

    fun odswiezDane() {
        isLoading = true
        scope.launch {
            try {
                listaWpisow = repository.pobierzDziennik(1, 30)
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd ładowania dziennika", Toast.LENGTH_SHORT).show()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        odswiezDane()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "Dziennik",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Historia ostatnich 30 dni",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (listaWpisow.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "📝",
                        style = MaterialTheme.typography.displayLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Brak wpisów w dzienniku",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Dodaj swój pierwszy posiłek w zakładce \"Dodaj\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            val wpisyPoDatach = listaWpisow.groupBy { it.data }

            LazyColumn {
                wpisyPoDatach.forEach { (data, wpisy) ->
                    item {
                        SekjaDataDziennika(data, wpisy)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(wpisy) { wpis ->
                        KartaWpisuDziennika(
                            wpis = wpis,
                            onEdit = { wpisDoEdycji = wpis },
                            onDelete = { wpisDoUsuniecia = wpis }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    wpisDoEdycji?.let { wpis ->
        DialogEdycjiWpisu(
            wpis = wpis,
            onDismiss = { wpisDoEdycji = null },
            onConfirm = { nowaIlosc ->
                val aktualizacja = NowyWpisDziennika(
                    user_id = 1,
                    ilosc = nowaIlosc,
                    skladnik_id = wpis.skladnik_id,
                    przepis_id = wpis.przepis_id
                )

                scope.launch {
                    try {
                        repository.aktualizujWpisDziennika(wpis.wpisid, aktualizacja)
                        Toast.makeText(context, "✅ Zaktualizowano!", Toast.LENGTH_SHORT).show()
                        wpisDoEdycji = null
                        odswiezDane()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Błąd aktualizacji", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }

    wpisDoUsuniecia?.let { wpis ->
        AlertDialog(
            onDismissRequest = { wpisDoUsuniecia = null },
            title = { Text("Usuń wpis") },
            text = { Text("Czy na pewno chcesz usunąć \"${wpis.nazwa}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                repository.usunWpisDziennika(wpis.wpisid)
                                Toast.makeText(context, "Usunięto", Toast.LENGTH_SHORT).show()
                                wpisDoUsuniecia = null
                                odswiezDane()
                            } catch (e: Exception) {
                                Toast.makeText(context, "Błąd usuwania", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Usuń")
                }
            },
            dismissButton = {
                TextButton(onClick = { wpisDoUsuniecia = null }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

@Composable
fun SekjaDataDziennika(data: String, wpisy: List<WpisDziennika>) {
    var sumaKcal = 0f
    var sumaBialko = 0f
    var sumaWeglowodany = 0f
    var sumaTluszcze = 0f

    wpisy.forEach { wpis ->
        sumaKcal += wpis.makro.kcal
        sumaBialko += wpis.makro.b
        sumaWeglowodany += wpis.makro.w
        sumaTluszcze += wpis.makro.t
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3F51B5))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formatujDateDziennika(data),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "${wpisy.size} ${if (wpisy.size == 1) "posiłek" else "posiłków"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${sumaKcal.toInt()} kcal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "B:${sumaBialko.toInt()}g W:${sumaWeglowodany.toInt()}g T:${sumaTluszcze.toInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun KartaWpisuDziennika(
    wpis: WpisDziennika,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (wpis.typ == "skladnik") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (wpis.typ == "skladnik") "🥗" else "🍽️",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = wpis.nazwa,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${wpis.ilosc.toInt()}${wpis.jednostka} • ${formatujCzas(wpis.czas)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MakroChip("🔥 ${wpis.makro.kcal.toInt()}", Color(0xFFFF6B6B))
                    MakroChip("💪 ${wpis.makro.b.toInt()}g", Color(0xFF4ECDC4))
                    MakroChip("🍞 ${wpis.makro.w.toInt()}g", Color(0xFFFFA500))
                    MakroChip("🧈 ${wpis.makro.t.toInt()}g", Color(0xFF95E1D3))
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Edit, "Edytuj", tint = Color(0xFF1976D2))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, "Usuń", tint = Color.Red)
                }
            }
        }
    }
}

@Composable
fun MakroChip(text: String, kolor: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = kolor.copy(alpha = 0.2f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = kolor.copy(alpha = 0.9f),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogEdycjiWpisu(
    wpis: WpisDziennika,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    val context = LocalContext.current
    var nowaIlosc by remember { mutableStateOf(wpis.ilosc.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text("Edytuj Wpis", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = wpis.nazwa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = nowaIlosc,
                    onValueChange = { nowaIlosc = it },
                    label = { Text("Nowa ilość (${wpis.jednostka})") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Anuluj")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val ilosc = nowaIlosc.toFloatOrNull()
                            if (ilosc == null || ilosc <= 0) {
                                Toast.makeText(context, "Podaj prawidłową ilość", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            onConfirm(ilosc)
                        }
                    ) {
                        Text("Zapisz")
                    }
                }
            }
        }
    }
}

fun formatujDateDziennika(dataISO: String): String {
    return try {
        val data = if (dataISO.contains("T")) {
            java.time.LocalDate.parse(dataISO.split("T")[0])
        } else {
            java.time.LocalDate.parse(dataISO)
        }

        val dzis = java.time.LocalDate.now()
        val wczoraj = dzis.minusDays(1)

        when {
            data == dzis -> "Dziś"
            data == wczoraj -> "Wczoraj"
            else -> {
                val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale("pl", "PL"))
                data.format(formatter)
            }
        }
    } catch (e: Exception) {
        Log.e("FormatujDate", "Błąd parsowania daty: $dataISO", e)
        dataISO
    }
}

fun formatujCzas(czasISO: String): String {
    return try {
        val cleanTime = czasISO.split(".")[0]
        val czas = java.time.LocalTime.parse(cleanTime)
        val formatter = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
        czas.format(formatter)
    } catch (e: Exception) {
        Log.e("FormatujCzas", "Błąd parsowania czasu: $czasISO", e)
        if (czasISO.length >= 5) {
            czasISO.substring(0, 5)
        } else {
            czasISO
        }
    }
}

// --- Ekran: Baza składników ---

@Composable
fun EkranBazySkladnikow(navController: NavController) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var listaSkladnikow by remember { mutableStateOf(listOf<Skladnik>()) }
    var showDialog by remember { mutableStateOf(false) }
    var skladnikDoEdycji by remember { mutableStateOf<Skladnik?>(null) }

    fun odswiezListe() {
        scope.launch {
            try {
                listaSkladnikow = repository.pobierzSkladniki()
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd ładowania składników", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        odswiezListe()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, "Dodaj składnik")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.ArrowBack, "Wróć")
            }

            Text("Baza Składników", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn {
                items(listaSkladnikow) { skladnik ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skladnik.nazwa, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    skladnik.opisMakroWBazie(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            IconButton(onClick = { skladnikDoEdycji = skladnik }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edytuj składnik")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog || skladnikDoEdycji != null) {
        DialogFormularzaSkladnika(
            skladnikDoEdycji = skladnikDoEdycji,
            onDismiss = {
                showDialog = false
                skladnikDoEdycji = null
            },
            onConfirm = { skladnik ->
                if (skladnikDoEdycji != null) {
                    aktualizujSkladnik(scope, repository, context, skladnik) {
                        odswiezListe()
                        skladnikDoEdycji = null
                    }
                } else {
                    dodajSkladnik(scope, repository, context, skladnik) {
                        odswiezListe()
                        showDialog = false
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogFormularzaSkladnika(
    skladnikDoEdycji: Skladnik? = null,
    onDismiss: () -> Unit,
    onConfirm: (Skladnik) -> Unit
) {
    val context = LocalContext.current
    val edycja = skladnikDoEdycji != null
    var nazwa by remember(skladnikDoEdycji) { mutableStateOf(skladnikDoEdycji?.nazwa ?: "") }
    var wybranyTyp by remember(skladnikDoEdycji) {
        mutableStateOf(TypJednostki.zKodu(skladnikDoEdycji?.jednostka ?: "g"))
    }
    var kalorie by remember(skladnikDoEdycji) { mutableStateOf(skladnikDoEdycji?.kalorie_na_100?.toString() ?: "") }
    var bialko by remember(skladnikDoEdycji) { mutableStateOf(skladnikDoEdycji?.bialko?.toString() ?: "") }
    var weglowodany by remember(skladnikDoEdycji) { mutableStateOf(skladnikDoEdycji?.weglowodany?.toString() ?: "") }
    var tluszcze by remember(skladnikDoEdycji) { mutableStateOf(skladnikDoEdycji?.tluszcze?.toString() ?: "") }
    var expandedJednostka by remember { mutableStateOf(false) }
    val opisWartosci = wybranyTyp.opisWartosciOdzywczych()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    if (edycja) "Edytuj Składnik" else "Nowy Składnik",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(value = nazwa, onValueChange = { nazwa = it }, label = { Text("Nazwa") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = expandedJednostka,
                    onExpandedChange = { expandedJednostka = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = wybranyTyp.etykieta,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jednostka") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedJednostka) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedJednostka,
                        onDismissRequest = { expandedJednostka = false }
                    ) {
                        TypJednostki.DO_WYBORU.forEach { typ ->
                            DropdownMenuItem(
                                text = { Text(typ.etykieta) },
                                onClick = {
                                    wybranyTyp = typ
                                    expandedJednostka = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(value = kalorie, onValueChange = { kalorie = it }, label = { Text("Kalorie $opisWartosci") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(value = bialko, onValueChange = { bialko = it }, label = { Text("Białko (g) $opisWartosci") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(value = weglowodany, onValueChange = { weglowodany = it }, label = { Text("Węglowodany (g) $opisWartosci") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(value = tluszcze, onValueChange = { tluszcze = it }, label = { Text("Tłuszcze (g) $opisWartosci") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Anuluj")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (nazwa.isEmpty()) {
                                Toast.makeText(context, "Podaj nazwę", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            val kal = kalorie.toFloatOrNull()
                            val b = bialko.toFloatOrNull()
                            val w = weglowodany.toFloatOrNull()
                            val t = tluszcze.toFloatOrNull()

                            if (kal == null || b == null || w == null || t == null) {
                                Toast.makeText(context, "Podaj poprawne wartości", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            onConfirm(
                                Skladnik(
                                    skladnikid = skladnikDoEdycji?.skladnikid,
                                    nazwa = nazwa,
                                    jednostka = wybranyTyp.kod,
                                    kalorie_na_100 = kal,
                                    bialko = b,
                                    weglowodany = w,
                                    tluszcze = t
                                )
                            )
                        }
                    ) {
                        Text(if (edycja) "Zapisz" else "Dodaj")
                    }
                }
            }
        }
    }
}

// --- Ekran: Szczegóły przepisu ---

@Composable
fun EkranSzczegolyPrzepisu(navController: NavController, przepisId: Int) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var szczegoly by remember { mutableStateOf<PrzepisSzczegoly?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    fun odswiezSzczegoly() {
        scope.launch {
            try {
                szczegoly = repository.pobierzPrzepisSzczegoly(przepisId)
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd ładowania", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(przepisId) {
        odswiezSzczegoly()
    }

    Scaffold(
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FloatingActionButton(onClick = { showEditDialog = true }, containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(Icons.Default.Edit, "Edytuj")
                }
                FloatingActionButton(onClick = { showDeleteDialog = true }, containerColor = MaterialTheme.colorScheme.errorContainer) {
                    Icon(Icons.Default.Delete, "Usuń", tint = Color.Red)
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.Default.ArrowBack, "Wróć")
            }

            szczegoly?.let { dane ->
                Text(dane.przepis.nazwaprzepisu, style = MaterialTheme.typography.headlineMedium)
                if (!dane.przepis.opis.isNullOrEmpty()) {
                    Text(dane.przepis.opis, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                }
                Spacer(modifier = Modifier.height(16.dp))

                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Wartości odżywcze (całość):", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("🔥 Kalorie: ${dane.podsumowanie.kcal.toInt()} kcal")
                        Text("💪 Białko: ${String.format("%.1f", dane.podsumowanie.b)} g")
                        Text("🍞 Węglowodany: ${String.format("%.1f", dane.podsumowanie.w)} g")
                        Text("🧈 Tłuszcze: ${String.format("%.1f", dane.podsumowanie.t)} g")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Składniki:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn {
                    items(dane.skladniki) { skladnik ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(skladnik.nazwa, style = MaterialTheme.typography.bodyLarge)
                                    Text("${skladnik.ilosc.toInt()}${skladnik.jednostka}", color = Color.Blue)
                                }
                                Text(
                                    "${skladnik.wyliczone.kcal.toInt()} kcal | B: ${String.format("%.1f", skladnik.wyliczone.b)}g | W: ${String.format("%.1f", skladnik.wyliczone.w)}g | T: ${String.format("%.1f", skladnik.wyliczone.t)}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
    }

    if (showEditDialog && szczegoly != null) {
        DialogEdycjiPrzepisu(
            navController, przepisId, szczegoly!!.przepis.nazwaprzepisu, szczegoly!!.przepis.opis ?: "",
            szczegoly!!.skladniki.map { WyborSkladnika(it.skladnikid, it.ilosc.toString()) },
            { showEditDialog = false },
            {
                showEditDialog = false
                odswiezSzczegoly()
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Usuń przepis") },
            text = { Text("Czy na pewno chcesz usunąć?") },
            confirmButton = {
                Button(onClick = {
                    usunPrzepis(scope, repository, context, przepisId) {
                        Toast.makeText(context, "Usunięto", Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) { Text("Usuń") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Anuluj") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogEdycjiPrzepisu(
    navController: NavController,
    przepisId: Int,
    aktualnaNazwa: String,
    aktualnyOpis: String,
    aktualneSkladniki: List<WyborSkladnika>,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { CalorieRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var nazwa by remember { mutableStateOf(aktualnaNazwa) }
    var opis by remember { mutableStateOf(aktualnyOpis) }
    var dostepneSkladniki by remember { mutableStateOf(listOf<Skladnik>()) }
    var wybraneSkladniki by remember { mutableStateOf(aktualneSkladniki) }

    LaunchedEffect(Unit) {
        try {
            dostepneSkladniki = repository.pobierzSkladniki()
        } catch (e: Exception) {
        }
    }

    AlertDialog(onDismissRequest = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp)) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(24.dp).fillMaxWidth()) {
                Text("Edytuj Przepis", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = nazwa, onValueChange = { nazwa = it }, label = { Text("Nazwa") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = opis, onValueChange = { opis = it }, label = { Text("Opis") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Składniki:")
                    IconButton(onClick = { wybraneSkladniki = wybraneSkladniki + WyborSkladnika(null, "") }) { Icon(Icons.Default.Add, "Dodaj") }
                }

                LazyColumn(modifier = Modifier.weight(1f, fill = false).heightIn(max = 250.dp)) {
                    itemsIndexed(wybraneSkladniki) { i, w ->
                        WierszWyboruSkladnika(
                            w,
                            dostepneSkladniki,
                            { id -> wybraneSkladniki = wybraneSkladniki.toMutableList().apply { this[i] = this[i].copy(skladnikId = id) } },
                            { il -> wybraneSkladniki = wybraneSkladniki.toMutableList().apply { this[i] = this[i].copy(ilosc = il) } },
                            { wybraneSkladniki = wybraneSkladniki.filterIndexed { idx, _ -> idx != i } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Anuluj") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (nazwa.isEmpty()) {
                            Toast.makeText(context, "Podaj nazwę", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val sk = wybraneSkladniki.mapNotNull { w ->
                            val id = w.skladnikId
                            val il = w.ilosc.toFloatOrNull()
                            if (id != null && il != null && il > 0) SkladnikWPrzepisieRequest(id, il) else null
                        }
                        if (sk.isEmpty()) {
                            Toast.makeText(context, "Dodaj składnik", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        aktualizujPrzepis(scope, repository, context, przepisId, nazwa, opis, sk, onSuccess)
                    }) { Text("Zapisz") }
                }
            }
        }
    }
}

fun aktualizujPrzepis(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    przepisId: Int,
    nazwa: String,
    opis: String,
    skladniki: List<SkladnikWPrzepisieRequest>,
    onSuccess: () -> Unit
) {
    scope.launch {
        try {
            repository.aktualizujPrzepis(przepisId, nazwa, opis, skladniki)
            Toast.makeText(context, "✅ Zaktualizowano!", Toast.LENGTH_SHORT).show()
            onSuccess()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd", Toast.LENGTH_SHORT).show()
        }
    }
}

fun usunPrzepis(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    przepisId: Int,
    onSuccess: () -> Unit
) {
    scope.launch {
        try {
            repository.usunPrzepis(przepisId)
            onSuccess()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd", Toast.LENGTH_SHORT).show()
        }
    }
}

// --- Repozytorium: składniki ---

fun dodajSkladnik(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    skladnik: Skladnik,
    onSuccess: () -> Unit
) {
    scope.launch {
        try {
            repository.dodajSkladnik(skladnik)
            Toast.makeText(context, "✅ Dodano składnik!", Toast.LENGTH_SHORT).show()
            onSuccess()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

fun aktualizujSkladnik(
    scope: kotlinx.coroutines.CoroutineScope,
    repository: CalorieRepository,
    context: android.content.Context,
    skladnik: Skladnik,
    onSuccess: () -> Unit
) {
    scope.launch {
        try {
            repository.aktualizujSkladnik(skladnik)
            Toast.makeText(context, "✅ Zaktualizowano składnik!", Toast.LENGTH_SHORT).show()
            onSuccess()
        } catch (e: Exception) {
            Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
