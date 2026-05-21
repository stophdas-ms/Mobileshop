package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Phone
import com.example.data.PhoneRepository
import com.example.data.PhoneWithSale
import com.example.data.Sale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PhoneViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PhoneRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = PhoneRepository(database.phoneDao())
    }

    // نصوص البحث الفعّال
    val inventorySearch = MutableStateFlow("")
    val salesSearch = MutableStateFlow("")

    // تدفقات البيانات من قاعدة البيانات
    val allPhonesWithSalesState: StateFlow<List<PhoneWithSale>> = repository.allPhonesWithSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryPhonesState: StateFlow<List<Phone>> = repository.inventoryPhones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val soldPhonesState: StateFlow<List<PhoneWithSale>> = repository.soldPhonesWithSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // لوائح مخفية ومصفاة للبحث
    val filteredInventory = combine(inventoryPhonesState, inventorySearch) { list, query ->
        if (query.isBlank()) list
        else list.filter {
            it.model.contains(query, ignoreCase = true) ||
            it.brand.contains(query, ignoreCase = true) ||
            it.imei.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSales = combine(soldPhonesState, salesSearch) { list, query ->
        if (query.isBlank()) list
        else list.filter {
            it.phone.model.contains(query, ignoreCase = true) ||
            it.phone.brand.contains(query, ignoreCase = true) ||
            it.phone.imei.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // بث الأحداث لواجهة المستخدم (التنبيهات والرسائل)
    private val _uiEvent = MutableSharedFlow<String>()
    val uiEvent: SharedFlow<String> = _uiEvent.asSharedFlow()

    // حالة تسجيل الدخول وتوثيق المستخدم
    val isLoggedIn = MutableStateFlow(false)
    val loginEmail = MutableStateFlow("")

    fun login(email: String, password: String): Boolean {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()

        if (trimmedEmail.isEmpty() || trimmedPassword.isEmpty()) {
            viewModelScope.launch {
                _uiEvent.emit("⚠️ المرجو ملء جميع حقول تسجيل الدخول!")
            }
            return false
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            viewModelScope.launch {
                _uiEvent.emit("⚠️ صيغة البريد الإلكتروني غير صحيحة!")
            }
            return false
        }

        if (trimmedPassword.length < 4) {
            viewModelScope.launch {
                _uiEvent.emit("⚠️ كلمة المرور يجب أن تتكون من 4 أحرف على الأقل!")
            }
            return false
        }

        // تسجيل الدخول الناجح
        isLoggedIn.value = true
        loginEmail.value = trimmedEmail
        viewModelScope.launch {
            _uiEvent.emit("مرحباً بك مجدداً في FoniStore! 👋")
        }
        return true
    }

    fun logout() {
        isLoggedIn.value = false
        loginEmail.value = ""
        viewModelScope.launch {
            _uiEvent.emit("تم تسجيل الخروج بنجاح. رافقتك السلامة!")
        }
    }

    fun insertPhone(
        imei: String,
        brand: String,
        model: String,
        ram: String,
        storage: String,
        condition: String,
        purchasePrice: Double,
        purchaseDate: Long,
        notes: String?
    ) {
        viewModelScope.launch {
            if (imei.isBlank() || brand.isBlank() || model.isBlank() || purchasePrice <= 0) {
                _uiEvent.emit("المرجو ملء جميع الحقول الإلزامية وإدخال قيمة صحيحة للثمن!")
                return@launch
            }
            val formattedImei = imei.trim()
            if (formattedImei.length < 8) {
                _uiEvent.emit("المرجو إدخال رقم تسلسلي (IMEI) صحيح (على الأقل 8 أرقام)!")
                return@launch
            }

            try {
                // التحقق المسبق من عدم وجود الـ IMEI منعاً للتضارب قبل محاولة الحفظ في قواعد البيانات
                val existing = repository.getPhoneByImei(formattedImei)
                if (existing != null) {
                    _uiEvent.emit("⚠️ هذا الرقم التسلسلي (IMEI) مسجل مسبقاً بالهاتف: ${existing.brand} ${existing.model}")
                    return@launch
                }

                val phone = Phone(
                    imei = formattedImei,
                    brand = brand,
                    model = model.trim(),
                    ram = ram,
                    storage = storage,
                    condition = condition,
                    purchasePrice = purchasePrice,
                    purchaseDate = purchaseDate,
                    isSold = false,
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
                repository.insertPhone(phone)
                _uiEvent.emit("تم تسجيل شراء الهاتف وإضافته للمخزن بنجاح! ✅")
            } catch (e: Exception) {
                _uiEvent.emit("فشلت العملية للأسباب التالية: ${e.localizedMessage}")
            }
        }
    }

    fun executeSale(imei: String, salePrice: Double, saleDate: Long, notes: String?) {
        viewModelScope.launch {
            if (imei.isBlank() || salePrice <= 0) {
                _uiEvent.emit("المرجو إدخال ثمن بيع صحيح!")
                return@launch
            }
            try {
                val phone = repository.getPhoneByImei(imei)
                if (phone == null) {
                    _uiEvent.emit("⚠️ الهاتف المختار غير متوفر في المخازن!")
                    return@launch
                }
                if (salePrice < phone.purchasePrice) {
                    // تحذير في حال بيع الهاتف بأقل من سعر الشراء (الخسارة)، لكن نسمح بالعملية اختيارياً
                    _uiEvent.emit("تنبيــه: ثمن البيع أقل من ثمن الشراء (سعر الشراء: ${phone.purchasePrice} درهم)!")
                }

                val sale = Sale(
                    phoneImei = imei,
                    salePrice = salePrice,
                    saleDate = saleDate,
                    buyerNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
                )
                repository.executeSale(sale)
                _uiEvent.emit("تم بيع الهاتف بنجاح وتحديث المالية! 💸")
            } catch (e: Exception) {
                _uiEvent.emit("حدث خطأ أثناء إتمام عملية البيع: ${e.localizedMessage}")
            }
        }
    }

    fun deletePhone(phone: Phone) {
        viewModelScope.launch {
            try {
                repository.deletePhone(phone)
                _uiEvent.emit("تم حذف الهاتف نهائياً من سجل المحل 🗑️")
            } catch (e: Exception) {
                _uiEvent.emit("حدث خطأ أثناء الحذف: ${e.localizedMessage}")
            }
        }
    }
}
