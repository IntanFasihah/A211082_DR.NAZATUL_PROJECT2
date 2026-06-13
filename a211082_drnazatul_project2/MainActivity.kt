package com.example.a211082_drnazatul_project2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.a211082_drnazatul_project2.data.AppDatabase
import com.example.a211082_drnazatul_project2.data.PlaceRepository
import com.example.a211082_drnazatul_project2.data.PlaceEntity

val PrimaryThemeColor = Color(0xFF1A237E)
val SecondaryAccentColor = Color(0xFF303F9F)
val ContentTextColor = Color(0xFF212121)
val LightBgColor = Color(0xFFF8F9FA)
val UniformCardShape = RoundedCornerShape(16.dp)
val MapsTealColor = Color(0xFF007A87)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            MaterialTheme {
                val navController = rememberNavController()
                val context = LocalContext.current
                val db = AppDatabase.getDatabase(context)
                val repository = PlaceRepository(db.placeDao())
                val viewModel = remember { OnRoadViewModel(repository) }

                NavHost(navController = navController, startDestination = "map") {

                    composable("map") { MapScreen(viewModel, navController) }
                    composable("summary") { SummaryScreen(viewModel, navController) }
                    composable("saved") { SavedPlacesScreen(viewModel, navController) }
                    composable("add_place") { AddPlaceScreen(viewModel, navController) }
                    composable("profile") { ProfileScreen(viewModel, navController) }
                    composable("conditions") { RoadConditionsScreen(viewModel, navController) }
                    composable("community_reports") { CommunityReportsScreen(viewModel, navController) }
                    composable("fuel_calculator") {
                        FuelCalculatorScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val uiState = viewModel.uiState
    var searchInput by remember { mutableStateOf("") }
    var startingPointInput by remember { mutableStateOf("") }

    var showBottomSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Immersive Map View Layer
        Image(
            painter = painterResource(id = R.drawable.maps),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Uniform Floating Search Bar Controller & App Name Branding Header
        if (!uiState.isRouting) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 44.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = "OnRoad",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryThemeColor,
                    style = TextStyle(
                        shadow = Shadow(
                            color = Color.White,
                            offset = Offset(2f, 2f),
                            blurRadius = 4f
                        )
                    ),
                    modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.98f),
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(22.dp))
                        BasicTextField(
                            value = searchInput,
                            onValueChange = { searchInput = it },
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ContentTextColor),
                            decorationBox = { innerTextField ->
                                if (searchInput.isEmpty()) {
                                    Text("Search destination...", color = Color.Gray, fontSize = 16.sp)
                                }
                                innerTextField()
                            }
                        )
                        if (searchInput.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    viewModel.updateDestination(searchInput, true)
                                    searchInput = ""
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PrimaryThemeColor)
                            }
                        }
                    }
                }
            }
        }

        // 3. Multi-Input Panel (Active Route Planning State - Leverages Location Sensors)
        if (uiState.isRouting) {
            LaunchedEffect(Unit) {
                viewModel.trackLocationAndFetchWeather(context)
            }

            // Update starting point to coordinates when they become available
            LaunchedEffect(uiState.currentLatitude, uiState.currentLongitude) {
                if (uiState.currentLatitude != 0.0 && uiState.currentLongitude != 0.0) {
                    if (startingPointInput.isEmpty() || startingPointInput == "Locating..." || startingPointInput == "Your location") {
                        startingPointInput = "${uiState.currentLatitude}, ${uiState.currentLongitude}"
                    }
                } else {
                    if (startingPointInput.isEmpty()) {
                        startingPointInput = "Locating..."
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 52.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = UniformCardShape,
                    color = Color.White,
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Box(modifier = Modifier.size(14.dp)) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = CircleShape,
                                    border = BorderStroke(2.dp, Color.Black),
                                    color = Color.White
                                ) {}
                            }

                            Column(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                repeat(3) {
                                    Box(modifier = Modifier.size(3.dp).background(Color.Gray, CircleShape))
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Starting Point Field
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, MapsTealColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = startingPointInput,
                                        onValueChange = { startingPointInput = it },
                                        modifier = Modifier.weight(1f),
                                        textStyle = TextStyle(fontSize = 16.sp, color = ContentTextColor),
                                        decorationBox = { innerTextField ->
                                            if (startingPointInput.isEmpty()) {
                                                Text(
                                                    text = "Choose starting point, or click on th",
                                                    color = Color.Gray,
                                                    fontSize = 16.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                    Icon(Icons.Default.Search, null, tint = MapsTealColor, modifier = Modifier.size(22.dp))
                                }
                            }

                            // Destination Field
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color.LightGray)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setRouting(false) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = uiState.destination,
                                        color = ContentTextColor,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.trackLocationAndFetchWeather(context)
                            if (uiState.currentLatitude != 0.0 && uiState.currentLongitude != 0.0) {
                                startingPointInput = "${uiState.currentLatitude}, ${uiState.currentLongitude}"
                            } else {
                                startingPointInput = "Locating..."
                            }
                        },
                    shape = UniformCardShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE0F7FA),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = MapsTealColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        // Find this section inside your MapScreen Composable layout:
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Your location",
                                color = ContentTextColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (uiState.currentLatitude != 0.0) {
                                Text(
                                    text = "Lat: ${String.format("%.4f", uiState.currentLatitude)}, Lng: ${String.format("%.4f", uiState.currentLongitude)}",
                                    color = Color(0xFF575757),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            } else {
                                Text(
                                    text = "Locating your hardware...",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Dashboard Bottom Menu Controller
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                        .clickable { showBottomSheet = true }
                )
                Spacer(modifier = Modifier.height(20.dp))

                if (uiState.isRouting) {
                    Button(
                        onClick = { navController.navigate("summary") },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryThemeColor)
                    ) {
                        Icon(Icons.Default.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Start Navigation", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { showBottomSheet = true }) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = PrimaryThemeColor, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Explore", fontSize = 12.sp, color = PrimaryThemeColor, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { navController.navigate("saved") }) {
                            Icon(Icons.Default.FavoriteBorder, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Saved", fontSize = 12.sp, color = ContentTextColor, fontWeight = FontWeight.Medium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { navController.navigate("profile") }) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Profile", fontSize = 12.sp, color = ContentTextColor, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        if (showBottomSheet) {
            ModalBottomSheet(onDismissRequest = { showBottomSheet = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                    Text("Explore Nearby Places", color = ContentTextColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("PTSL UKM", modifier = Modifier.padding(vertical = 6.dp), fontSize = 16.sp, color = ContentTextColor, fontWeight = FontWeight.Medium)
                    Text("CIMB Bank", modifier = Modifier.padding(vertical = 6.dp), fontSize = 16.sp, color = ContentTextColor, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val places = viewModel.savedPlaces.collectAsState(initial = emptyList()).value
    val dest = viewModel.uiState.destination
    val isSaved = places.any { it.name == dest }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Trip Summary", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(90.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Trip Finished!", color = ContentTextColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)

            ElevatedCard(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                shape = UniformCardShape,
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dest, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ContentTextColor)
                    IconButton(
                        onClick = {
                            if (isSaved) {
                                val place = places.find { it.name == dest }
                                if (place != null) viewModel.deletePlace(place)
                            } else {
                                viewModel.addPlace(dest)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isSaved) Color.Red else Color.Gray
                        )
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.setRouting(false)
                    navController.navigate("map") {
                        popUpTo(0)
                        launchSingleTop = true
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryThemeColor)
            ) {
                Text("Back to Dashboard", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedPlacesScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val places = viewModel.savedPlaces.collectAsState(initial = emptyList()).value

    Scaffold(
        containerColor = LightBgColor,
        topBar = {
            TopAppBar(
                title = { Text("Saved Places", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = PrimaryThemeColor)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("add_place") }, containerColor = PrimaryThemeColor, contentColor = Color.White) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    ) { padding ->
        if (places.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No saved places yet", color = Color.Gray, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(places) { place ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.updateDestination(place.name, true)
                            navController.navigate("map")
                        },
                        shape = UniformCardShape,
                        colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = LightBgColor, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.padding(10.dp), tint = PrimaryThemeColor)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(place.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = ContentTextColor)
                                Text("Tap to view direction routes", color = Color.Gray, fontSize = 12.sp)
                            }
                            IconButton(onClick = { viewModel.deletePlace(place) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFC62828))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlaceScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    var name by remember { mutableStateOf("") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Place", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = PrimaryThemeColor)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Enter destination location name") },
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                textStyle = TextStyle(color = ContentTextColor, fontSize = 16.sp),
                shape = UniformCardShape,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryThemeColor, focusedLabelColor = PrimaryThemeColor)
            )

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addPlace(name)
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).align(Alignment.BottomCenter),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryThemeColor)
            ) {
                Text("Save", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val places by viewModel.savedPlaces.collectAsState(initial = emptyList())
    Scaffold(
        containerColor = LightBgColor,
        topBar = {
            TopAppBar(
                title = { Text("Profile", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = PrimaryThemeColor)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(90.dp), shadowElevation = 2.dp) {
                Icon(Icons.Default.Person, null, modifier = Modifier.padding(20.dp), tint = PrimaryThemeColor)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("User", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ContentTextColor)
            Text("Exploring journeys flawlessly", color = Color.Gray, fontSize = 14.sp)

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp), color = Color.LightGray.copy(alpha = 0.5f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("24", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = PrimaryThemeColor)
                    Text("Total Trips", fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${places.size}", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = PrimaryThemeColor)
                    Text("Saved Places", fontSize = 13.sp, color = Color.Gray, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Smart Driving Tools",
                modifier = Modifier.align(Alignment.Start).padding(bottom = 12.dp, start = 4.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable { navController.navigate("conditions") },
                    shape = UniformCardShape,
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = PrimaryThemeColor, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Road Conditions", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ContentTextColor)
                            Text("Weather & Sensor Dynamics", color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.KeyboardArrowRight, null, tint = Color.Gray)
                    }
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable { navController.navigate("community_reports") },
                    shape = UniformCardShape,
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = PrimaryThemeColor, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Community Reports", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ContentTextColor)
                            Text("Network crowdsourced hazards logs", color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.KeyboardArrowRight, null, tint = Color.Gray)
                    }
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().clickable { navController.navigate("fuel_calculator") },
                    shape = UniformCardShape,
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = PrimaryThemeColor, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Fuel Calculator & Reports", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ContentTextColor)
                            Text("Trip cost & utilization estimates", color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.KeyboardArrowRight, null, tint = Color.Gray)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadConditionsScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val state = viewModel.uiState
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.trackLocationAndFetchWeather(context)
    }

    Scaffold(
        containerColor = LightBgColor,
        topBar = {
            TopAppBar(
                title = { Text("Live Road Conditions", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryThemeColor)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp).fillMaxSize()) {
            if (state.isLoadingWeather) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryThemeColor)
                }
            } else {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = UniformCardShape,
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(text = "🌡️ Temperature: ${String.format("%.1f", state.currentTemperature)}°C", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ContentTextColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "💨 Wind Speed: ${String.format("%.1f", state.currentWindSpeed)} km/h", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ContentTextColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = "📍 Location: Lat ${String.format("%.4f", state.currentLatitude)}, Lon ${String.format("%.4f", state.currentLongitude)}", fontSize = 13.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityReportsScreen(viewModel: OnRoadViewModel, navController: NavHostController) {
    val state = viewModel.uiState
    var locInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.listenToCommunityReports()
    }

    Scaffold(
        containerColor = LightBgColor,
        topBar = {
            TopAppBar(
                title = { Text("Community Hazards", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = PrimaryThemeColor)
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = UniformCardShape,
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Report Road Hazard", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ContentTextColor)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(value = locInput, onValueChange = { locInput = it }, label = { Text("Location Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = typeInput, onValueChange = { typeInput = it }, label = { Text("Hazard Type (Flood, Pothole)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text("Additional Details") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (locInput.isNotBlank() && typeInput.isNotBlank()) {
                                viewModel.sendHazardReport(locInput, typeInput, descInput)
                                locInput = ""
                                typeInput = ""
                                descInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SecondaryAccentColor)
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("Live Reports Around You", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = PrimaryThemeColor)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.isCloudLoading) {
                Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PrimaryThemeColor)
                }
            } else if (state.communityReports.isEmpty()) {
                Text("No network hazard logs active.", color = Color.Gray, modifier = Modifier.padding(8.dp))
            } else {
                state.communityReports.forEach { report ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        shape = UniformCardShape,
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("📍 Location: ${report.locationName}", fontWeight = FontWeight.Bold, color = ContentTextColor, fontSize = 15.sp)
                            Text("⚠️ Alert: ${report.hazardType}", color = Color(0xFFE65100), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (report.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Details: ${report.description}", fontSize = 13.sp, color = Color.DarkGray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FuelCalculatorScreen(onBack: () -> Unit) {
    var distanceInput by remember { mutableStateOf("") }
    val fixedConsumption = 7.0
    val fixedPrice = 3.72

    var calculatedCost by remember { mutableStateOf<Double?>(null) }
    var fuelNeeded by remember { mutableStateOf<Double?>(null) }

    Scaffold(
        containerColor = LightBgColor,
        topBar = {
            TopAppBar(
                title = { Text("Fuel Cost Calculator", fontWeight = FontWeight.Bold, color = PrimaryThemeColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryThemeColor)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = UniformCardShape,
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Calculate Trip Expense", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ContentTextColor)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = distanceInput,
                        onValueChange = { distanceInput = it },
                        label = { Text("Distance (km)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = PrimaryThemeColor, focusedLabelColor = PrimaryThemeColor)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            val distance = distanceInput.toDoubleOrNull()
                            if (distance != null) {
                                val needed = (distance / 100) * fixedConsumption
                                fuelNeeded = needed
                                calculatedCost = needed * fixedPrice
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryThemeColor)
                    ) {
                        Text("Calculate Expenses", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (calculatedCost != null && fuelNeeded != null) {
                Spacer(modifier = Modifier.height(24.dp))
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = UniformCardShape,
                    colors = CardDefaults.elevatedCardColors(containerColor = Color(0xEFE8EAF6))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Estimation Results", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PrimaryThemeColor)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Fuel Required: ${String.format("%.2f", fuelNeeded)} Liters", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Estimated Cost: RM ${String.format("%.2f", calculatedCost)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }
        }
    }
}