package com.toko.kasir

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toko.kasir.ui.BarcodeScannerView
import com.toko.kasir.ui.PosViewModel
import java.text.NumberFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                KasirApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirApp(viewModel: PosViewModel = viewModel()) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val cart by viewModel.cart.collectAsState()
    val products by viewModel.products.collectAsState()
    val feedback by viewModel.scanFeedback.collectAsState()
    var showCheckoutDialog by remember { mutableStateOf(false) }

    val total = cart.sumOf { it.subtotal }
    val rupiah = remember { NumberFormat.getCurrencyInstance(Locale("id", "ID")) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Kasir Toko", fontWeight = FontWeight.Bold) })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = "Kasir") },
                    label = { Text("Kasir & Scan") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = "Produk") },
                    label = { Text("Produk (${products.size})") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            feedback?.let { msg ->
                AssistChip(
                    onClick = { viewModel.clearFeedback() },
                    label = { Text(msg) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (selectedTab == 0) {
                if (hasCameraPermission) {
                    BarcodeScannerView(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        onBarcodeDetected = { code -> viewModel.onBarcodeScanned(code) }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                            Text("Izinkan Kamera untuk Scan Barcode")
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f).padding(16.dp)) {
                    items(cart, key = { it.product.barcode }) { item ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.product.name, fontWeight = FontWeight.SemiBold)
                                    Text(rupiah.format(item.product.price), style = MaterialTheme.typography.bodySmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.updateQty(item.product.barcode, -1) }) {
                                        Icon(Icons.Default.Remove, contentDescription = "Kurangi")
                                    }
                                    Text("${item.quantity}", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { viewModel.updateQty(item.product.barcode, 1) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Tambah")
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Belanja", style = MaterialTheme.typography.labelMedium)
                            Text(rupiah.format(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showCheckoutDialog = true },
                            enabled = cart.isNotEmpty()
                        ) {
                            Text("Bayar")
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    items(products, key = { it.barcode }) { product ->
                        ListItem(
                            headlineContent = { Text(product.name, fontWeight = FontWeight.Medium) },
                            supportingContent = { Text("Barcode: ${product.barcode} • Stok: ${product.stock}") },
                            trailingContent = { Text(rupiah.format(product.price), fontWeight = FontWeight.Bold) }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showCheckoutDialog) {
        var cashInput by remember { mutableStateOf(total.toString()) }
        val cash = cashInput.toLongOrNull() ?: 0L
        val change = (cash - total).coerceAtLeast(0L)

        AlertDialog(
            onDismissRequest = { showCheckoutDialog = false },
            title = { Text("Pembayaran") },
            text = {
                Column {
                    Text("Total: ${rupiah.format(total)}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cashInput,
                        onValueChange = { cashInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Uang Tunai (Rp)") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Kembalian: ${rupiah.format(change)}")
                }
            },
            confirmButton = {
                Button(
                    enabled = cash >= total,
                    onClick = {
                        viewModel.checkout(cash) { showCheckoutDialog = false }
                    }
                ) {
                    Text("Selesaikan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCheckoutDialog = false }) { Text("Batal") }
            }
        )
    }
}
