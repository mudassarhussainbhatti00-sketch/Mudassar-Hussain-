package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Bill
import com.example.data.model.BillItem
import com.example.data.model.Product
import com.example.data.repository.AppRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BillViewModel(private val repository: AppRepository) : ViewModel() {

    // Moshi adapter for converting lists of BillItem to/from JSON string
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, BillItem::class.java)
    val billItemsAdapter = moshi.adapter<List<BillItem>>(listType)

    // Flow of products in catalog
    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Flow of historical bills
    val bills: StateFlow<List<Bill>> = repository.allBills
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active Bill State
    private val _activeCustomerName = MutableStateFlow("")
    val activeCustomerName: StateFlow<String> = _activeCustomerName.asStateFlow()

    private val _activeCustomerPhone = MutableStateFlow("")
    val activeCustomerPhone: StateFlow<String> = _activeCustomerPhone.asStateFlow()

    private val _activeItems = MutableStateFlow<List<BillItem>>(emptyList())
    val activeItems: StateFlow<List<BillItem>> = _activeItems.asStateFlow()

    private val _activeDiscount = MutableStateFlow(0.0)
    val activeDiscount: StateFlow<Double> = _activeDiscount.asStateFlow()

    private val _activeTax = MutableStateFlow(0.0)
    val activeTax: StateFlow<Double> = _activeTax.asStateFlow()

    private val _activeIsPaid = MutableStateFlow(true)
    val activeIsPaid: StateFlow<Boolean> = _activeIsPaid.asStateFlow()

    // Calculated fields based on state
    val activeSubtotal: StateFlow<Double> = _activeItems.map { items ->
        items.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val activeTotal: StateFlow<Double> = combine(
        activeSubtotal,
        _activeDiscount,
        _activeTax
    ) { subtotal, discount, tax ->
        (subtotal - discount + tax).coerceAtLeast(0.0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Product setup functions
    fun addProduct(name: String, price: Double, category: String = "General") {
        viewModelScope.launch {
            if (name.isNotBlank() && price >= 0) {
                repository.insertProduct(Product(name = name, price = price, category = category))
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun deleteProductById(id: Int) {
        viewModelScope.launch {
            repository.deleteProductById(id)
        }
    }

    // Active Bill Builder functions
    fun setCustomerInfo(name: String, phone: String) {
        _activeCustomerName.value = name
        _activeCustomerPhone.value = phone
    }

    fun setDiscount(amount: Double) {
        _activeDiscount.value = amount
    }

    fun setTax(amount: Double) {
        _activeTax.value = amount
    }

    fun setPaidStatus(paid: Boolean) {
        _activeIsPaid.value = paid
    }

    fun addItemToBill(name: String, price: Double, quantity: Int) {
        if (name.isBlank() || price < 0 || quantity <= 0) return
        
        val currentList = _activeItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        
        if (index != -1) {
            val existing = currentList[index]
            currentList[index] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            currentList.add(BillItem(name = name, price = price, quantity = quantity))
        }
        _activeItems.value = currentList
    }

    fun updateItemQuantity(item: BillItem, newQty: Int) {
        val currentList = _activeItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.name == item.name }
        if (index != -1) {
            if (newQty <= 0) {
                currentList.removeAt(index)
            } else {
                currentList[index] = currentList[index].copy(quantity = newQty)
            }
            _activeItems.value = currentList
        }
    }

    fun removeItemFromBill(item: BillItem) {
        val currentList = _activeItems.value.filter { it.name != item.name }
        _activeItems.value = currentList
    }

    fun clearActiveBill() {
        _activeCustomerName.value = ""
        _activeCustomerPhone.value = ""
        _activeItems.value = emptyList()
        _activeDiscount.value = 0.0
        _activeTax.value = 0.0
        _activeIsPaid.value = true
    }

    // Save current active list as finished Bill
    fun saveActiveBill(onSuccess: (Bill) -> Unit = {}) {
        val items = _activeItems.value
        if (items.isEmpty()) return

        val itemsJsonString = try {
            billItemsAdapter.toJson(items)
        } catch (e: Exception) {
            "[]"
        }

        val newBill = Bill(
            customerName = _activeCustomerName.value,
            customerPhone = _activeCustomerPhone.value,
            itemsJson = itemsJsonString,
            discount = _activeDiscount.value,
            tax = _activeTax.value,
            isPaid = _activeIsPaid.value
        )

        viewModelScope.launch {
            val generatedId = repository.insertBill(newBill)
            val savedBill = newBill.copy(id = generatedId.toInt())
            clearActiveBill()
            onSuccess(savedBill)
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            repository.deleteBill(bill)
        }
    }

    fun deleteBillById(id: Int) {
        viewModelScope.launch {
            repository.deleteBillById(id)
        }
    }
}

class BillViewModelFactory(private val repository: AppRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BillViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BillViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
