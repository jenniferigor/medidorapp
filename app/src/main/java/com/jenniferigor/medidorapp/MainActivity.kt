package com.jenniferigor.medidorapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppPrincipal()
                }
            }
        }
    }
}

// --- GESTIÓN DE PANTALLAS NATIVA (Evita errores de librerías) ---
@Composable
fun AppPrincipal() {
    val contexto = LocalContext.current
    // Conexión segura con el DbHelper que ya creamos y compiló bien
    val dbHelper = remember { MedidorDbHelper(contexto) }

    // Variable de estado para controlar la navegación ("formulario" o "lista")
    var pantallaActual by remember { mutableStateOf("formulario") }

    if (pantallaActual == "formulario") {
        PantallaFormulario(
            dbHelper = dbHelper,
            onNavegarALista = { pantallaActual = "lista" }
        )
    } else {
        PantallaLista(
            dbHelper = dbHelper,
            onVolver = { pantallaActual = "formulario" }
        )
    }
}

// --- PANTALLA 1: FORMULARIO DE INGRESO ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaFormulario(dbHelper: MedidorDbHelper, onNavegarALista: () -> Unit) {
    var valorMedidor by remember { mutableStateOf("") }
    var fechaLectura by remember { mutableStateOf("") }

    val opcionesGasto = listOf("Agua", "Luz", "Gas")
    var expandido by remember { mutableStateOf(false) }
    var gastoSeleccionado by remember { mutableStateOf(opcionesGasto[0]) }

    val contexto = LocalContext.current

    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        fechaLectura = sdf.format(Date())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Registro de Medidores",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = expandido,
            onExpandedChange = { expandido = !expandido }
        ) {
            OutlinedTextField(
                value = gastoSeleccionado,
                onValueChange = {},
                readOnly = true,
                label = { Text("Tipo de Medidor") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandido,
                onDismissRequest = { expandido = false }
            ) {
                opcionesGasto.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion) },
                        onClick = {
                            gastoSeleccionado = opcion
                            expandido = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = valorMedidor,
            onValueChange = { valorMedidor = it },
            label = { Text("Valor de la Lectura") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = fechaLectura,
            onValueChange = { fechaLectura = it },
            label = { Text("Fecha (dd/mm/aaaa)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val valorNum = valorMedidor.toDoubleOrNull()
                if (valorNum != null && fechaLectura.isNotBlank()) {
                    val idInsertado = dbHelper.insertarMedicion(gastoSeleccionado, valorNum, fechaLectura)
                    if (idInsertado > -1) {
                        Toast.makeText(contexto, "¡Lectura guardada con éxito!", Toast.LENGTH_SHORT).show()
                        valorMedidor = ""
                    } else {
                        Toast.makeText(contexto, "Error al guardar en la base de datos", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(contexto, "Por favor, ingresa un valor válido", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar Lectura")
        }

        OutlinedButton(
            onClick = onNavegarALista,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver Historial de Consumos")
        }
    }
}

// --- PANTALLA 2: LISTADO DE CONSUMOS HISTÓRICOS ---
@Composable
fun PantallaLista(dbHelper: MedidorDbHelper, onVolver: () -> Unit) {
    // Estado para recordar la lista cargada desde la base de datos
    val listaMediciones = remember { dbHelper.obtenerTodasLasMediciones() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Historial de Lecturas",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (listaMediciones.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text("No hay registros ingresados aún.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listaMediciones) { medicion ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Medidor: ${medicion["tipoGasto"]}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Consumo registrado: ${medicion["valorMedidor"]}")
                            Text(text = "Fecha de lectura: ${medicion["fechaLectura"]}")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onVolver,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver al Formulario")
        }
    }
}