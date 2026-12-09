package com.toko.kasir.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toko.kasir.data.AppDatabase
import com.toko.kasir.data.ProductEntity
import com.toko.kasir.data.TransactionEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartItem(
    val product: ProductEntity,
    val quantity: Int = 1
) {
    val subtotal: Long get() = product.price * quantity
}

class PosViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).productDao()

    val products: StateFlow<List<ProductEntity>> = dao.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = dao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _scanFeedback = MutableStateFlow<String?>(null)
    val scanFeedback: StateFlow<String?> = _scanFeedback.asStateFlow()

    private var lastScannedCode = ""
    private var lastScanTime = 0L

    init {
        seedInitialProducts()
    }

    private fun seedInitialProducts() {
        viewModelScope.launch {
            if (dao.getProductByBarcode("8998866200011") == null) {
                listOf(
                    ProductEntity("8998866200011", "Indomie Goreng Original", 3500, 48, "Makanan"),
                    ProductEntity("8996001600269", "Teh Botol Sosro 450ml", 5000, 30, "Minuman"),
                    ProductEntity("8992761139018", "Aqua Air Mineral 600ml", 4000, 60, "Minuman"),
                    ProductEntity("8999999001122", "Minyak Goreng 1 Liter", 18500, 20, "Sembako"),
                    ProductEntity("8991002101128", "Kopi Kapal Api Special 165g", 16000, 25, "Minuman")
                ).forEach { dao.insertProduct(it) }
            }
        }
    }

    fun onBarcodeScanned(barcode: String) {
        val now = System.currentTimeMillis()
        if (barcode == lastScannedCode && now - lastScanTime < 1500) return
        lastScannedCode = barcode
        lastScanTime = now

        viewModelScope.launch {
            val product = dao.getProductByBarcode(barcode)
            if (product != null) {
                addToCart(product)
                _scanFeedback.value = "Ditambahkan: ${product.name}"
            } else {
                _scanFeedback.value = "Barcode $barcode belum terdaftar!"
            }
        }
    }

    fun addToCart(product: ProductEntity) {
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.product.barcode == product.barcode }
        if (index >= 0) {
            val existing = current[index]
            current[index] = existing.copy(quantity = existing.quantity + 1)
        } else {
            current.add(CartItem(product, 1))
        }
        _cart.value = current
    }

    fun updateQty(barcode: String, delta: Int) {
        val current = _cart.value.toMutableList()
        val index = current.indexOfFirst { it.product.barcode == barcode }
        if (index >= 0) {
            val newQty = current[index].quantity + delta
            if (newQty <= 0) current.removeAt(index)
            else current[index] = current[index].copy(quantity = newQty)
            _cart.value = current
        }
    }

    fun clearFeedback() {
        _scanFeedback.value = null
    }

    fun addProduct(barcode: String, name: String, price: Long, stock: Int) {
        viewModelScope.launch {
            dao.insertProduct(ProductEntity(barcode, name, price, stock))
        }
    }

    fun checkout(cashPaid: Long, onSuccess: (TransactionEntity) -> Unit) {
        val items = _cart.value
        if (items.isEmpty()) return
        val total = items.sumOf { it.subtotal }
        val change = cashPaid - total
        if (change < 0) return

        viewModelScope.launch {
            items.forEach { dao.reduceStock(it.product.barcode, it.quantity) }
            val trx = TransactionEntity(
                totalAmount = total,
                cashPaid = cashPaid,
                changeAmount = change,
                itemCount = items.sumOf { it.quantity }
            )
            dao.insertTransaction(trx)
            _cart.value = emptyList()
            onSuccess(trx)
        }
    }
}
