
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

private val ADMINS = setOf(
    "grnzpatricks@gmail.com",
    "gatoreeloi2004@gmail.com"
)

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val amountPaid: Long = 0,
    val paymentDate: String = "",
    val expiryDate: String = "",
    val method: String = ""
)

data class Payment(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Long = 0,
    val paymentDate: String = "",
    val method: String = "",
    val adminEmail: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(color = Dark) {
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
    var monthlyPrice by remember { mutableLongStateOf(2000L) }
    var page by remember { mutableStateOf("Dashboard") }
    var language by remember { mutableStateOf("English") }
    var showAdd by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<Member?>(null) }
    var showPayment by remember { mutableStateOf<Member?>(null) }
    var message by remember { mutableStateOf("") }

    DisposableEffect(auth) {
        val authListener = FirebaseAuth.AuthStateListener {
            user = it.currentUser
        }
        auth.addAuthStateListener(authListener)
        onDispose { auth.removeAuthStateListener(authListener) }
    }

    DisposableEffect(user?.uid) {
        var memberListener: ListenerRegistration? = null
        var paymentListener: ListenerRegistration? = null
        var settingsListener: ListenerRegistration? = null

        if (user != null) {
            memberListener = db.collection("members")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        members = snapshot.documents.mapNotNull { doc ->
                            Member(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                phone = doc.getString("phone") ?: "",
                                amountPaid = doc.getLong("amountPaid") ?: 0L,
                                paymentDate = doc.getString("paymentDate") ?: "",
                                expiryDate = doc.getString("expiryDate") ?: "",
                                method = doc.getString("method") ?: ""
                            )
                        }
                    } else if (error != null) {
                        message = error.localizedMessage ?: "Members loading error"
                    }
                }

            paymentListener = db.collection("payments")
                .addSnapshotListener { snapshot, error ->
                    if (error == null && snapshot != null) {
                        payments = snapshot.documents.mapNotNull { doc ->
                            Payment(
                                id = doc.id,
                                memberId = doc.getString("memberId") ?: "",
                                memberName = doc.getString("memberName") ?: "",
                                amount = doc.getLong("amount") ?: 0L,
                                paymentDate = doc.getString("paymentDate") ?: "",
                                method = doc.getString("method") ?: "",
                                adminEmail = doc.getString("adminEmail") ?: ""
                            )
                        }.sortedByDescending { it.paymentDate }
                    }
                }

            settingsListener = db.collection("settings")
                .document("app")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null && snapshot.exists()) {
                        monthlyPrice = snapshot.getLong("monthlyPrice") ?: 2000L
                        language = snapshot.getString("language") ?: "English"
                    }
                }
        }

        onDispose {
            memberListener?.remove()
            paymentListener?.remove()
            settingsListener?.remove()
        }
    }

    if (user == null || user?.email?.lowercase() !in ADMINS) {
        LoginScreen(auth) {
            user = auth.currentUser
        }
        return
    }

    val today = todayString()
    val active = members.count { it.expiryDate >= today && it.expiryDate.isNotBlank() }
    val expired = members.count { it.expiryDate.isNotBlank() && it.expiryDate < today }
    val unpaid = members.count { it.amountPaid == 0L }
    val totalMoney = payments.sumOf { it.amount }
    val currentMonth = today.take(7)
    val monthMoney = payments.filter { it.paymentDate.startsWith(currentMonth) }
        .sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Dark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "🎬 AGASOBANUYE NEW VIP 🔥",
                    color = Orange,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "MEMBER SUBSCRIPTION TRACKER",
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(onClick = {
                auth.signOut()
                user = null
            }) {
                Text("LOGOUT", color = Orange)
            }
        }

        when (page) {
            "Dashboard" -> DashboardPage(
                members.size, active, expired, unpaid,
                totalMoney, monthMoney,
                onMembers = { page = "Members" },
                onPayments = { page = "Payments" },
                onReports = { page = "Reports" }
            )

            "Members" -> MembersPage(
                members = members,
                onAdd = { showAdd = true },
                onEdit = { selectedMember = it },
                onPay = { showPayment = it }
            )

            "Payments" -> PaymentsPage(payments)

            "Reports" -> ReportsPage(
                members = members,
                payments = payments
            )

            "Settings" -> SettingsPage(
                price = monthlyPrice,
                language = language,
                onSave = { price, lang ->
                    db.collection("settings").document("app")
                        .set(
                            mapOf(
                                "monthlyPrice" to price,
                                "language" to lang
                            )
                        )
                        .addOnFailureListener {
                            message = it.localizedMessage ?: "Settings error"
                        }
                }
            )
        }

        Spacer(Modifier.weight(1f))

        NavigationBar(
            containerColor = Panel
        ) {
            listOf(
                "Dashboard", "Members", "Payments", "Reports", "Settings"
            ).forEach { item ->
                NavigationBarItem(
                    selected = page == item,
                    onClick = { page = item },
                    icon = {
                        Text(
                            when (item) {
                                "Dashboard" -> "⌂"
                                "Members" -> "👥"
                                "Payments" -> "💰"
                                "Reports" -> "📊"
                                else -> "⚙"
                            }
                        )
                    },
                    label = { Text(item, maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Orange,
                        selectedTextColor = Orange,
                        indicatorColor = Dark,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted
                    )
                )
            }
        }
    }

    if (showAdd) {
        AddMemberDialog(
            onDismiss = { showAdd = false },
            onSave = { name, phone, amount, payDate, expiry, method ->
                val doc = db.collection("members").document()
                val data = mapOf(
                    "name" to name,
                    "phone" to phone,
                    "amountPaid" to amount,
                    "paymentDate" to payDate,
                    "expiryDate" to expiry,
                    "method" to method
                )

                doc.set(data).addOnSuccessListener {
                    if (amount > 0) {
                        db.collection("payments").add(
                            mapOf(
                                "memberId" to doc.id,
                                "memberName" to name,
                                "amount" to amount,
                                "paymentDate" to payDate,
                                "method" to method,
                                "adminEmail" to (user?.email ?: "")
                            )
                        )
                    }
                    showAdd = false
                }.addOnFailureListener {
                    message = it.localizedMessage ?: "Could not save member"
                }
            }
        )
    }

    selectedMember?.let { member ->
        EditMemberDialog(
            member = member,
            onDismiss = { selectedMember = null },
            onSave = { name, phone, expiry ->
                db.collection("members").document(member.id)
                    .update(
                        mapOf(
                            "name" to name,
                            "phone" to phone,
                            "expiryDate" to expiry
                        )
                    )
                    .addOnSuccessListener { selectedMember = null }
                    .addOnFailureListener {
                        message = it.localizedMessage ?: "Update failed"
                    }
            }
        )
    }

    showPayment?.let { member ->
        PaymentDialog(
            member = member,
            onDismiss = { showPayment = null },
            onSave = { amount, date, method ->
                val newExpiry = extendExpiry(member.expiryDate, date)
                db.collection("payments").add(
                    mapOf(
                        "memberId" to member.id,
                        "memberName" to member.name,
                        "amount" to amount,
                        "paymentDate" to date,
                        "method" to method,
                        "adminEmail" to (user?.email ?: "")
                    )
                ).addOnSuccessListener {
                    db.collection("members").document(member.id)
                        .update(
                            mapOf(
                                "amountPaid" to amount,
                                "paymentDate" to date,
                                "expiryDate" to newExpiry,
                                "method" to method
                            )
                        )
                    showPayment = null
                }.addOnFailureListener {
                    message = it.localizedMessage ?: "Payment failed"
                }
            }
        )
    }

    if (message.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { message = "" },
            title = { Text("Notice") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { message = "" }) {
                    Text("OK", color = Orange)
                }
            },
            containerColor = Panel,
            titleContentColor = White,
            textContentColor = White
        )
    }
}

@Composable
private fun LoginScreen(
    auth: FirebaseAuth,
    onLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Dark)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "🎬 AGASOBANUYE NEW VIP 🔥",
            color = Orange,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
        Text("ADMIN LOGIN", color = White)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim(); error = "" },
            label = { Text("Admin Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = fieldColors()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; error = "" },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = fieldColors()
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val cleanEmail = email.trim().lowercase()
                when {
                    cleanEmail.isBlank() || password.isBlank() ->
                        error = "Enter email and password."

                    cleanEmail !in ADMINS ->
                        error = "This account is not an authorized admin."

                    else -> {
                        loading = true
                        error = ""
                        auth.signInWithEmailAndPassword(cleanEmail, password)
                            .addOnCompleteListener { task ->
                                loading = false
                                if (task.isSuccessful) onLogin()
                                else error = task.exception?.localizedMessage
                                    ?: "Login failed."
                            }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text(
                if (loading) "PLEASE WAIT..." else "LOGIN",
                color = Dark,
                fontWeight = FontWeight.Bold
            )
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
    total: Int,
    active: Int,
    expired: Int,
    unpaid: Int,
    allMoney: Long,
    monthMoney: Long,
    onMembers: () -> Unit,
    onPayments: () -> Unit,
    onReports: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("DASHBOARD", color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        val cards = listOf(
            Triple("TOTAL MEMBERS", total.toString(), onMembers),
            Triple("ACTIVE MEMBERS", active.toString(), onMembers),
            Triple("EXPIRED MEMBERS", expired.toString(), onMembers),
            Triple("UNPAID MEMBERS", unpaid.toString(), onMembers),
            Triple("TOTAL MONEY", money(allMoney), onPayments),
            Triple("THIS MONTH", money(monthMoney), onReports)
        )

        cards.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { card ->
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 5.dp)
                            .clickable { card.third() },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(card.first, color = Muted)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                card.second,
                                color = Orange,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MembersPage(
    members: List<Member>,
    onAdd: () -> Unit,
    onEdit: (Member) -> Unit,
    onPay: (Member) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MEMBERS", color = White, fontWeight = FontWeight.Bold)
            Button(
                onClick = onAdd,
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) {
                Text("+ ADD MEMBER", color = Dark)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn {
            items(members, key = { it.id }) { member ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(member.name, color = White, fontWeight = FontWeight.Bold)
                        Text("Phone: ${member.phone}", color = Muted)
                        Text("Paid: ${money(member.amountPaid)} FBu", color = Orange)
                        Text("Expiry: ${member.expiryDate}", color = Muted)
                        Text("Method: ${member.method}", color = Muted)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onPay(member) }) {
                                Text("PAY", color = Orange)
                            }
                            TextButton(onClick = { onEdit(member) }) {
                                Text("EDIT", color = White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentsPage(payments: List<Payment>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("PAYMENT HISTORY", color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))

        LazyColumn {
            items(payments, key = { it.id }) { payment ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(payment.memberName, color = White, fontWeight = FontWeight.Bold)
                        Text("Amount: ${money(payment.amount)} FBu", color = Orange)
                        Text("Date: ${payment.paymentDate}", color = Muted)
                        Text("Method: ${payment.method}", color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsPage(
    members: List<Member>,
    payments: List<Payment>
) {
    val month = todayString().take(7)
    val monthPayments = payments.filter { it.paymentDate.startsWith(month) }
    val monthTotal = monthPayments.sumOf { it.amount }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("MONTHLY REPORT", color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        ReportLine("Month", month)
        ReportLine("Total members", members.size.toString())
        ReportLine("Payments this month", monthPayments.size.toString())
        ReportLine("Money this month", "${money(monthTotal)} FBu")
        ReportLine("All payments", payments.size.toString())
    }
}

@Composable
private fun SettingsPage(
    price: Long,
    language: String,
    onSave: (Long, String) -> Unit
) {
    var priceText by remember(price) { mutableStateOf(price.toString()) }
    var selectedLanguage by remember(language) { mutableStateOf(language) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("SETTINGS", color = White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        Text("Monthly subscription price (FBu)", color = White)
        OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = it.filter(Char::isDigit) },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = fieldColors()
        )

        Spacer(Modifier.height(16.dp))
        Text("Language", color = White)

        listOf("English", "Kirundi", "French").forEach { lang ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    selectedLanguage = lang
                }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedLanguage == lang,
                    onClick = { selectedLanguage = lang },
                    colors = RadioButtonDefaults.colors(selectedColor = Orange)
                )
                Text(lang, color = White)
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val priceValue = priceText.toLongOrNull()
                if (priceValue != null && priceValue > 0) {
                    onSave(priceValue, selectedLanguage)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text("SAVE SETTINGS", color = Dark)
        }

        Spacer(Modifier.height(20.dp))
        Text("AUTHORIZED ADMIN ACCOUNTS", color = Orange)
        Text("grnzpatricks@gmail.com", color = White)
        Text("gatoreeloi2004@gmail.com", color = White)
    }
}

@Composable
private fun AddMemberDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("2000") }
    var payDate by remember { mutableStateOf(todayString()) }
    var expiry by remember { mutableStateOf(addOneMonth(todayString())) }
    var method by remember { mutableStateOf("Cash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADD MEMBER") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                FormField("Full name", name) { name = it }
                FormField("Phone number", phone) { phone = it }
                FormField("Amount paid (FBu)", amount) {
                    amount = it.filter(Char::isDigit)
                }
                FormField("Payment date (yyyy-MM-dd)", payDate) {
                    payDate = it
                    expiry = addOneMonth(it)
                }
                FormField("Expiry date (yyyy-MM-dd)", expiry) { expiry = it }

                Text("Payment method", color = White)
                listOf("Lumicash", "EcoCash", "Cash").forEach {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = method == it,
                            onClick = { method = it },
                            colors = RadioButtonDefaults.colors(selectedColor = Orange)
                        )
                        Text(it, color = White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = amount.toLongOrNull() ?: 0L
                if (name.isNotBlank() && phone.isNotBlank() &&
                    validDate(payDate) && validDate(expiry)
                ) {
                    onSave(name.trim(), phone.trim(), value, payDate, expiry, method)
                }
            }) {
                Text("SAVE MEMBER", color = Orange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = White)
            }
        },
        containerColor = Panel,
        titleContentColor = Orange,
        textContentColor = White
    )
}

@Composable
private fun EditMemberDialog(
    member: Member,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(member.name) }
    var phone by remember { mutableStateOf(member.phone) }
    var expiry by remember { mutableStateOf(member.expiryDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("EDIT MEMBER") },
        text = {
            Column {
                FormField("Name", name) { name = it }
                FormField("Phone", phone) { phone = it }
                FormField("Expiry date (yyyy-MM-dd)", expiry) { expiry = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && phone.isNotBlank() && validDate(expiry)) {
                    onSave(name.trim(), phone.trim(), expiry)
                }
            }) {
                Text("SAVE", color = Orange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = White)
            }
        },
        containerColor = Panel,
        titleContentColor = Orange,
        textContentColor = White
    )
}

@Composable
private fun PaymentDialog(
    member: Member,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf("2000") }
    var date by remember { mutableStateOf(todayString()) }
    var method by remember { mutableStateOf("Cash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("RECORD PAYMENT") },
        text = {
            Column {
                Text(member.name, color = White)
                FormField("Amount (FBu)", amount) {
                    amount = it.filter(Char::isDigit)
                }
                FormField("Payment date (yyyy-MM-dd)", date) { date = it }
                listOf("Lumicash", "EcoCash", "Cash").forEach {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = method == it,
                            onClick = { method = it },
                            colors = RadioButtonDefaults.colors(selectedColor = Orange)
                        )
                        Text(it, color = White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = amount.toLongOrNull() ?: 0L
                if (value > 0 && validDate(date)) {
                    onSave(value, date, method)
                }
            }) {
                Text("SAVE PAYMENT", color = Orange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = White)
            }
        },
        containerColor = Panel,
        titleContentColor = Orange,
        textContentColor = White
    )
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        singleLine = true,
        colors = fieldColors()
    )
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted)
        Text(value, color = Orange, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = White,
    unfocusedTextColor = White,
    focusedBorderColor = Orange,
    unfocusedBorderColor = Muted,
    focusedLabelColor = Orange,
    unfocusedLabelColor = Muted,
    cursorColor = Orange
)

private fun todayString(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

private fun validDate(value: String): Boolean {
    return try {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        format.isLenient = false
        format.parse(value) != null
    } catch (_: Exception) {
        false
    }
}

private fun addOneMonth(value: String): String {
    return try {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        format.isLenient = false
        val date = format.parse(value) ?: return value
        val calendar = Calendar.getInstance()
        calendar.time = date
        calendar.add(Calendar.MONTH, 1)
        format.format(calendar.time)
    } catch (_: Exception) {
        value
    }
}

private fun extendExpiry(oldExpiry: String, paymentDate: String): String {
    val base = if (
        validDate(oldExpiry) && oldExpiry > paymentDate
    ) oldExpiry else paymentDate

    return addOneMonth(base)
}

private fun money(value: Long): String {
    return "%,d".format(Locale.US, value)
}
