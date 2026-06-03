package com.example.data.repository

import com.example.data.database.BillDao
import com.example.data.database.ProductDao
import com.example.data.model.Bill
import com.example.data.model.Product
import kotlinx.coroutines.flow.Flow

class AppRepository(
    private val productDao: ProductDao,
    private val billDao: BillDao
) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allBills: Flow<List<Bill>> = billDao.getAllBills()

    suspend fun insertProduct(product: Product) {
        productDao.insertProduct(product)
    }

    suspend fun deleteProduct(product: Product) {
        productDao.deleteProduct(product)
    }

    suspend fun deleteProductById(id: Int) {
        productDao.deleteProductById(id)
    }

    suspend fun insertBill(bill: Bill): Long {
        return billDao.insertBill(bill)
    }

    suspend fun deleteBill(bill: Bill) {
        billDao.deleteBill(bill)
    }

    suspend fun deleteBillById(id: Int) {
        billDao.deleteBillById(id)
    }
}
