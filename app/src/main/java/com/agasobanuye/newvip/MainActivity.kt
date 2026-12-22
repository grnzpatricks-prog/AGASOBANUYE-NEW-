
package com.agasobanuye.newvip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val Bg = Color(0xFF17120F)
private val Panel = Color(0xFF241B16)
private val Orange = Color(0xFFFF7626)
private val White = Color(0xFFF8F4EF)
private val Muted = Color(0xFFB7A69A)
private val Red = Color(0xFFFF5147)
private val Green = Color(0xFF55D69A)

private val admins = listOf(
    "grnzpatricks@gmail.com",
    "gatoreeloi2004@gmail.com"
)

private fun dateText(time: Long): String =
    if (time <= 0L) "—"
    else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        .format(Date(time))

private fun parseDate(value: String): Long? =
    try {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).apply {
            isLenient = false
        }.parse(value)?.time
    } catch (_: Exception) {
        null
    }

private fun nextExpiry(base: Long): Long {
    val calendar = Calendar.getInstance()
    calendar.timeInMillis = base
    calendar.add(Calendar.MONTH, 1)
    return calendar.timeInMillis
}

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val paid: Boolean = false,
    val expiry: Long = 0L,
    val lastPaymentAt: Long = 0L
)

data class Payment(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0L,
    val paymentDate: Long = 0L,
    val method: String = "",
    val adminEmail: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            MaterialTheme {
                AgasobanuyeApp()
            }
        }
    }
}

@Composable
fun AgasobanuyeApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }

    var signedIn by remember { mutableStateOf(auth.currentUser != null) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    var members by remember { mutableStateOf(listOf<Member>()) }
    var payments by remember { mutableStateOf(listOf<Payment>()) }

    var price by remember { mutableLongStateOf(2000L) }
    var language by remember { mutableStateOf("Kirundi") }
    var page by remember { mutableStateOf("Dashboard") }

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }

    var showAdd by remember { mutableStateOf(false) }
    var payingMember by remember { mutableStateOf<Member?>(null) }
    var editingMember by remember { mutableStateOf<Member?>(null) }
    var saving by remember { mutableStateOf(false) }

    DisposableEffect(signedIn) {
        var memberListener: ListenerRegistration? = null
        var paymentListener: ListenerRegistration? = null
        var settingsListener: ListenerRegistration? = null

        if (signedIn) {
            memberListener = db.collection("members")
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = exception.localizedMessage ?: "Members error"
                    } else {
                        members = snapshot?.documents?.map { doc ->
                            Member(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                phone = doc.getString("phone") ?: "",
                                paid = doc.getBoolean("paid") ?: false,
                                expiry = doc.getLong("expiry") ?: 0L,
                                lastPaymentAt = doc.getLong("lastPaymentAt") ?: 0L
                            )
                        } ?: emptyList()
                    }
                }

            paymentListener = db.collection("payments")
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = exception.localizedMessage ?: "Payments error"
                    } else {
                        payments = snapshot?.documents?.map { doc ->
                            Payment(
                                id = doc.id,
                                memberId = doc.getString("memberId") ?: "",
                                memberName = doc.getString("memberName") ?: "",
                                amount = doc.getLong("amount") ?: 0L,
                                paymentDate = doc.getLong("paymentDate") ?: 0L,
                                method = doc.getString("method") ?: "",
                                adminEmail = doc.getString("adminEmail") ?: ""
                            )
                        } ?: emptyList()
                    }
                }

            settingsListener = db.collection("settings")
                .document("app")
                .addSnapshotListener { snapshot, _ ->
                    price = snapshot?.getLong("monthlyPrice") ?: 2000L
                    language = snapshot?.getString("language") ?: "Kirundi"
                }
        }

        onDispose {
            memberListener?.remove()
            paymentListener?.remove()
            settingsListener?.remove()
        }
    }

    val now = System.currentTimeMillis()
    val active = members.count { it.paid && it.expiry > now }
    val overdue = members.count { !it.paid || it.expiry <= now }
    val expiring = members.count {
        it.paid && it.expiry > now &&
            it.expiry - now <= TimeUnit.DAYS.toMillis(5)
    }

    val monthStart = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val collectedThisMonth = payments
        .filter { it.paymentDate >= monthStart }
        .sumOf { it.amount }

    val totalCollected = payments.sumOf { it.amount }

    val filteredMembers = members.filter { member ->
        val matches = member.name.contains(search, true) ||
            member.phone.contains(search, true)

        val status = when (filter) {
            "Overdue" -> !member.paid || member.expiry <= now
            "Expiring" -> member.paid && member.expiry > now &&
                member.expiry - now <= TimeUnit.DAYS.toMillis(5)
            "Paid" -> member.paid && member.expiry > now
            else -> true
        }
        matches && status
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        if (!signedIn) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("🎬 AGASOBANUYE", color = Orange,
                    fontSize = 30.sp, fontWeight = FontWeight.Black)
                Text("NEW VIP 🔥", color = White,
                    fontSize = 27.sp, fontWeight = FontWeight.Black)
                Text("MEMBER SUBSCRIPTION TRACKER", color = Muted)
                Spacer(Modifier.height(28.dp))

                InputBox(email, { email = it }, "Email")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(18.dp))

                OrangeButton("LOGIN") {
                    error = ""
                    auth.signInWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { signedIn = true }
                        .addOnFailureListener {
                            error = it.localizedMessage ?: "Login failed"
                        }
                }
                if (error.isNotBlank()) Text(error, color = Red)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth().padding(
                        start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🎬 AGASOBANUYE", color = Orange,
                                fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text("NEW VIP 🔥", color = White,
                                fontSize = 23.sp, fontWeight = FontWeight.Black)
                            Text("MEMBER SUBSCRIPTION TRACKER",
                                color = Muted, fontSize = 9.sp,
                                letterSpacing = 1.5.sp)
                        }
                        TextButton(onClick = {
                            auth.signOut()
                            signedIn = false
                            page = "Dashboard"
                        }) {
                            Text("LOG OUT", color = Muted)
                        }
                    }
                }

                if (error.isNotBlank()) {
                    Text(error, color = Red, modifier = Modifier.padding(horizontal = 16.dp))
                }

                when (page) {
                    "Dashboard" -> DashboardPage(
                        members.size, active, expiring, overdue,
                        collectedThisMonth, totalCollected, price
                    )

                    "Members" -> MembersPage(
                        filteredMembers, search, { search = it },
                        filter, { filter = it },
                        onAdd = { showAdd = true },
                        onPay = { payingMember = it },
                        onEdit = { editingMember = it },
                        onDelete = { member ->
                            db.collection("members").document(member.id).delete()
                                .addOnFailureListener {
                                    error = it.localizedMessage ?: "Delete failed"
                                }
                        },
                        language = language
                    )

                    "Payments" -> PaymentsPage(payments)

                    "Reports" -> ReportsPage(members, payments)

                    "Settings" -> SettingsPage(
                        price = price,
                        language = language,
                        onSavePrice = { newPrice ->
                            db.collection("settings").document("app")
                                .set(mapOf("monthlyPrice" to newPrice),
                                    com.google.firebase.firestore.SetOptions.merge())
                                .addOnFailureListener {
                                    error = it.localizedMessage ?: "Settings error"
                                }
                        },
                        onLanguage = { newLanguage ->
                            db.collection("settings").document("app")
                                .set(mapOf("language" to newLanguage),
                                    com.google.firebase.firestore.SetOptions.merge())
                                .addOnFailureListener {
                                    error = it.localizedMessage ?: "Language error"
                                }
                        }
                    )
                }

                NavigationBar(containerColor = Panel) {
                    val pages = listOf(
                        Triple("Dashboard", "⌂", "Dashboard"),
                        Triple("Members", "♟", "Members"),
                        Triple("Payments", "$", "Payments"),
                        Triple("Reports", "▤", "Reports"),
                        Triple("Settings", "⚙", "Settings")
                    )
                    pages.forEach { item ->
                        NavigationBarItem(
                            selected = page == item.first,
                            onClick = { page = item.first },
                            icon = { Text(item.second, fontSize = 18.sp) },
                            label = {
                                Text(item.third, fontSize = 9.sp)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Orange,
                                selectedTextColor = Orange,
                                indicatorColor = Bg,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        }
    }

    if (showAdd && signedIn) {
        AddMemberDialog(
            price = price,
            saving = saving,
            onDismiss = { if (!saving) showAdd = false },
            onAdd = { name, phone, amount, date, method ->
                val paymentTime = parseDate(date)
                if (paymentTime == null) {
                    error = "Date incorrecte. Koresha dd/MM/yyyy."
                } else {
                    saving = true
                    error = ""
                    val memberRef = db.collection("members").document()
                    val batch = db.batch()
                    val expiry = if (amount > 0) nextExpiry(paymentTime) else 0L

                    batch.set(memberRef, mapOf(
                        "name" to name.trim(),
                        "phone" to phone.trim(),
                        "paid" to (amount > 0),
                        "expiry" to expiry,
                        "lastPaymentAt" to if (amount > 0) paymentTime else 0L,
                        "createdAt" to System.currentTimeMillis()
                    ))

                    if (amount > 0) {
                        val paymentRef = db.collection("payments").document()
                        batch.set(paymentRef, mapOf(
                            "memberId" to memberRef.id,
                            "memberName" to name.trim(),
                            "amount" to amount,
                            "paymentDate" to paymentTime,
                            "method" to method,
                            "adminEmail" to (auth.currentUser?.email ?: "")
                        ))
                    }

                    batch.commit()
                        .addOnSuccessListener {
                            saving = false
                            showAdd = false
                        }
                        .addOnFailureListener {
                            saving = false
                            error = it.localizedMessage ?: "Save failed"
                        }
                }
            }
        )
    }

    payingMember?.let { member ->
        PaymentDialog(
            member = member,
            saving = saving,
            onDismiss = { if (!saving) payingMember = null },
            onPay = { amount, date, method ->
                val paymentTime = parseDate(date)
                if (paymentTime == null || amount <= 0) {
                    error = "Shiramwo amahera n'itariki bibereye."
                } else {
                    saving = true
                    val base = maxOf(member.expiry, paymentTime)
                    val expiry = nextExpiry(base)
                    val paymentRef = db.collection("payments").document()
                    val batch = db.batch()

                    batch.update(
                        db.collection("members").document(member.id),
                        mapOf(
                            "paid" to true,
                            "expiry" to expiry,
                            "lastPaymentAt" to paymentTime
                        )
                    )
                    batch.set(paymentRef, mapOf(
                        "memberId" to member.id,
                        "memberName" to member.name,
                        "amount" to amount,
                        "paymentDate" to paymentTime,
                        "method" to method,
                        "adminEmail" to (auth.currentUser?.email ?: "")
                    ))

                    batch.commit()
                        .addOnSuccessListener {
                            saving = false
                            payingMember = null
                        }
                        .addOnFailureListener {
                            saving = false
                            error = it.localizedMessage ?: "Payment failed"
                        }
                }
            }
        )
    }

    editingMember?.let { member ->
        EditMemberDialog(
            member = member,
            onDismiss = { editingMember = null },
            onSave = { name, phone ->
                db.collection("members").document(member.id)
                    .update(mapOf("name" to name.trim(), "phone" to phone.trim()))
                    .addOnSuccessListener { editingMember = null }
                    .addOnFailureListener {
                        error = it.localizedMessage ?: "Update failed"
                    }
            }
        )
    }
}

@Composable
fun DashboardPage(
    total: Int, active: Int, expiring: Int, overdue: Int,
    monthMoney: Long, allMoney: Long, price: Long
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("DASHBOARD OVERVIEW", color = Orange,
                fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("REGISTERED MEMBERS", "$total", "👥", Modifier.weight(1f))
                    StatCard("PAID / ACTIVE", "$active", "✅", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("EXPIRING SOON", "$expiring", "⏳", Modifier.weight(1f))
                    StatCard("OVERDUE", "$overdue", "⚠️", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("COLLECTED THIS MONTH", "$monthMoney FBu", "💰", Modifier.weight(1f))
                    StatCard("MONTHLY PRICE", "$price FBu", "🎟️", Modifier.weight(1f))
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("TOTAL RECORDED PAYMENTS", color = Muted, fontSize = 11.sp)
                    Text("$allMoney FBu", color = Orange,
                        fontSize = 26.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun MembersPage(
    members: List<Member>,
    search: String,
    onSearch: (String) -> Unit,
    filter: String,
    onFilter: (String) -> Unit,
    onAdd: () -> Unit,
    onPay: (Member) -> Unit,
    onEdit: (Member) -> Unit,
    onDelete: (Member) -> Unit,
    language: String
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MEMBERS", color = Orange, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                OrangeButton("+ ADD MEMBER", onAdd)
            }
        }
        item { InputBox(search, onSearch, "Search name or phone") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("All", "Overdue", "Expiring", "Paid").forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { onFilter(option) },
                        label = { Text(option, fontSize = 9.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Orange,
                            selectedLabelColor = Bg,
                            labelColor = Muted
                        )
                    )
                }
            }
        }
        if (members.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎬", fontSize = 48.sp)
                    Text("NO MEMBERS FOUND", color = White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            items(members, key = { it.id }) { member ->
                MemberCard(
                    member = member,
                    onPay = { onPay(member) },
                    onEdit = { onEdit(member) },
                    onDelete = { onDelete(member) }
                )
            }
        }
    }
}

@Composable
fun PaymentsPage(payments: List<Payment>) {
    val sorted = payments.sortedByDescending { it.paymentDate }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("PAYMENT HISTORY", color = Orange,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Amafaranga yose yishuwe n'amatariki yayo.",
                color = Muted, fontSize = 12.sp)
        }
        item {
            val total = payments.sumOf { it.amount }
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("TOTAL PAYMENTS", color = Muted, fontSize = 11.sp)
                    Text("$total FBu", color = Orange,
                        fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        if (sorted.isEmpty()) {
            item { Text("Nta bwishyu burabikwa.", color = Muted) }
        } else {
            items(sorted, key = { it.id }) { payment ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(payment.memberName, color = White,
                            fontWeight = FontWeight.Bold)
                        Text("${payment.amount} FBu", color = Orange,
                            fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Text("Date: ${dateText(payment.paymentDate)}",
                            color = Muted, fontSize = 11.sp)
                        Text("Method: ${payment.method}",
                            color = Muted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsPage(members: List<Member>, payments: List<Payment>) {
    val grouped = payments.groupBy {
        SimpleDateFormat("MM/yyyy", Locale.getDefault())
            .format(Date(it.paymentDate))
    }
    val months = grouped.keys.sortedDescending()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("MONTHLY REPORTS", color = Orange,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Raporo z'abanywanyi n'amafaranga y'ukwezi.",
                color = Muted, fontSize = 12.sp)
        }
        item {
            StatCard("TOTAL MEMBERS", "${members.size}", "👥",
                Modifier.fillMaxWidth())
        }
        item {
            StatCard("TOTAL PAYMENTS", "${payments.sumOf { it.amount }} FBu",
                "💰", Modifier.fillMaxWidth())
        }
        if (months.isEmpty()) {
            item { Text("Nta raporo y'ubwishyu iraboneka.", color = Muted) }
        } else {
            items(months) { month ->
                val records = grouped[month] ?: emptyList()
                val money = records.sumOf { it.amount }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(month, color = Orange,
                            fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("Payments: ${records.size}", color = White)
                        Text("Money collected: $money FBu",
                            color = Green, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPage(
    price: Long,
    language: String,
    onSavePrice: (Long) -> Unit,
    onLanguage: (String) -> Unit
) {
    var priceText by remember(price) { mutableStateOf(price.toString()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("SETTINGS", color = Orange,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("MONTHLY SUBSCRIPTION PRICE", color = White,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        label = { Text("Price in FBu") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OrangeButton("SAVE PRICE") {
                        priceText.toLongOrNull()?.let {
                            if (it > 0) onSavePrice(it)
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("LANGUAGE / URURIMI", color = White,
                        fontWeight = FontWeight.Bold)
                    listOf("Kirundi", "English", "Français").forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item, color = White, modifier = Modifier.weight(1f))
                            RadioButton(
                                selected = language == item,
                                onClick = { onLanguage(item) },
                                colors = RadioButtonDefaults.colors(selectedColor = Orange)
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(16.dp)) {
                    Text("ADMIN ACCOUNTS", color = Orange,
                        fontWeight = FontWeight.Bold)
                    admins.forEach {
                        Text("• $it", color = White,
                            modifier = Modifier.padding(top = 8.dp))
                    }
                    Text(
                        "Les comptes admin sont gérés dans Firebase Authentication.",
                        color = Muted, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, emoji: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(13.dp)) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = Orange, fontSize = 18.sp,
                fontWeight = FontWeight.Black)
            Text(title, color = Muted, fontSize = 9.sp,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MemberCard(
    member: Member,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val active = member.paid && member.expiry > System.currentTimeMillis()
    val status = if (active) "PAID / ACTIVE" else "OVERDUE"

    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(member.name, color = White,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(member.phone, color = Muted, fontSize = 12.sp)
                }
                Text(status, color = if (active) Green else Red,
                    fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text("Expiry: ${dateText(member.expiry)}",
                color = Muted, fontSize = 11.sp)
            OrangeButton("RECORD PAYMENT") { onPay() }
            Row {
                TextButton(onClick = onEdit) { Text("EDIT", color = Orange) }
                TextButton(onClick = onDelete) { Text("DELETE", color = Red) }
            }
        }
    }
}

@Composable
fun InputBox(value: String, onValue: (String) -> Unit, hint: String) {
    Column(
        Modifier.fillMaxWidth()
            .background(Panel, RoundedCornerShape(10.dp))
            .padding(horizontal = 13.dp, vertical = 14.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = White, fontSize = 14.sp
            ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(hint, color = Muted, fontSize = 13.sp)
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun OrangeButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Orange),
        shape = RoundedCornerShape(9.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(text, color = Bg, fontWeight = FontWeight.Black, fontSize = 10.sp)
    }
}

@Composable
fun AddMemberDialog(
    price: Long,
    saving: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String, Long, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember(price) { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(dateText(System.currentTimeMillis())) }
    var method by remember { mutableStateOf("Lumicash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("ADD NEW MEMBER", color = Orange) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it },
                    label = { Text("Member name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it },
                    label = { Text("Phone number") }, singleLine = true)
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) },
                    label = { Text("Amount paid (FBu). 0 = unpaid") },
                    singleLine = true)
                OutlinedTextField(date, { date = it },
                    label = { Text("Payment date (dd/MM/yyyy)") },
                    singleLine = true)
                Text("Payment method", color = White)
                Row {
                    listOf("Lumicash", "EcoCash", "Cash").forEach {
                        TextButton(onClick = { method = it }) {
                            Text(it, color = if (method == it) Orange else Muted,
                                fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && name.isNotBlank() &&
                    phone.isNotBlank() && amount.toLongOrNull() != null,
                onClick = {
                    onAdd(name, phone, amount.toLong(), date, method)
                }
            ) { Text(if (saving) "SAVING..." else "ADD", color = Orange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("CANCEL", color = Muted)
            }
        }
    )
}

@Composable
fun PaymentDialog(
    member: Member,
    saving: Boolean,
    onDismiss: () -> Unit,
    onPay: (Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf("2000") }
    var date by remember { mutableStateOf(dateText(System.currentTimeMillis())) }
    var method by remember { mutableStateOf("Lumicash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("PAYMENT: ${member.name}", color = Orange) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) },
                    label = { Text("Amount in FBu") }, singleLine = true)
                OutlinedTextField(date, { date = it },
                    label = { Text("Date (dd/MM/yyyy)") }, singleLine = true)
                Text("Payment method", color = White)
                Row {
                    listOf("Lumicash", "EcoCash", "Cash").forEach {
                        TextButton(onClick = { method = it }) {
                            Text(it, color = if (method == it) Orange else Muted,
                                fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && (amount.toLongOrNull() ?: 0L) > 0,
                onClick = { onPay(amount.toLong(), date, method) }
            ) { Text(if (saving) "SAVING..." else "SAVE PAYMENT", color = Orange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("CANCEL", color = Muted)
            }
        }
    )
}

@Composable
fun EditMemberDialog(
    member: Member,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(member.id) { mutableStateOf(member.name) }
    var phone by remember(member.id) { mutableStateOf(member.phone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("EDIT MEMBER", color = Orange) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it },
                    label = { Text("Member name") })
                OutlinedTextField(phone, { phone = it },
                    label = { Text("Phone number") })
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phone.isNotBlank(),
                onClick = { onSave(name, phone) }
            ) { Text("SAVE", color = Orange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = Muted) }
        }
    )
}
