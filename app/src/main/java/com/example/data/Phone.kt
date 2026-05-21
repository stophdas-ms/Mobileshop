package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "phones")
data class Phone(
    @PrimaryKey val imei: String, // الرقم التسلسلي الفريد لمنع التكرار
    val brand: String,            // الشركة المصنعة (Apple, Samsung, Xiaomi, Oppo etc.)
    val model: String,            // اسم الطراز (iPhone 13, Galaxy S22)
    val ram: String,              // ذاكرة الوصول العشوائي (RAM)
    val storage: String,          // مساحة التخزين (Storage)
    val condition: String,        // حالة الهاتف (جديد Neuf / مستعمل Occasion)
    val purchasePrice: Double,    // ثمن الشراء بالدرهم
    val purchaseDate: Long,       // تاريخ الشراء كطابع زمني
    val isSold: Boolean = false,  // حالة البيع
    val notes: String? = null     // ملاحظات إضافية (حالة البطارية، ملحقات...)
)

@Entity(
    tableName = "sales",
    foreignKeys = [
        ForeignKey(
            entity = Phone::class,
            parentColumns = ["imei"],
            childColumns = ["phoneImei"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["phoneImei"], unique = true)] // هاتف واحد يباع مرة واحدة فقط
)
data class Sale(
    @PrimaryKey(autoGenerate = true) val saleId: Int = 0,
    val phoneImei: String,        // الرقم التسلسلي للهاتف المباع
    val salePrice: Double,        // ثمن البيع بالدرهم
    val saleDate: Long,           // تاريخ البيع كطابع زمني
    val buyerNotes: String? = null // ملاحظات المبيعات أو اسم الزبون
)

// دمج الهاتف مع تفاصيل البيع (للتقارير والأرباح)
data class PhoneWithSale(
    @Embedded val phone: Phone,
    @Relation(
        parentColumn = "imei",
        entityColumn = "phoneImei"
    )
    val sale: Sale?
)
