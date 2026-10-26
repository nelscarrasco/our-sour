package com.example.oursour.view

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
fun EscanerQrScreen(navController: NavHostController) {
    val context = LocalContext.current
    var resultado by remember { mutableStateOf("") }

    // lanza la pantalla de escaneo de ZXing y recibe el texto del QR
    val escaner = rememberLauncherForActivityResult(ScanContract()) { scan ->
        resultado = if (scan.contents == null) "Escaneo cancelado" else scan.contents
    }

    fun abrirEscaner() {
        val opciones = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            .setPrompt("Apunta la camara al codigo QR")
            .setBeepEnabled(true)
            .setOrientationLocked(false)
        escaner.launch(opciones)
    }

    // el permiso de camara se pide en tiempo de ejecucion; si lo da, abre el escaner
    val permisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) abrirEscaner() else resultado = "Permiso de camara denegado"
    }

    fun escanear() {
        val tienePermiso = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (tienePermiso) abrirEscaner() else permisoCamara.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Encabezado("Escanear QR", navController)

        Text(
            text = "Escanea el codigo QR de un producto Our Sour para ver su informacion.",
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Button(
            onClick = { escanear() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Abrir camara", fontSize = 16.sp)
        }

        if (resultado.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Resultado",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(text = resultado, fontSize = 16.sp)
                }
            }
        }
    }
}
