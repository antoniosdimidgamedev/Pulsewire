package dev.pulsewire.android.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.callbackFlow

class LocationPickerActivity : ComponentActivity() {

    private val locationPermission = remember { android.Manifest.permission.ACCESS_FINE_LOCATION }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PulsewireTheme {
                LocationPickerScreen(
                    onLocationPicked = { latitude, longitude, name ->
                        val result = Intent()
                        result.putExtra("latitude", latitude)
                        result.putExtra("longitude", longitude)
                        result.putExtra("location_name", name)
                        setResult(android.app.Activity.RESULT_OK, result)
                        finish()
                    },
                    onCancel = { finish() },
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LocationPickerScreen(
    onLocationPicked: (Double, Double, String?) -> Unit,
    onCancel: () -> Unit,
) {
    val locationManager = remember { android.app.Activity.currentContext?.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(locationManager) {
        if (locationManager != null) {
            val callback = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    currentLocation = location
                }
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String?) {}
                override fun onProviderDisabled(provider: String?) {}
            }

            val flow = callbackFlow<Location> {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0f, this)
                awaitClose { locationManager.removeUpdates(this) }
            }.flow

            collectFlow(flow) { location ->
                currentLocation = location
                isLoading = false
            }
        } else {
            isLoading = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(
                hostState = remember { SnackbarHostState() },
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (isLoading) {
                LoadingPane()
            } else if (currentLocation == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = androidx.compose.ui.Alignment.Center,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    androidx.compose.material3.Text(text = "Getting location...")
                    Button(onClick = {
                        // Request location again
                    }) {
                        androidx.compose.material3.Text(text = "Retry")
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = androidx.compose.ui.Alignment.Center,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    androidx.compose.material3.Text(
                        text = "Current Location",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(16.dp))
                    androidx.compose.material3.Text(
                        text = "${currentLocation.latitude}, ${currentLocation.longitude}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                onLocationPicked(currentLocation.latitude, currentLocation.longitude, "Current location")
                            },
                            enabled = !currentLocation.latitude.isNaN() && !currentLocation.longitude.isNaN(),
                        ) {
                            androidx.compose.material3.Text(text = "Send Location")
                        }
                        Button(
                            onClick = onCancel,
                        ) {
                            androidx.compose.material3.Text(text = "Cancel")
                        }
                    }
                }
            }
        }
    }
}
