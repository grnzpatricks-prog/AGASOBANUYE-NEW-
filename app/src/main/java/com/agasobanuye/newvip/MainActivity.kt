package com.agasobanuye.newvip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Dark = Color(0xFF17110E)
private val Panel = Color(0xFF281B15)
private val Orange = Color(0xFFFF7900)
private val White = Color(0xFFFFF8F2)
private val Muted = Color(0xFFB9AAA0)
private val ADMINS = setOf("grnzpatricks@gmail.com", "gatoreeloi2004@gmail.com")
private const val DEFAULT_PRICE = 2000L

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val amountPaid: Long = 0L,
    val paymentDate: String = "",
    val expiryDate: String = "",
    val method: String = ""
)

data class Payment(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0L,
    val paymentDate: String = "",
    val method: String = "",
    val adminEmail: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Dark) {
                    AppScreen()
                }
            }
        }
    }
}

@Composable
private fun AppScreen() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }

    var user by remember { mutableStateOf(auth.currentUser) }
    var members by remember { mutableStateOf(emptyList<Member>()) }
    var payments by remember { mutableStateOf(emptyList<Payment>()) }
    var monthlyPrice by remember { mutableLongStateOf(DEFAULT_PRICE) }
    var language by remember { mutableStateOf("English") }
    var page by remember { mutableStateOf("Dashboard") }
    var addOpen by remember { mutableStateOf(false) }
    var editMember by remember { mutableStateOf<Member?>(null) }
    var paymentMember by remember { mutableStateOf<Member?>(null) }
    var notice by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    DisposableEffect(user?.uid) {
        var memberReg: ListenerRegistration? = null
        var paymentReg: ListenerRegistration? = null
        var settingsReg: ListenerRegistration? = null

        if (user != null && user?.email?.trim()?.lowercase(Locale.ROOT) in ADMINS) {
            memberReg = db.collection("members").addSnapshotListener { snap, error ->
                if (error != null) notice = error.localizedMessage ?: "Members loading failed"
                else if (snap != null) {
                    members = snap.documents.map { d ->
                        Member(
                            id = d.id,
                            name = d.getString("name") ?: "",
                            phone = d.getString("phone") ?: "",
                            amountPaid = d.getLong("amountPaid") ?: 0L,
                            paymentDate = d.getString("paymentDate") ?: "",
                            expiryDate = d.getString("expiryDate") ?: "",
                            method = d.getString("method") ?: ""
                        )
                    }.sortedBy { it.name.lowercase(Locale.ROOT) }
                }
            }
            paymentReg = db.collection("payments").addSnapshotListener { snap, error ->
                if (error != null) notice = error.localizedMessage ?: "Payments loading failed"
                else if (snap != null) {
                    payments = snap.documents.map { d ->
                        Payment(
                            id = d.id,
                            memberId = d.getString("memberId") ?: "",
                            memberName = d.getString("memberName") ?: "",
                            amount = d.getLong("amount") ?: 0L,
                            paymentDate = d.getString("paymentDate") ?: "",
                            method = d.getString("method") ?: "",
                            adminEmail = d.getString("adminEmail") ?: ""
                        )
                    }.sortedWith(compareByDescending<Payment> { it.paymentDate }.thenByDescending { it.id })
                }
            }
            settingsReg = db.collection("settings").document("app")
                .addSnapshotListener { snap, error ->
                    if (error != null) notice = error.localizedMessage ?: "Settings loading failed"
                    if (snap != null && snap.exists()) {
                        monthlyPrice = snap.getLong("monthlyPrice") ?: DEFAULT_PRICE
                        language = snap.getString("language") ?: "English"
                    }
                }
        }
        onDispose {
            memberReg?.remove()
            paymentReg?.remove()
            settingsReg?.remove()
        }
    }

    val isAdmin = user?.email?.trim()?.lowercase(Locale.ROOT) in ADMINS
    if (!isAdmin) {
        LoginScreen(auth = auth, onError = { notice = it })
        if (notice.isNotBlank()) NoticeDialog(notice) { notice = "" }
        return
    }

    val today = todayString()
    val activeCount = members.count { it.expiryDate.isNotBlank() && it.expiryDate >= today }
    val expiredCount = members.count { it.expiryDate.isNotBlank() && it.expiryDate < today }
    val unpaidCount = members.count { it.amountPaid <= 0L }
    val monthKey = today.take(7)
    val totalMoney = payments.sumOf { it.amount }
    val monthMoney = payments.filter { it.paymentDate.startsWith(monthKey) }.sumOf { it.amount }

    Column(Modifier.fillMaxSize().background(Dark)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("🎬 AGASOBANUYE NEW VIP 🔥", color = Orange, fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleLarge)
                Text("MEMBER SUBSCRIPTION TRACKER", color = Muted,
                    style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = { auth.signOut(); page = "Dashboard" }) {
                Text(tr(language, "logout"), color = Orange)
            }
        }

        when (page) {
            "Dashboard" -> DashboardPage(
                language, members.size, activeCount, expiredCount, unpaidCount, totalMoney, monthMoney,
                onMembers = { page = "Members" },
                onPayments = { page = "Payments" },
                onReports = { page = "Reports" }
            )
            "Members" -> MembersPage(language, members, onAdd = { addOpen = true },
                onEdit = { editMember = it }, onPay = { paymentMember = it })
            "Payments" -> PaymentsPage(language, payments)
            "Reports" -> ReportsPage(language, members, payments)
            else -> SettingsPage(language, monthlyPrice, { p, l ->
                busy = true
                db.collection("settings").document("app")
                    .set(mapOf("monthlyPrice" to p, "language" to l))
                    .addOnCompleteListener { task ->
                        busy = false
                        if (!task.isSuccessful) notice = task.exception?.localizedMessage ?: "Settings save failed"
                    }
            }, busy)
        }

        NavigationBar(containerColor = Panel) {
            listOf("Dashboard", "Members", "Payments", "Reports", "Settings").forEach { item ->
                NavigationBarItem(
                    selected = page == item,
                    onClick = { page = item },
                    icon = { Text(when (item) {
                        "Dashboard" -> "⌂"
                        "Members" -> "👥"
                        "Payments" -> "💰"
                        "Reports" -> "📊"
                        else -> "⚙"
                    }) },
                    label = { Text(tr(language, item), maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Orange, selectedTextColor = Orange,
                        indicatorColor = Dark, unselectedIconColor = Muted, unselectedTextColor = Muted
                    )
                )
            }
        }
    }

    if (addOpen) {
        AddMemberDialog(language, monthlyPrice, onDismiss = { addOpen = false }) { name, phone, amount, payDate, expiry, method ->
            busy = true
            val doc = db.collection("members").document()
            val data = mapOf(
                "name" to name, "phone" to phone, "amountPaid" to amount,
                "paymentDate" to if (amount > 0L) payDate else "",
                "expiryDate" to if (amount > 0L) expiry else "",
                "method" to if (amount > 0L) method else ""
            )
            doc.set(data).addOnCompleteListener { task ->
                if (task.isSuccessful && amount > 0L) {
                    db.collection("payments").add(paymentMap(doc.id, name, amount, payDate, method, user?.email ?: ""))
                        .addOnCompleteListener { pTask ->
                            busy = false
                            if (!pTask.isSuccessful) notice = pTask.exception?.localizedMessage ?: "Payment history save failed"
                            addOpen = false
                        }
                } else {
                    busy = false
                    if (!task.isSuccessful) notice = task.exception?.localizedMessage ?: "Member save failed"
                    else addOpen = false
                }
            }
        }
    }

    editMember?.let { m ->
        EditMemberDialog(language, m, onDismiss = { editMember = null }) { name, phone, expiry ->
            busy = true
            db.collection("members").document(m.id)
                .update(mapOf("name" to name, "phone" to phone, "expiryDate" to expiry))
                .addOnCompleteListener {
                    busy = false
                    if (it.isSuccessful) editMember = null
                    else notice = it.exception?.localizedMessage ?: "Member update failed"
                }
        }
    }

    paymentMember?.let { m ->
        PaymentDialog(language, m, monthlyPrice, onDismiss = { paymentMember = null }) { amount, date, method ->
            busy = true
            val newExpiry = extendExpiry(m.expiryDate, date)
            db.collection("payments").add(paymentMap(m.id, m.name, amount, date, method, user?.email ?: ""))
                .addOnCompleteListener { pTask ->
                    if (!pTask.isSuccessful) {
                        busy = false
                        notice = pTask.exception?.localizedMessage ?: "Payment save failed"
                    } else {
                        db.collection("members").document(m.id).update(
                            mapOf("amountPaid" to amount, "paymentDate" to date,
                                "expiryDate" to newExpiry, "method" to method)
                        ).addOnCompleteListener { mTask ->
                            busy = false
                            if (mTask.isSuccessful) paymentMember = null
                            else notice = mTask.exception?.localizedMessage ?: "Payment saved but member update failed"
                        }
                    }
                }
        }
    }

    if (notice.isNotBlank()) NoticeDialog(notice) { notice = "" }
}

private fun paymentMap(id: String, name: String, amount: Long, date: String, method: String, admin: String) =
    mapOf("memberId" to id, "memberName" to name, "amount" to amount,
        "paymentDate" to date, "method" to method, "adminEmail" to admin,
        "createdAt" to System.currentTimeMillis())

@Composable
private fun LoginScreen(auth: FirebaseAuth, onError: (String) -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Dark).padding(24.dp),
        verticalArrangement = Arrangement.Center) {
        Text("🎬 AGASOBANUYE NEW VIP 🔥", color = Orange,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text("ADMIN LOGIN", color = White, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(24.dp))
        AppField("Admin Email", email, { email = it; error = "" }, KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = password, onValueChange = { password = it; error = "" },
            label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(), colors = fieldColors())
        Spacer(Modifier.height(20.dp))
        Button(onClick = {
            val e = email.trim().lowercase(Locale.ROOT)
            when {
                e.isBlank() || password.isBlank() -> error = "Enter email and password."
                e !in ADMINS -> error = "This account is not an authorized admin."
                else -> {
                    loading = true; error = ""
                    auth.signInWithEmailAndPassword(e, password).addOnCompleteListener { task ->
                        loading = false
                        if (!task.isSuccessful) error = task.exception?.localizedMessage ?: "Login failed"
                    }
                }
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
            Text(if (loading) "PLEASE WAIT..." else "LOGIN", color = Dark, fontWeight = FontWeight.Bold)
        }
        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(error, color = Color.Red)
        }
        Spacer(Modifier.height(20.dp))
        Text("AUTHORIZED ADMINISTRATORS ONLY", color = Muted)
    }
}

@Composable
private fun DashboardPage(
    lang: String, total: Int, active: Int, expired: Int, unpaid: Int,
    allMoney: Long, monthMoney: Long, onMembers: () -> Unit, onPayments: () -> Unit, onReports: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(lang, "Dashboard").uppercase(), color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        val cards = listOf(
            Triple(tr(lang, "totalMembers"), total.toString(), onMembers),
            Triple(tr(lang, "activeMembers"), active.toString(), onMembers),
            Triple(tr(lang, "expiredMembers"), expired.toString(), onMembers),
            Triple(tr(lang, "unpaidMembers"), unpaid.toString(), onMembers),
            Triple(tr(lang, "totalMoney"), "${money(allMoney)} FBu", onPayments),
            Triple(tr(lang, "thisMonth"), "${money(monthMoney)} FBu", onReports)
        )
        cards.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { c ->
                    Card(Modifier.weight(1f).padding(vertical = 5.dp).clickable { c.third() },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(c.first, color = Muted)
                            Spacer(Modifier.height(8.dp))
                            Text(c.second, color = Orange, fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersPage(lang: String, members: List<Member>, onAdd: () -> Unit,
                        onEdit: (Member) -> Unit, onPay: (Member) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(tr(lang, "Members").uppercase(), color = White, fontWeight = FontWeight.Bold)
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                Text("+ ${tr(lang, "addMember")}", color = Dark)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (members.isEmpty()) Text(tr(lang, "noMembers"), color = Muted)
        LazyColumn {
            items(members, key = { it.id }) { m ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(m.name, color = White, fontWeight = FontWeight.Bold)
                        Text("${tr(lang, "phone")}: ${m.phone}", color = Muted)
                        Text("${tr(lang, "paid")}: ${money(m.amountPaid)} FBu", color = Orange)
                        Text("${tr(lang, "paymentDate")}: ${m.paymentDate.ifBlank { "-" }}", color = Muted)
                        Text("${tr(lang, "expiry")}: ${m.expiryDate.ifBlank { "-" }}", color = Muted)
                        Text("${tr(lang, "method")}: ${m.method.ifBlank { "-" }}", color = Muted)
                        Row {
                            TextButton(onClick = { onPay(m) }) { Text(tr(lang, "pay"), color = Orange) }
                            TextButton(onClick = { onEdit(m) }) { Text(tr(lang, "edit"), color = White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentsPage(lang: String, payments: List<Payment>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(lang, "Payments").uppercase(), color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (payments.isEmpty()) Text(tr(lang, "noPayments"), color = Muted)
        LazyColumn {
            items(payments, key = { it.id }) { p ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(p.memberName, color = White, fontWeight = FontWeight.Bold)
                        Text("${money(p.amount)} FBu", color = Orange, fontWeight = FontWeight.Bold)
                        Text("${tr(lang, "date")}: ${p.paymentDate}", color = Muted)
                        Text("${tr(lang, "method")}: ${p.method}", color = Muted)
                        if (p.adminEmail.isNotBlank()) Text("Admin: ${p.adminEmail}", color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsPage(lang: String, members: List<Member>, payments: List<Payment>) {
    var selectedMonth by remember { mutableStateOf(todayString().take(7)) }
    val monthly = payments.filter { it.paymentDate.startsWith(selectedMonth) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(lang, "Reports").uppercase(), color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        AppField("Month (yyyy-MM)", selectedMonth, { if (it.length <= 7) selectedMonth = it })
        ReportLine(tr(lang, "totalMembers"), members.size.toString())
        ReportLine(tr(lang, "paymentsCount"), monthly.size.toString())
        ReportLine(tr(lang, "monthIncome"), "${money(monthly.sumOf { it.amount })} FBu")
        ReportLine(tr(lang, "allIncome"), "${money(payments.sumOf { it.amount })} FBu")
        ReportLine(tr(lang, "unpaidMembers"), members.count { it.amountPaid <= 0L }.toString())
    }
}

@Composable
private fun SettingsPage(lang: String, price: Long, onSave: (Long, String) -> Unit, busy: Boolean) {
    var priceText by remember(price) { mutableStateOf(price.toString()) }
    var selectedLang by remember(lang) { mutableStateOf(lang) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(lang, "Settings").uppercase(), color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(tr(lang, "monthlyPrice"), color = White)
        AppField("FBu", priceText, { priceText = it.filter(Char::isDigit) }, KeyboardType.Number)
        Spacer(Modifier.height(12.dp))
        Text(tr(lang, "language"), color = White)
        listOf("English", "Kirundi", "French").forEach { l ->
            Row(Modifier.fillMaxWidth().clickable { selectedLang = l }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selectedLang == l, onClick = { selectedLang = l },
                    colors = RadioButtonDefaults.colors(selectedColor = Orange))
                Text(l, color = White)
            }
        }
        Button(onClick = { priceText.toLongOrNull()?.takeIf { it > 0 }?.let { onSave(it, selectedLang) } },
            enabled = !busy, colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
            Text(if (busy) "SAVING..." else tr(lang, "saveSettings"), color = Dark)
        }
        Spacer(Modifier.height(18.dp))
        Text(tr(lang, "admins"), color = Orange, fontWeight = FontWeight.Bold)
        Text("grnzpatricks@gmail.com", color = White)
        Text("gatoreeloi2004@gmail.com", color = White)
        Text(tr(lang, "adminNote"), color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AddMemberDialog(lang: String, price: Long, onDismiss: () -> Unit,
                            onSave: (String, String, Long, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember(price) { mutableStateOf(price.toString()) }
    var payDate by remember { mutableStateOf(todayString()) }
    var expiry by remember { mutableStateOf(addOneMonth(todayString())) }
    var method by remember { mutableStateOf("Cash") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "addMember"), color = Orange) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                FormField(tr(lang, "fullName"), name) { name = it }
                FormField(tr(lang, "phone"), phone, KeyboardType.Phone) { phone = it }
                FormField(tr(lang, "amountPaid"), amount, KeyboardType.Number) { amount = it.filter(Char::isDigit) }
                FormField("Payment date (yyyy-MM-dd)", payDate) {
                    payDate = it
                    if (validDate(it)) expiry = addOneMonth(it)
                }
                FormField("Expiry date (yyyy-MM-dd)", expiry) { expiry = it }
                Text(tr(lang, "method"), color = White)
                MethodChoices(method) { method = it }
                Text(tr(lang, "zeroUnpaid"), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amount.toLongOrNull()
                if (name.isNotBlank() && phone.isNotBlank() && a != null && a >= 0 &&
                    (a == 0L || (validDate(payDate) && validDate(expiry)))) {
                    onSave(name.trim(), phone.trim(), a, payDate, expiry, method)
                }
            }) { Text(tr(lang, "saveMember"), color = Orange) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel"), color = White) } },
        containerColor = Panel, titleContentColor = Orange, textContentColor = White
    )
}

@Composable
private fun EditMemberDialog(lang: String, member: Member, onDismiss: () -> Unit,
                             onSave: (String, String, String) -> Unit) {
    var name by remember(member.id) { mutableStateOf(member.name) }
    var phone by remember(member.id) { mutableStateOf(member.phone) }
    var expiry by remember(member.id) { mutableStateOf(member.expiryDate) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(tr(lang, "edit"), color = Orange) },
        text = { Column {
            FormField(tr(lang, "fullName"), name) { name = it }
            FormField(tr(lang, "phone"), phone, KeyboardType.Phone) { phone = it }
            FormField("Expiry date (yyyy-MM-dd)", expiry) { expiry = it }
        } },
        confirmButton = { TextButton(onClick = {
            if (name.isNotBlank() && phone.isNotBlank() && validDate(expiry)) onSave(name.trim(), phone.trim(), expiry)
        }) { Text(tr(lang, "save"), color = Orange) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel"), color = White) } },
        containerColor = Panel, titleContentColor = Orange, textContentColor = White)
}

@Composable
private fun PaymentDialog(lang: String, member: Member, price: Long, onDismiss: () -> Unit,
                          onSave: (Long, String, String) -> Unit) {
    var amount by remember(member.id) { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(todayString()) }
    var method by remember { mutableStateOf("Cash") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(tr(lang, "recordPayment"), color = Orange) },
        text = { Column {
            Text(member.name, color = White)
            FormField(tr(lang, "amountPaid"), amount, KeyboardType.Number) { amount = it.filter(Char::isDigit) }
            FormField("Payment date (yyyy-MM-dd)", date) { date = it }
            Text(tr(lang, "method"), color = White)
            MethodChoices(method) { method = it }
        } },
        confirmButton = { TextButton(onClick = {
            val a = amount.toLongOrNull()
            if (a != null && a > 0 && validDate(date)) onSave(a, date, method)
        }) { Text(tr(lang, "savePayment"), color = Orange) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(lang, "cancel"), color = White) } },
        containerColor = Panel, titleContentColor = Orange, textContentColor = White)
}

@Composable
private fun MethodChoices(selected: String, onSelect: (String) -> Unit) {
    listOf("Lumicash", "EcoCash", "Cash").forEach { method ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected == method, onClick = { onSelect(method) },
                colors = RadioButtonDefaults.colors(selectedColor = Orange))
            Text(method, color = White)
        }
    }
}

@Composable
private fun FormField(label: String, value: String, keyboard: KeyboardType = KeyboardType.Text,
                      onChange: (String) -> Unit) {
    AppField(label, value, onChange, keyboard)
}

@Composable
private fun AppField(label: String, value: String, onChange: (String) -> Unit,
                     keyboard: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), colors = fieldColors())
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted)
        Text(value, color = Orange, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NoticeDialog(message: String, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Notice", color = Orange) },
        text = { Text(message, color = White) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK", color = Orange) } },
        containerColor = Panel)
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = White, unfocusedTextColor = White,
    focusedBorderColor = Orange, unfocusedBorderColor = Muted,
    focusedLabelColor = Orange, unfocusedLabelColor = Muted, cursorColor = Orange
)

private fun tr(lang: String, key: String): String {
    val en = mapOf(
        "Dashboard" to "Dashboard", "Members" to "Members", "Payments" to "Payments",
        "Reports" to "Reports", "Settings" to "Settings", "logout" to "LOGOUT",
        "totalMembers" to "TOTAL MEMBERS", "activeMembers" to "ACTIVE MEMBERS",
        "expiredMembers" to "EXPIRED MEMBERS", "unpaidMembers" to "UNPAID MEMBERS",
        "totalMoney" to "TOTAL MONEY", "thisMonth" to "THIS MONTH", "addMember" to "ADD MEMBER",
        "noMembers" to "No members yet", "phone" to "Phone", "paid" to "Paid",
        "paymentDate" to "Payment date", "expiry" to "Expiry", "method" to "Payment method",
        "pay" to "PAY", "edit" to "EDIT", "noPayments" to "No payments yet",
        "date" to "Date", "paymentsCount" to "Payments this month", "monthIncome" to "Income this month",
        "allIncome" to "All-time income", "monthlyPrice" to "Monthly subscription price (FBu)",
        "language" to "Language", "saveSettings" to "SAVE SETTINGS", "admins" to "AUTHORIZED ADMIN ACCOUNTS",
        "adminNote" to "Manage admin passwords and access in Firebase Authentication.",
        "fullName" to "Full name", "amountPaid" to "Amount paid (FBu)", "zeroUnpaid" to "Amount 0 means unpaid.",
        "saveMember" to "SAVE MEMBER", "cancel" to "CANCEL", "save" to "SAVE",
        "recordPayment" to "RECORD PAYMENT", "savePayment" to "SAVE PAYMENT"
    )
    val rn = mapOf(
        "Dashboard" to "Ahabanza", "Members" to "Abanywanyi", "Payments" to "Ubwishyu",
        "Reports" to "Raporo", "Settings" to "Amagenamiterere", "logout" to "SOHOKA",
        "totalMembers" to "ABANYWANYI BOSE", "activeMembers" to "ABAKORA", "expiredMembers" to "IGIHE CARARANGIYE",
        "unpaidMembers" to "ABATARISHURA", "totalMoney" to "AMAfaranga YOSE", "thisMonth" to "UKU KWEZI",
        "addMember" to "ONGERAMWO UMWANYWANYI", "noMembers" to "Nta munywanyi arahari", "phone" to "Telefone",
        "paid" to "Yishuye", "paymentDate" to "Itariki y'ubwishyu", "expiry" to "Iherezo", "method" to "Uburyo bwo kwishura",
        "pay" to "RIHURA", "edit" to "HINDURA", "noPayments" to "Nta bwishyu burabaho", "date" to "Itariki",
        "paymentsCount" to "Ubwishyu bwo muri uku kwezi", "monthIncome" to "Amafaranga y'uku kwezi",
        "allIncome" to "Amafaranga yose", "monthlyPrice" to "Igiciro c'ukwezi (FBu)", "language" to "Ururimi",
        "saveSettings" to "Bika", "admins" to "ABA-ADMIN BEMEWE",
        "adminNote" to "Gucungera amakonti bikorwa muri Firebase Authentication.",
        "fullName" to "Amazina yose", "amountPaid" to "Amafaranga yishuwe (FBu)", "zeroUnpaid" to "0 bisigura ko atarishura.",
        "saveMember" to "BIKA UMWANYWANYI", "cancel" to "HEBA", "save" to "BIKA",
        "recordPayment" to "ANDIKA UBWISHYU", "savePayment" to "BIKA UBWISHYU"
    )
    val fr = mapOf(
        "Dashboard" to "Tableau de bord", "Members" to "Membres", "Payments" to "Paiements",
        "Reports" to "Rapports", "Settings" to "Paramètres", "logout" to "DÉCONNEXION",
        "totalMembers" to "TOTAL DES MEMBRES", "activeMembers" to "MEMBRES ACTIFS",
        "expiredMembers" to "ABONNEMENTS EXPIRÉS", "unpaidMembers" to "NON PAYÉS",
        "totalMoney" to "TOTAL ARGENT", "thisMonth" to "CE MOIS", "addMember" to "AJOUTER MEMBRE",
        "noMembers" to "Aucun membre", "phone" to "Téléphone", "paid" to "Payé",
        "paymentDate" to "Date de paiement", "expiry" to "Expiration", "method" to "Mode de paiement",
        "pay" to "PAYER", "edit" to "MODIFIER", "noPayments" to "Aucun paiement", "date" to "Date",
        "paymentsCount" to "Paiements ce mois", "monthIncome" to "Revenu du mois", "allIncome" to "Revenu total",
        "monthlyPrice" to "Prix mensuel (FBu)", "language" to "Langue", "saveSettings" to "ENREGISTRER",
        "admins" to "COMPTES ADMIN AUTORISÉS", "adminNote" to "Gérez les accès dans Firebase Authentication.",
        "fullName" to "Nom complet", "amountPaid" to "Montant payé (FBu)", "zeroUnpaid" to "0 signifie non payé.",
        "saveMember" to "ENREGISTRER MEMBRE", "cancel" to "ANNULER", "save" to "ENREGISTRER",
        "recordPayment" to "ENREGISTRER PAIEMENT", "savePayment" to "ENREGISTRER PAIEMENT"
    )
    return when (lang) { "Kirundi" -> rn[key] ?: en[key] ?: key; "French" -> fr[key] ?: en[key] ?: key; else -> en[key] ?: key }
}

private fun todayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun parseDate(value: String): Date? = try {
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    f.isLenient = false
    f.parse(value)?.takeIf { f.format(it) == value }
} catch (_: Exception) { null }

private fun validDate(value: String): Boolean = parseDate(value) != null

private fun addOneMonth(value: String): String {
    val date = parseDate(value) ?: return value
    val cal = Calendar.getInstance().apply { time = date }
    val originalDay = cal.get(Calendar.DAY_OF_MONTH)
    cal.add(Calendar.MONTH, 1)
    if (cal.get(Calendar.DAY_OF_MONTH) < originalDay) {
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

private fun extendExpiry(oldExpiry: String, paymentDate: String): String {
    val base = if (validDate(oldExpiry) && oldExpiry > paymentDate) oldExpiry else paymentDate
    return addOneMonth(base)
}

private fun money(value: Long): String = "%,d".format(Locale.US, value)
