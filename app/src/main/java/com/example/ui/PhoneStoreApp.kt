package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Phone
import com.example.data.PhoneWithSale
import com.example.data.Sale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneStoreApp(viewModel: PhoneViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // المصلحة النشطة (0 = المخزن, 1 = العمليات المبيعاتية, 2 = التقارير والمؤشرات)
    var selectedTab by remember { mutableStateOf(0) }

    // التحكم في النوافذ المنبثقة (Dialogs)
    var showAddPhoneDialog by remember { mutableStateOf(false) }
    var phoneToSell by remember { mutableStateOf<Phone?>(null) }
    var showScannerSimulator by remember { mutableStateOf(false) }
    var targetFieldForScanner by remember { mutableStateOf<((String) -> Unit)?>(null) } // يحدد أي حقل يملأه الماسح

    // استيراد الحالات التفاعلية
    val rawAllPhones by viewModel.allPhonesWithSalesState.collectAsStateWithLifecycle()
    val filteredInventory by viewModel.filteredInventory.collectAsStateWithLifecycle()
    val filteredSales by viewModel.filteredSales.collectAsStateWithLifecycle()

    val inventorySearchQuery by viewModel.inventorySearch.collectAsStateWithLifecycle()
    val salesSearchQuery by viewModel.salesSearch.collectAsStateWithLifecycle()

    // الاستجابة للتنبيهات الصادرة عن الـ ViewModel
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // تصميم مخصص ورافض للملل (ثيم كوني فاخر داكن: بنفسجي لافندر مع رمادي داكن فخم)
    val royalEmerald = Color(0xFFD0BCFF) // اللون الأساسي الملوكي (Lavender)
    val premiumSlateBg = Color(0xFF111318) // خلفية كحلي فضائي كوني داكن فخم جداً
    val cardBg = Color(0xFF1D1B20) // لون الكارتات الحاضنة
    val accentGold = Color(0xFFE2E2E6) // لون منير مريح للأعين للنصوص

    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isLoggedIn) {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = "FoniStore Icon",
                                tint = royalEmerald,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "FoniStore - إدارة محل الهواتف",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = "تسجيل الخروج",
                                tint = Color.Gray
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = premiumSlateBg,
                        titleContentColor = Color.White
                    )
                )
            }
        },
        bottomBar = {
            if (isLoggedIn) {
                NavigationBar(
                    containerColor = premiumSlateBg,
                    tonalElevation = 8.dp,
                    modifier = Modifier.testTag("bottom_nav")
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Inventory2, contentDescription = "المخزن") },
                        label = { Text("المخزن والشراء", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF381E72),
                            selectedTextColor = royalEmerald,
                            indicatorColor = royalEmerald,
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "المبيعات") },
                        label = { Text("سجل المبيعات", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF381E72),
                            selectedTextColor = royalEmerald,
                            indicatorColor = royalEmerald,
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Assessment, contentDescription = "الإحصائيات") },
                        label = { Text("لوحة التحكم المالية", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF381E72),
                            selectedTextColor = royalEmerald,
                            indicatorColor = royalEmerald,
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (isLoggedIn && selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showAddPhoneDialog = true },
                    containerColor = royalEmerald,
                    contentColor = Color(0xFF381E72),
                    icon = { Icon(Icons.Default.Add, contentDescription = "إضافة شراء", tint = Color(0xFF381E72)) },
                    text = { Text("تسجيل شراء هاتف", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("add_purchase_fab")
                )
            }
        },
        containerColor = premiumSlateBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(premiumSlateBg)
        ) {
            if (!isLoggedIn) {
                LoginScreen(
                    viewModel = viewModel,
                    royalEmerald = royalEmerald,
                    premiumSlateBg = premiumSlateBg,
                    cardBg = cardBg,
                    accentGold = accentGold,
                    snackbarHostState = snackbarHostState
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // التنقل الكوني التفاعلي بين الواجهات
                    Crossfade(targetState = selectedTab, label = "TabTransition") { tab ->
                when (tab) {
                    0 -> PurchasesAndInventoryScreen(
                        inventory = filteredInventory,
                        searchQuery = inventorySearchQuery,
                        onSearchChange = { viewModel.inventorySearch.value = it },
                        onSellClick = { phoneToSell = it },
                        onDeleteClick = { viewModel.deletePhone(it) },
                        onScanClick = { onScanCompleted ->
                            targetFieldForScanner = onScanCompleted
                            showScannerSimulator = true
                        },
                        cardBgColor = cardBg,
                        accentColor = royalEmerald
                    )
                    1 -> SalesScreen(
                        sales = filteredSales,
                        searchQuery = salesSearchQuery,
                        onSearchChange = { viewModel.salesSearch.value = it },
                        inventoryPhones = filteredInventory, // بيع هاتف سريع من المخزن المتاح
                        onExecuteSale = { imei, price, note ->
                            viewModel.executeSale(imei, price, System.currentTimeMillis(), note)
                        },
                        onScanClick = { onScanCompleted ->
                            targetFieldForScanner = onScanCompleted
                            showScannerSimulator = true
                        },
                        cardBgColor = cardBg,
                        accentColor = royalEmerald
                    )
                    2 -> DashboardAndReportsScreen(
                        allPhones = rawAllPhones,
                        cardBgColor = cardBg,
                        accentColor = royalEmerald
                    )
                }
            }

            // نافذة تسجيل هاتف جديد بالمخزن (الشراء)
            if (showAddPhoneDialog) {
                AddPhoneDialog(
                    onDismiss = { showAddPhoneDialog = false },
                    onConfirm = { imei, brand, model, ram, storage, condition, buyPrice, buyDate, notes ->
                        viewModel.insertPhone(imei, brand, model, ram, storage, condition, buyPrice, buyDate, notes)
                        showAddPhoneDialog = false
                    },
                    onImeiScanRequest = { onScanResult ->
                        targetFieldForScanner = onScanResult
                        showScannerSimulator = true
                    },
                    royalEmerald = royalEmerald,
                    cardBg = cardBg
                )
            }

            // نافذة بيع هاتف محدد من المخزن
            phoneToSell?.let { phone ->
                SellPhoneDialog(
                    phone = phone,
                    onDismiss = { phoneToSell = null },
                    onConfirm = { salePrice, buyerNotes ->
                        viewModel.executeSale(phone.imei, salePrice, System.currentTimeMillis(), buyerNotes)
                        phoneToSell = null
                    },
                    royalEmerald = royalEmerald,
                    cardBg = cardBg
                )
            }

            // محاكاة رائعة وديناميكية لكاميرا مسح الكود الـ IMEI البار كود بالتصميم
            if (showScannerSimulator) {
                ImeiScannerSimulator(
                    onDismiss = { showScannerSimulator = false },
                    onBarcodeScanned = { barcode ->
                        targetFieldForScanner?.invoke(barcode)
                        showScannerSimulator = false
                    },
                    royalEmerald = royalEmerald,
                    screenBg = premiumSlateBg
                )
            }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 1. قسم المشتريات والمخزن (Purchases & Inventory)
// ----------------------------------------------------
@Composable
fun PurchasesAndInventoryScreen(
    inventory: List<Phone>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSellClick: (Phone) -> Unit,
    onDeleteClick: (Phone) -> Unit,
    onScanClick: ((String) -> Unit) -> Unit,
    cardBgColor: Color,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // شريط البحث المطور
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("search_inventory_input"),
            placeholder = { Text("بحث بالموديل، الماركة أو IMEI...", color = Color.Gray, textAlign = TextAlign.Right) },
            trailingIcon = {
                IconButton(onClick = {
                    onScanClick { scannedImei ->
                        onSearchChange(scannedImei)
                    }
                }) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "مسح الكود", tint = accentColor)
                }
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = Color.Gray,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Text(
            text = "الهواتف المتوفرة حالياً بالـمخزن (${inventory.size})",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        if (inventory.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = Color.Gray.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "لا يوجد نتائج مطابقة للبحث" else "المخزن فارغ حالياً! اضغط زر المشتريات بالأسفل للتسجيل.",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .testTag("inventory_list")
            ) {
                items(inventory, key = { it.imei }) { phone ->
                    InventoryItemCard(
                        phone = phone,
                        onSellClick = { onSellClick(phone) },
                        onDeleteClick = { onDeleteClick(phone) },
                        cardBgColor = cardBgColor,
                        accentColor = accentColor
                    )
                }
            }
        }
    }
}

@Composable
fun InventoryItemCard(
    phone: Phone,
    onSellClick: () -> Unit,
    onDeleteClick: () -> Unit,
    cardBgColor: Color,
    accentColor: Color
) {
    var expandedActions by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expandedActions = !expandedActions }
            .testTag("phone_card_${phone.imei}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // شارة السعر المغربي
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${NumberFormat.getNumberInstance().format(phone.purchasePrice)} DH",
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                // تفاصيل الهاتف الأساسية
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // شارة الحالة (جديد أو مستعمل)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (phone.condition == "Neuf" || phone.condition == "جديد") Color(0xFF15803D).copy(alpha = 0.2f) else Color(0xFFB45309).copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = phone.condition,
                                color = if (phone.condition == "Neuf" || phone.condition == "جديد") Color(0xFF4ADE80) else Color(0xFFFBBF24),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${phone.brand} ${phone.model}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الرام: ${phone.ram} | التخزين: ${phone.storage}",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // معلومات إضافية والـ IMEI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val formattedDate = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(phone.purchaseDate))
                Text(
                    text = "تاريخ الشراء: $formattedDate",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Text(
                    text = "IMEI: ${phone.imei}",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!phone.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.2f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = "📝 ملاحظة: ${phone.notes}",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // عرض لوحة العمليات عند النقر
            AnimatedVisibility(
                visible = expandedActions,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Divider(color = Color.Gray.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Button(
                            onClick = onDeleteClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).padding(end = 6.dp).testTag("delete_phone_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف الهاتف", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = onSellClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.2f).padding(start = 6.dp).testTag("sell_phone_btn")
                        ) {
                            Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تسجيل كـمبيع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------
// 2. قسم المبيعات والعمليات التجارية (Sales Screen)
// ----------------------------------------------------
@Composable
fun SalesScreen(
    sales: List<PhoneWithSale>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    inventoryPhones: List<Phone>, // لتسهيل بيع هاتف مباشر
    onExecuteSale: (String, Double, String?) -> Unit,
    onScanClick: ((String) -> Unit) -> Unit,
    cardBgColor: Color,
    accentColor: Color
) {
    var showQuickSaleForm by remember { mutableStateOf(false) }
    var selectedImeiToSell by remember { mutableStateOf("") }
    var inputSalePrice by remember { mutableStateOf("") }
    var inputBuyerNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // زر إظهار لوحة إتمام بيع سريعة
        OutlinedButton(
            onClick = { showQuickSaleForm = !showQuickSaleForm },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("toggle_quick_sale_btn"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
            border = BorderStroke(1.5.dp, accentColor),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(if (showQuickSaleForm) Icons.Default.Close else Icons.Default.Sell, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (showQuickSaleForm) "إغلاق لوحة البيع" else "تفويت بيع هاتف تيك تيك (سريع)", fontWeight = FontWeight.Bold)
        }

        // واجهة إتمام بيع هاتف سريعة
        AnimatedVisibility(
            visible = showQuickSaleForm,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBgColor),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
                    Text("بيع هاتف مسجل بالمخزن", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    // اختيار الهاتف المراد بيعه
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    val selectedPhone = inventoryPhones.find { it.imei == selectedImeiToSell }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = if (selectedPhone != null) "${selectedPhone.brand} ${selectedPhone.model} (IMEI: ${selectedPhone.imei})" else "اضغط هنا لاختيار الهاتف المُراد بيعه ",
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true }
                                .testTag("select_phone_dropdown_trigger"),
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = if (selectedPhone != null) Color.White else Color.Gray,
                                disabledBorderColor = Color.Gray,
                                disabledLabelColor = Color.Gray
                            ),
                            label = { Text("الهاتف المختار", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                            shape = RoundedCornerShape(10.dp)
                        )

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .background(cardBgColor)
                        ) {
                            if (inventoryPhones.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("لا توجد هواتف في المخزن لبيعها حالياً!", color = Color.Gray) },
                                    onClick = { dropdownExpanded = false }
                                )
                            } else {
                                inventoryPhones.forEach { p ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("${p.purchasePrice} DH", color = accentColor, fontWeight = FontWeight.Bold)
                                                Text("${p.brand} ${p.model} (${p.condition})", color = Color.White)
                                            }
                                        },
                                        onClick = {
                                            selectedImeiToSell = p.imei
                                            inputSalePrice = "" // محو الافتراضي واقتراح ثمن مناسب
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (selectedPhone != null) {
                        Surface(
                            color = accentColor.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ثمن الشراء: ${selectedPhone.purchasePrice} DH", color = Color.LightGray, fontSize = 12.sp)
                                Text("الحالة: ${selectedPhone.condition}", color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    }

                    // سعر البيع بالدرهم
                    OutlinedTextField(
                        value = inputSalePrice,
                        onValueChange = { inputSalePrice = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sale_price_input"),
                        label = { Text("ثمن البيع بالدرهم المغربي (DH)", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedBorderColor = accentColor
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // ملاحظات المبيعات أو المشتري
                    OutlinedTextField(
                        value = inputBuyerNotes,
                        onValueChange = { inputBuyerNotes = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("buyer_notes_input"),
                        label = { Text("اسم الزبون وملاحظات البيع (اختياري)", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedBorderColor = accentColor
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val priceDouble = inputSalePrice.toDoubleOrNull() ?: 0.0
                            onExecuteSale(selectedImeiToSell, priceDouble, inputBuyerNotes)
                            // تفريغ الحقول التفاعلية
                            selectedImeiToSell = ""
                            inputSalePrice = ""
                            inputBuyerNotes = ""
                            showQuickSaleForm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_sale_btn")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إتمام عملية البيع وتسجيل الربح", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // شريط البحث المطور للمبيعات السابقة
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("search_sales_input"),
            placeholder = { Text("ابحث في سجل المبيعات والزبائن...", color = Color.Gray, textAlign = TextAlign.Right) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = Color.Gray,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.LightGray
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Text(
            text = "تاريخ وسجل العمليات البيعاتية (${sales.size})",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        if (sales.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = Color.Gray.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotEmpty()) "لا يوجد مبيعات مطابقة للبحث" else "لم تُجرَ أي عملية بيع حتى الآن. قم ببيع هاتف من المخزن لتشاهد الأرباح!",
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .testTag("sales_list")
            ) {
                items(sales) { s ->
                    val saleDetail = s.sale
                    if (saleDetail != null) {
                        SaleItemCard(
                            phone = s.phone,
                            sale = saleDetail,
                            cardBgColor = cardBgColor,
                            accentColor = accentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SaleItemCard(
    phone: Phone,
    sale: Sale,
    cardBgColor: Color,
    accentColor: Color
) {
    val profit = sale.salePrice - phone.purchasePrice
    val profitColor = if (profit >= 0) Color(0xFF22C55E) else Color(0xFFEF4444)

    Card(
        modifier = Modifier.fillMaxWidth().testTag("sale_card_${sale.saleId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // الربح الصافي للعملية في كارتية صغيرة
                Column(horizontalAlignment = Alignment.Start) {
                    Text("الربح الصافي", color = Color.LightGray, fontSize = 10.sp)
                    Text(
                        text = "${if (profit >= 0) "+" else ""}${NumberFormat.getNumberInstance().format(profit)} DH",
                        color = profitColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                // تفاصيل الهاتف واسمه
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${phone.brand} ${phone.model}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Right
                    )
                    Text(
                        text = "ثمن البيع: ${NumberFormat.getNumberInstance().format(sale.salePrice)} DH (الشراء: ${phone.purchasePrice} DH)",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // معلومات إضافية والـ IMEI وتاريخ البيع
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val formattedDate = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(sale.saleDate))
                Text(
                    text = "تاريخ البيع: $formattedDate",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
                Text(
                    text = "IMEI: ${phone.imei}",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
            }

            if (!sale.buyerNotes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.15f))
                        .padding(6.dp)
                ) {
                    Text(
                        text = "👤 المشتري والملاحظات: ${sale.buyerNotes}",
                        color = accentColor,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------
// 3. قسم لوحة الإحصائيات والأرباح (Dashboard)
// ----------------------------------------------------
@Composable
fun DashboardAndReportsScreen(
    allPhones: List<PhoneWithSale>,
    cardBgColor: Color,
    accentColor: Color
) {
    // حسابات تفصيلية ديناميكية وسريعة للمحل
    val unsoldPhones = allPhones.filter { !it.phone.isSold }
    val soldPhones = allPhones.filter { it.phone.isSold }

    val totalCurrentStockCount = unsoldPhones.size
    val newPhonesInStockCount = unsoldPhones.count { it.phone.condition == "Neuf" || it.phone.condition == "جديد" }
    val usedPhonesInStockCount = unsoldPhones.count { it.phone.condition == "Occasion" || it.phone.condition == "مستعمل" }

    // رأس المال المستثمر في المخزن (مجموع اثمان شراء الأجهزة المتبقية)
    val totalInvestedCapital = unsoldPhones.sumOf { it.phone.purchasePrice }

    // المبيعات الكلية والأرباح
    val totalSalesRevenue = soldPhones.sumOf { it.sale?.salePrice ?: 0.0 }
    val totalNetProfit = soldPhones.sumOf { (it.sale?.salePrice ?: 0.0) - it.phone.purchasePrice }

    // أرباح دورية مخصصة
    val currentTime = System.currentTimeMillis()
    val oneDayMs = 24 * 60 * 60 * 1000L
    val oneWeekMs = 7 * oneDayMs
    val oneMonthMs = 30 * oneDayMs

    val dailyProfit = soldPhones.filter { currentTime - (it.sale?.saleDate ?: 0) <= oneDayMs }
        .sumOf { (it.sale?.salePrice ?: 0.0) - it.phone.purchasePrice }

    val weeklyProfit = soldPhones.filter { currentTime - (it.sale?.saleDate ?: 0) <= oneWeekMs }
        .sumOf { (it.sale?.salePrice ?: 0.0) - it.phone.purchasePrice }

    val monthlyProfit = soldPhones.filter { currentTime - (it.sale?.saleDate ?: 0) <= oneMonthMs }
        .sumOf { (it.sale?.salePrice ?: 0.0) - it.phone.purchasePrice }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // بطاقة ملخص رأس المال والأرباح الكلية
        item {
            FinancialOverviewPanel(
                capital = totalInvestedCapital,
                revenue = totalSalesRevenue,
                profit = totalNetProfit,
                accentColor = accentColor,
                cardBgColor = cardBgColor
            )
        }

        // بطاقة حالة المخازن (الجديد والمستعمل)
        item {
            InventoryDistributionCard(
                totalCount = totalCurrentStockCount,
                newCount = newPhonesInStockCount,
                usedCount = usedPhonesInStockCount,
                accentColor = accentColor,
                cardBgColor = cardBgColor
            )
        }

        // لوحة الأرباح الدورية ورسومات بيانية متميزة
        item {
            PeriodicalProfitsCard(
                daily = dailyProfit,
                weekly = weeklyProfit,
                monthly = monthlyProfit,
                total = totalNetProfit,
                accentColor = accentColor,
                cardBgColor = cardBgColor
            )
        }

        // رسم بياني كوني ورقة رابحة لجذب العين (رسم بياني مرئي بالأندرويد كانفاس)
        item {
            ProfitVisualChartCard(
                daily = dailyProfit,
                weekly = weeklyProfit,
                monthly = monthlyProfit,
                accentColor = accentColor,
                cardBg = cardBgColor
            )
        }
    }
}

@Composable
fun FinancialOverviewPanel(
    capital: Double,
    revenue: Double,
    profit: Double,
    accentColor: Color,
    cardBgColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = "الوضعية المالية للمحل",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            // المربع الكبير: الأرباح الصافية
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF15803D).copy(alpha = 0.15f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("صافي الأرباح المحققة الكلية", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${NumberFormat.getNumberInstance().format(profit)} DH",
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // رأس المال المستثمر (مخزن غير مباع)
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("رأس المال بالمخزن", color = Color.LightGray, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${NumberFormat.getNumberInstance().format(capital)} DH",
                            color = Color(0xFFFBBF24),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }

                // إجمالي المبيعات (المدخول)
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("إجمالي المداخيل", color = Color.LightGray, fontSize = 11.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${NumberFormat.getNumberInstance().format(revenue)} DH",
                            color = Color(0xFF60A5FA),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryDistributionCard(
    totalCount: Int,
    newCount: Int,
    usedCount: Int,
    accentColor: Color,
    cardBgColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = "توزيع الهواتف المتوفرة بالمخزن",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$totalCount هواتف",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.Inventory, contentDescription = null, tint = accentColor)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // رسم شريط توزيعه مرئي (جديد ومستعمل)
            val newRatio = if (totalCount > 0) newCount.toFloat() / totalCount else 0.5f

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Gray.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(newRatio.coerceAtLeast(0.01f))
                        .background(Color(0xFF4ADE80))
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight((1f - newRatio).coerceAtLeast(0.01f))
                        .background(Color(0xFFFBBF24))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // مستعمل
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFBBF24)))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("مستعمل / Occasion ($usedCount)", color = Color.LightGray, fontSize = 12.sp)
                }

                // جديد
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF4ADE80)))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جديد / Neuf ($newCount)", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun PeriodicalProfitsCard(
    daily: Double,
    weekly: Double,
    monthly: Double,
    total: Double,
    accentColor: Color,
    cardBgColor: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = "منحنى الأرباح الدورية",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(14.dp))

            // معايير الربح
            ProfitDurationRow(label = "اليوم (آخر 24 ساعة)", amount = daily, color = Color(0xFF34D399))
            Divider(color = Color.Gray.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 8.dp))
            ProfitDurationRow(label = "الأسبوع (آخر 7 أيام)", amount = weekly, color = Color(0xFF60A5FA))
            Divider(color = Color.Gray.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 8.dp))
            ProfitDurationRow(label = "الشهر (آخر 30 يوم)", amount = monthly, color = Color(0xFFFB7185))
        }
    }
}

@Composable
fun ProfitDurationRow(label: String, amount: Double, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${NumberFormat.getNumberInstance().format(amount)} DH",
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Text(
            text = label,
            color = Color.LightGray,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// رسم بياني كود خاص باستخدام الكانفاس يظهر الأرباح بشكل ساحر
@Composable
fun ProfitVisualChartCard(
    daily: Double,
    weekly: Double,
    monthly: Double,
    accentColor: Color,
    cardBg: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text("مقارنة بيانية نسبية للأرباح", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(20.dp))

            // الرسم بواسطة الكانفاس لتشكيل أعمدة تفاعلية
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(horizontal = 8.dp)
            ) {
                val maxVal = maxOf(daily, weekly, monthly, 100.0) // نأخذ 100 كحد أدنى للمخطط الفارغ
                val dHeight = ((daily / maxVal) * 100).toFloat().coerceIn(5f..100f)
                val wHeight = ((weekly / maxVal) * 100).toFloat().coerceIn(5f..100f)
                val mHeight = ((monthly / maxVal) * 100).toFloat().coerceIn(5f..100f)

                val bottomY = size.height - 25f
                val colWidth = size.width / 5f
                val spacing = size.width / 10f

                // رسم خط القاعدة
                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(0f, bottomY),
                    end = Offset(size.width, bottomY),
                    strokeWidth = 2f
                )

                // العمود 1: يومي
                val dX = spacing
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF059669))),
                    topLeft = Offset(dX, bottomY - (dHeight * size.height / 130)),
                    size = Size(colWidth, (dHeight * size.height / 130))
                )

                // العمود 2: أسبوعي
                val wX = dX + colWidth + spacing
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
                    topLeft = Offset(wX, bottomY - (wHeight * size.height / 130)),
                    size = Size(colWidth, (wHeight * size.height / 130))
                )

                // العمود 3: شهري
                val mX = wX + colWidth + spacing
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))),
                    topLeft = Offset(mX, bottomY - (mHeight * size.height / 130)),
                    size = Size(colWidth, (mHeight * size.height / 130))
                )
            }

            // تسميات تحت الأعمدة
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text("يومي (24س)", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("أسبوعي (7أيام)", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("شهري (30يوم)", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ----------------------------------------------------
// 4. الحوارات المنبثقة التفاعلية (Interactive Dialogs)
// ----------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPhoneDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        imei: String,
        brand: String,
        model: String,
        ram: String,
        storage: String,
        condition: String,
        buyPrice: Double,
        buyDate: Long,
        notes: String?
    ) -> Unit,
    onImeiScanRequest: ((String) -> Unit) -> Unit,
    royalEmerald: Color,
    cardBg: Color
) {
    var imei by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf("Apple") }
    var model by remember { mutableStateOf("") }
    var selectedRam by remember { mutableStateOf("8GB") }
    var selectedStorage by remember { mutableStateOf("128GB") }
    var condition by remember { mutableStateOf("Neuf") } // Neuf / Occasion
    var buyPrice by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val brands = listOf("Apple", "Samsung", "Xiaomi", "Oppo", "Huawei", "Infinix", "OnePlus", "Realme")
    val rams = listOf("4GB", "6GB", "8GB", "12GB", "16GB", "24GB")
    val storages = listOf("64GB", "128GB", "256GB", "512GB", "1TB")

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val price = buyPrice.toDoubleOrNull() ?: 0.0
                    onConfirm(
                        imei, selectedBrand, model, selectedRam, selectedStorage,
                        condition, price, System.currentTimeMillis(), notes
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = royalEmerald,
                    contentColor = Color(0xFF381E72)
                ),
                modifier = Modifier.testTag("confirm_add_phone_btn")
            ) {
                Text("تـخـزيـن الشراء", fontWeight = FontWeight.Bold, color = Color(0xFF381E72))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = Color.LightGray)
            }
        },
        title = {
            Text(
                text = "تسجيل هاتف جديد (مستند الشراء)",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Right
            )
        },
        containerColor = cardBg,
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // الرقم التسلسلي الـ IMEI مع زر السكانر المدمج
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("الرقم التسلسلي (IMEI / S.N) *", color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(
                            value = imei,
                            onValueChange = { imei = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("imei_input"),
                            placeholder = { Text("أدخل IMEI أو امسحه بالكاميرا", fontSize = 12.sp) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = {
                                    onImeiScanRequest { imei = it }
                                }) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = "سكان باركود", tint = royalEmerald)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = royalEmerald
                            )
                        )
                    }
                }

                // الشركة المصنعة Marque
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("الماركة (Marque) *", color = Color.LightGray, fontSize = 12.sp)
                        var brandExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { brandExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    Text(selectedBrand)
                                }
                            }
                            DropdownMenu(
                                expanded = brandExpanded,
                                onDismissRequest = { brandExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.7f).background(cardBg)
                            ) {
                                brands.forEach { brandName ->
                                    DropdownMenuItem(
                                        text = { Text(brandName, color = Color.White) },
                                        onClick = {
                                            selectedBrand = brandName
                                            brandExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // طراز الهاتف
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("اسم الموديل (Modèle) *", color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("model_input"),
                            placeholder = { Text("مثال: iPhone 14 Pro", fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = royalEmerald
                            )
                        )
                    }
                }

                // حالة الهاتف (جديد / مستعمل)
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("الحالة (État) *", color = Color.LightGray, fontSize = 12.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // مستعمل
                            Button(
                                onClick = { condition = "Occasion" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (condition == "Occasion") royalEmerald else Color.DarkGray,
                                    contentColor = if (condition == "Occasion") Color(0xFF381E72) else Color.White
                                )
                            ) {
                                Text("مستعمل Occasion", color = if (condition == "Occasion") Color(0xFF381E72) else Color.White)
                            }

                            // جديد
                            Button(
                                onClick = { condition = "Neuf" },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (condition == "Neuf") royalEmerald else Color.DarkGray,
                                    contentColor = if (condition == "Neuf") Color(0xFF381E72) else Color.White
                                )
                            ) {
                                Text("جديد Neuf", color = if (condition == "Neuf") Color(0xFF381E72) else Color.White)
                            }
                        }
                    }
                }

                // الرام RAM والتخزين Storage
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // التخزين
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("السعة (Storage) *", color = Color.LightGray, fontSize = 11.sp)
                            var storageExp by remember { mutableStateOf(false)}
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { storageExp = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text(selectedStorage)
                                }
                                DropdownMenu(
                                    expanded = storageExp,
                                    onDismissRequest = { storageExp = false },
                                    modifier = Modifier.background(cardBg)
                                ) {
                                    storages.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st, color = Color.White) },
                                            onClick = { selectedStorage = st; storageExp = false }
                                        )
                                    }
                                }
                            }
                        }

                        // الرام
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("الرام (RAM) *", color = Color.LightGray, fontSize = 11.sp)
                            var ramExp by remember { mutableStateOf(false)}
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { ramExp = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Text(selectedRam)
                                }
                                DropdownMenu(
                                    expanded = ramExp,
                                    onDismissRequest = { ramExp = false },
                                    modifier = Modifier.background(cardBg)
                                ) {
                                    rams.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r, color = Color.White) },
                                            onClick = { selectedRam = r; ramExp = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ثمن الشراء بالدرهم
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("ثمن الشراء بالدرهم (Prix d'achat) *", color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(
                            value = buyPrice,
                            onValueChange = { buyPrice = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("purchase_price_input"),
                            placeholder = { Text("ثمن الشراء بالدرهم المغربي DH", fontSize = 12.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = royalEmerald
                            )
                        )
                    }
                }

                // ملاحظات
                item {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.fillMaxWidth()) {
                        Text("ملاحظات إضافية (اختياري)", color = Color.LightGray, fontSize = 12.sp)
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notes_input"),
                            placeholder = { Text("مثال: نسبة البطارية %89، خدوش خفيفة خلفية", fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = royalEmerald
                            )
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun SellPhoneDialog(
    phone: Phone,
    onDismiss: () -> Unit,
    onConfirm: (salePrice: Double, buyerNotes: String?) -> Unit,
    royalEmerald: Color,
    cardBg: Color
) {
    var salePrice by remember { mutableStateOf("") }
    var buyerNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val price = salePrice.toDoubleOrNull() ?: 0.0
                    onConfirm(price, buyerNotes)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = royalEmerald,
                    contentColor = Color(0xFF381E72)
                ),
                modifier = Modifier.testTag("dialog_confirm_sale")
            ) {
                Text("إتمام عملية البيع 💸", fontWeight = FontWeight.Bold, color = Color(0xFF381E72))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = Color.LightGray)
            }
        },
        title = {
            Text(
                text = "تقييد وتأكيد بيع هاتف",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Right
            )
        },
        containerColor = cardBg,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                // ترويسة الهاتف المبيع
                Text(
                    text = "${phone.brand} ${phone.model}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "سعر الشراء المسجل: ${phone.purchasePrice} DH",
                    color = royalEmerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                // حقل ادخال سعر البيع بالدرهم المغربي
                OutlinedTextField(
                    value = salePrice,
                    onValueChange = { salePrice = it },
                    label = { Text("ثمن البيع النهائي (DH) *", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = royalEmerald
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_sale_price_input")
                )

                // اسم الزبون أو ملاحظات البيع
                OutlinedTextField(
                    value = buyerNotes,
                    onValueChange = { buyerNotes = it },
                    label = { Text("اسم المشتري وملاحظات البيع (اختياري)", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = royalEmerald
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    )
}

// ----------------------------------------------------
// 5. محاكي رائع وعالي الدقة لتشغيل الكاميرا ومسح الباركود (Simulated Scanner)
// ----------------------------------------------------
@Composable
fun ImeiScannerSimulator(
    onDismiss: () -> Unit,
    onBarcodeScanned: (String) -> Unit,
    royalEmerald: Color,
    screenBg: Color
) {
    var simulatedProgress by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // محاكاة سريعة لتحريك عدسة الكاميرا الكاشفة
        while (simulatedProgress < 1.0f) {
            delay(50)
            simulatedProgress += 0.05f
        }
        delay(300)

        // توليد باركود IMEI عشوائي مغربي محاكي واقعي
        val randomImeiSuffix = (100000..999999).random()
        val generatedImei = "86950204$randomImeiSuffix"
        onBarcodeScanned(generatedImei)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء المسح", color = Color.White)
            }
        },
        containerColor = screenBg,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "جارٍ تشغيل كاميرا الهاتف للمسح لـ الباركود 📷",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "ضع الرمز التسلسلي (IMEI BARCODE) في الإطار",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )

                // صندوق الكاميرا المحاكي ذو التصميم الرائع
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // رسم محاكي لمربعات كاشف الكاميرا
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 6f
                        val cornerLen = 30f

                        // الخطوط الكاشفة الحرة للزوايا لمظهر أكثر تكنلوجية
                        // أعلى اليسار
                        drawPath(
                            path = Path().apply {
                                moveTo(0f, cornerLen)
                                lineTo(0f, 0f)
                                lineTo(cornerLen, 0f)
                            },
                            color = royalEmerald,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        // أعلى اليمين
                        drawPath(
                            path = Path().apply {
                                moveTo(size.width - cornerLen, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width, cornerLen)
                            },
                            color = royalEmerald,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        // أسفل اليسار
                        drawPath(
                            path = Path().apply {
                                moveTo(0f, size.height - cornerLen)
                                lineTo(0f, size.height)
                                lineTo(cornerLen, size.height)
                            },
                            color = royalEmerald,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        // أسفل اليمين
                        drawPath(
                            path = Path().apply {
                                moveTo(size.width - cornerLen, size.height)
                                lineTo(size.width, size.height)
                                lineTo(size.width, size.height - cornerLen)
                            },
                            color = royalEmerald,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // خط الليزر الأحمر المتحرك للمسح
                        val laserY = size.height * simulatedProgress
                        drawLine(
                            color = Color.Red,
                            start = Offset(10f, laserY),
                            end = Offset(size.width - 10f, laserY),
                            strokeWidth = 4f
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.QrCode,
                        contentDescription = "Simulated Barcode",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(90.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                CircularProgressIndicator(
                    progress = simulatedProgress,
                    color = royalEmerald,
                    trackColor = Color.DarkGray
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: PhoneViewModel,
    royalEmerald: Color,
    premiumSlateBg: Color,
    cardBg: Color,
    accentGold: Color,
    snackbarHostState: SnackbarHostState
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(premiumSlateBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle decorative ambient background glowing elements
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = royalEmerald.copy(alpha = 0.05f),
                radius = size.minDimension * 0.4f,
                center = Offset(size.width * 0.2f, size.height * 0.2f)
            )
            drawCircle(
                color = royalEmerald.copy(alpha = 0.03f),
                radius = size.minDimension * 0.5f,
                center = Offset(size.width * 0.8f, size.height * 0.8f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 450.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Elegant Brand Logo Header
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(royalEmerald)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneAndroid,
                    contentDescription = "FoniStore Logo",
                    tint = Color(0xFF381E72),
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "FoniStore \u2022 فـونـي سـتـور",
                style = MaterialTheme.typography.headlineMedium,
                color = royalEmerald,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "نظام ذكي لإدارة مبيعات ومشتريات ومخزون الهواتف",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Main Login Card
            Card(
                colors = CardDefaults.cardColors(containerColor = cardBg),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color(0xFF49454F).copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "تسجيل الدخول",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End)
                    )

                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني", color = Color.Gray) },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = "EmailIcon", tint = royalEmerald)
                        },
                        trailingIcon = {
                            if (email.isNotEmpty()) {
                                IconButton(onClick = { email = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color.Gray)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = royalEmerald,
                            unfocusedBorderColor = Color(0xFF49454F),
                            focusedLabelColor = royalEmerald,
                            cursorColor = royalEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input")
                    )

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور", color = Color.Gray) },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = "LockIcon", tint = royalEmerald)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (passwordVisible) "إخفاء" else "إظهار",
                                    tint = Color.Gray
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = royalEmerald,
                            unfocusedBorderColor = Color(0xFF49454F),
                            focusedLabelColor = royalEmerald,
                            cursorColor = royalEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sign In Button
                    Button(
                        onClick = {
                            viewModel.login(email, password)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = royalEmerald,
                            contentColor = Color(0xFF381E72)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("login_submit_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "دخول آمن للنظام",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "دخول",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Demo Login Credentials Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, royalEmerald.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 معلومات الدخول التجريبية (تجربة سريعة)",
                            style = MaterialTheme.typography.bodySmall,
                            color = royalEmerald,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "البريد الإلكتروني: admin@fonistore.ma",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray,
                        textAlign = TextAlign.Right
                    )
                    Text(
                        text = "كلمة المرور: admin",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray,
                        textAlign = TextAlign.Right
                    )
                    Text(
                        text = "* يمكنك أيضاً استخدام أي بريد وكلمة مرور تتخطى 4 أحرف للولوج.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Right
                    )
                }
            }
        }
    }
}
