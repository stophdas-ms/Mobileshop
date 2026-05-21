package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PhoneDao {

    @Transaction
    @Query("SELECT * FROM phones ORDER BY purchaseDate DESC")
    fun getAllPhonesWithSales(): Flow<List<PhoneWithSale>>

    @Query("SELECT * FROM phones WHERE isSold = 0 ORDER BY purchaseDate DESC")
    fun getInventoryPhones(): Flow<List<Phone>>

    @Transaction
    @Query("SELECT * FROM phones WHERE isSold = 1 ORDER BY purchaseDate DESC")
    fun getSoldPhonesWithSales(): Flow<List<PhoneWithSale>>

    @Query("SELECT * FROM phones WHERE imei = :imei LIMIT 1")
    suspend fun getPhoneByImei(imei: String): Phone?

    @Insert(onConflict = OnConflictStrategy.ABORT) // يتسبب في خطأ عند محاولة إدخال IMEI مكرر لحماية سلامة البيانات
    suspend fun insertPhone(phone: Phone)

    @Update
    suspend fun updatePhone(phone: Phone)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: Sale)

    @Delete
    suspend fun deletePhone(phone: Phone)

    // تنفيذ عملية البيع كمعاملة موحدة (Transaction) لضمان اتساق البيانات
    @Transaction
    suspend fun executeSale(sale: Sale) {
        val phone = getPhoneByImei(sale.phoneImei) ?: throw IllegalArgumentException("الهاتف ذو الرقم التسلسلي ${sale.phoneImei} غير موجود في المخزن!")
        if (phone.isSold) {
            throw IllegalArgumentException("هذا الهاتف تم بيعه مسبقاً!")
        }
        insertSale(sale)
        updatePhone(phone.copy(isSold = true))
    }
}
