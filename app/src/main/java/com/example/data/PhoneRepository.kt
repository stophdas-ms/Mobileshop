package com.example.data

import kotlinx.coroutines.flow.Flow

class PhoneRepository(private val phoneDao: PhoneDao) {

    val allPhonesWithSales: Flow<List<PhoneWithSale>> = phoneDao.getAllPhonesWithSales()
    val inventoryPhones: Flow<List<Phone>> = phoneDao.getInventoryPhones()
    val soldPhonesWithSales: Flow<List<PhoneWithSale>> = phoneDao.getSoldPhonesWithSales()

    suspend fun getPhoneByImei(imei: String): Phone? {
        return phoneDao.getPhoneByImei(imei)
    }

    suspend fun insertPhone(phone: Phone) {
        phoneDao.insertPhone(phone)
    }

    suspend fun updatePhone(phone: Phone) {
        phoneDao.updatePhone(phone)
    }

    suspend fun deletePhone(phone: Phone) {
        phoneDao.deletePhone(phone)
    }

    suspend fun executeSale(sale: Sale) {
        phoneDao.executeSale(sale)
    }
}
