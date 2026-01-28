package com.alvaror.pmydm_ud5ac2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.alvaror.pmydm_ud5ac2.ui.theme.PMyDM_UD5AC2Theme
import android.Manifest //
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult //
import androidx.activity.result.contract.ActivityResultContracts //
import androidx.compose.foundation.layout.* //
import androidx.compose.material3.* //
import androidx.compose.runtime.* //
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext //
import androidx.compose.ui.unit.dp //
import com.google.android.gms.location.FusedLocationProviderClient //
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices //
import com.google.android.gms.location.Priority

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LocationScreen()
        }
    }
}

@Composable
fun LocationScreen() {
    val context = LocalContext.current
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Estados para la UI
    var infoMessage by remember { mutableStateOf("Permisos requeridos") }
    var latText by remember { mutableStateOf("Latitud: -") }
    var lonText by remember { mutableStateOf("Longitud: -") }
    var accuracy by remember { mutableStateOf<Float?>(null) } // Nuevo estado para la precisión
    var hasPermission by remember { mutableStateOf(false) }

    // Configuración de la petición de alta precisión
    val locationRequest = remember {
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L) // Actualiza cada 3 seg
            .setMinUpdateIntervalMillis(1500L)
            .build()
    }

    // Callback que recibe los datos
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val last = result.lastLocation ?: return
                latText = "Latitud: ${last.latitude}"
                lonText = "Longitud: ${last.longitude}"
                accuracy = last.accuracy // Guardamos la precisión en metros
                infoMessage = "Ubicación actualizada"
            }
        }
    }

    // Gestión del ciclo de vida (Activar/Desactivar GPS)
    DisposableEffect(hasPermission) {
        if (hasPermission) {
            try {
                fusedClient.requestLocationUpdates(locationRequest, locationCallback, context.mainLooper)
            } catch (e: SecurityException) {
                infoMessage = "Error: ${e.message}"
            }
        }
        onDispose {
            fusedClient.removeLocationUpdates(locationCallback) // Detiene la ubicación al salir
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results.values.all { it }
        if (!hasPermission) infoMessage = "No se han concedido los permisos."
    }

    // Interfaz de Usuario (UI)
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Geolocalización", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))

        Text(infoMessage, color = if (hasPermission) Color.Unspecified else Color.Red)

        Spacer(modifier = Modifier.height(16.dp))
        Text(latText, style = MaterialTheme.typography.bodyLarge)
        Text(lonText, style = MaterialTheme.typography.bodyLarge)

        // Mostrar la precisión solo si tenemos el dato
        Text(
            text = "Precisión: ${accuracy?.let { "${it}m" } ?: "-"}",
            color = if ((accuracy ?: 100f) < 20f) Color(0xFF2E7D32) else Color(0xFFE65100)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }) {
            Text("Activar ubicación")
        }
    }
}

// Función auxiliar simple para pedir la última posición conocida
@SuppressLint("MissingPermission")
fun obtenerUbicacion(
    client: FusedLocationProviderClient,
    onStatusChange: (String) -> Unit,
    onLocationReceived: (String) -> Unit
) {
    client.lastLocation.addOnSuccessListener { location ->
        if (location != null) {
            onStatusChange("Ubicación obtenida con éxito")
            // Ahora incluimos las etiquetas Latitud y Longitud
            onLocationReceived("Latitud: ${location.latitude} \nLongitud: ${location.longitude}")
        } else {
            onStatusChange("Sin última ubicación, activa el GPS")
        }
    }
}