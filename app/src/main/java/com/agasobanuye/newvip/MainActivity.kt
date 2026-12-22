
package com.agasobanuye.newvip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
private val White = Color(0xFFFFF8F1)
private val Muted = Color(0xFFB9A99E)

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val paid: Boolean = false,
    val expiry: String = "",
    val lastPaymentAt: String = ""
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
        setContent { AppScreen() }
    }
}

@Composable
fun AppScreen() {
    val db = remember { FirebaseFirestore.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }

    var members by remember { mutableStateOf(listOf<Member>()) }
    var payments by remember { mutableStateOf(listOf<Payment>()) }
    var price by remember { mutableLongStateOf(2000L) }
    var language by remember { mutableStateOf("Kirundi") }
    var page by remember { mutableStateOf("Home") }
    var showAdd by remember { mutableStateOf(false) }
    var selectedMember by remember { mutableStateOf<Member?>(null) }
    var message by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val memberListener: ListenerRegistration =
            db.collection("members").addSnapshotListener { snap, _ ->
                members = snap?.documents?.mapNotNull { d ->
                    Member(
                        id = d.id,
                        name = d.getString("name") ?: "",
                        phone = d.getString("phone") ?: "",
                        paid = d.getBoolean("paid") ?: false,
                        expiry = d.getString("expiry") ?: "",
                        lastPaymentAt = d.getString("lastPaymentAt") ?: ""
                    )
                } ?: emptyList()
            }

        val paymentListener: ListenerRegistration =
            db.collection("payments").addSnapshotListener { snap, _ ->
                payments = snap?.documents?.mapNotNull { d ->
                    Payment(
                        id = d.id,
                        memberId = d.getString("memberId") ?: "",
                        memberName = d.getString("memberName") ?: "",
                        amount = d.getLong("amount") ?: 0L,
                        paymentDate = d.getString("paymentDate") ?: "",
                        method = d.getString("method") ?: "",
                        adminEmail = d.getString("adminEmail") ?: ""
                    )
                } ?: emptyList()
            }

        val settingsListener =
            db.collection("settings").document("app")
                .addSnapshotListener { snap, _ ->
                    price = snap?.getLong("price") ?: 2000L
                    language = snap?.getString("language") ?: "Kirundi"
                }

        onDispose {
            memberListener.remove()
            paymentListener.remove()
            settingsListener.remove()
        }
    }

    val today = todayString()
    val active = members.count { it.paid && it.expiry >= today }
    val unpaid = members.count { !it.paid }
    val expired = members.count { it.paid && it.expiry < today }
    val month = payments.filter { it.paymentDate.startsWith(today.takeLast(7)) }
        .sumOf { it.amount }
    val totalMoney = payments.sumOf { it.amount }

    Column(
        Modifier.fillMaxSize().background(Dark)
    ) {
        Column(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("🎬 AGASOBANUYE NEW VIP 🔥",
                    color = Orange,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black)
                Text("MEMBER SUBSCRIPTION TRACKER",
                    color = White,
                    style = MaterialTheme.typography.labelSmall)
            }

            when (page) {
                "Home" -> Dashboard(
                    members.size, active, unpaid, expired,
                    month, totalMoney,
                    onNavigate = { page = it }
                )
                "Members" -> MembersPage(
                    members,
                    onAdd = { showAdd = true },
                    onSelect = { selectedMember = it },
                    onDelete = { member ->
                        db.collection("members").document(member.id).delete()
                    }
                )
                "Payments" -> PaymentsPage(payments)
                "Reports" -> ReportsPage(members, payments)
                "Settings" -> SettingsPage(
                    price, language,
                    onSave = { newPrice, newLanguage ->
                        db.collection("settings").document("app")
                            .set(mapOf(
                                "price" to newPrice,
                                "language" to newLanguage
                            ))
                    }
                )
            }
        }

        NavigationBar(containerColor = Panel) {
            listOf(
                "Home" to "⌂",
                "Members" to "👥",
                "Payments" to "💰",
                "Reports" to "📊",
                "Settings" to "⚙"
            ).forEach { (name, symbol) ->
                NavigationBarItem(
                    selected = page == name,
                    onClick = { page = name },
                    icon = { Text(symbol) },
                    label = {
                        Text(
                            when (language) {
                                "English" -> name
                                "French" -> when (name) {
                                    "Home" -> "Accueil"
                                    "Members" -> "Membres"
                                    "Payments" -> "Paiements"
                                    "Reports" -> "Rapports"
                                    else -> "Réglages"
                                }
                                else -> when (name) {
                                    "Home" -> "Ahabanza"
                                    "Members" -> "Abanywanyi"
                                    "Payments" -> "Amafaranga"
                                    "Reports" -> "Raporo"
                                    else -> "Settings"
                                }
                            },
                            color = White
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Orange,
                        selectedTextColor = Orange,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted,
                        indicatorColor = Dark
                    )
                )
            }
        }
    }

    if (showAdd) {
        AddMemberDialog(
            price = price,
            onDismiss = { showAdd = false },
            onSave = { name, phone, amount, paymentDate, expiry, method ->
                val memberRef = db.collection("members").document()
                val batch = db.batch()
                batch.set(memberRef, mapOf(
                    "name" to name,
                    "phone" to phone,
                    "paid" to (amount > 0),
                    "expiry" to expiry,
                    "lastPaymentAt" to if (amount > 0) paymentDate else ""
                ))

                if (amount > 0) {
                    val paymentRef = db.collection("payments").document()
                    batch.set(paymentRef, mapOf(
                        "memberId" to memberRef.id,
                        "memberName" to name,
                        "amount" to amount,
                        "paymentDate" to paymentDate,
                        "method" to method,
                        "adminEmail" to (auth.currentUser?.email ?: "")
                    ))
                }
                batch.commit()
                showAdd = false
            }
        )
    }

    selectedMember?.let { member ->
        PaymentDialog(
            member = member,
            price = price,
            onDismiss = { selectedMember = null },
            onSave = { amount, date, method ->
                val base = if (member.expiry > date) member.expiry else date
                val newExpiry = addOneMonth(base)
                val batch = db.batch()
                batch.update(
                    db.collection("members").document(member.id),
                    mapOf(
                        "paid" to true,
                        "expiry" to newExpiry,
                        "lastPaymentAt" to date
                    )
                )
                val paymentRef = db.collection("payments").document()
                batch.set(paymentRef, mapOf(
                    "memberId" to member.id,
                    "memberName" to member.name,
                    "amount" to amount,
                    "paymentDate" to date,
                    "method" to method,
                    "adminEmail" to (auth.currentUser?.email ?: "")
                ))
                batch.commit()
                selectedMember = null
            }
        )
    }
}

@Composable
fun Dashboard(
    total: Int,
    active: Int,
    unpaid: Int,
    expired: Int,
    monthMoney: Long,
    allMoney: Long,
    onNavigate: (String) -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("DASHBOARD", color = White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        val cards = listOf(
            Triple("TOTAL MEMBERS", total.toString(), "Members"),
            Triple("ACTIVE MEMBERS", active.toString(), "Members"),
            Triple("UNPAID MEMBERS", unpaid.toString(), "Members"),
            Triple("EXPIRED MEMBERS", expired.toString(), "Members"),
            Triple("THIS MONTH (FBu)", money(monthMoney), "Reports"),
            Triple("TOTAL PAYMENTS (FBu)", money(allMoney), "Payments")
        )

        cards.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { card ->
                    Card(
                        modifier = Modifier.weight(1f).padding(bottom = 12.dp)
                            .clickable { onNavigate(card.third) },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(card.first, color = Muted,
                                style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(12.dp))
                            Text(card.second, color = Orange,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black)
                            Text("VIEW DETAILS →", color = White,
                                style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MembersPage(
    members: List<Member>,
    onAdd: () -> Unit,
    onSelect: (Member) -> Unit,
    onDelete: (Member) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("MEMBERS", color = White,
                style = MaterialTheme.typography.titleLarge)
            Button(onClick = onAdd,
                colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                Text("+ ADD MEMBER", color = Dark)
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn {
            items(members) { member ->
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(member.name, color = White,
                            fontWeight = FontWeight.Bold)
                        Text(member.phone, color = Muted)
                        Text(
                            if (member.paid) "Expiry: ${member.expiry}"
                            else "UNPAID",
                            color = if (member.paid) Orange else Color.Red
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSelect(member) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Orange
                                )
                            ) { Text("RECORD PAYMENT", color = Dark) }
                            OutlinedButton(onClick = { onDelete(member) }) {
                                Text("DELETE", color = White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentsPage(payments: List<Payment>) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("PAYMENT HISTORY", color = White,
            style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        LazyColumn {
            items(payments.sortedByDescending { it.paymentDate }) { payment ->
                Card(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(payment.memberName, color = White,
                            fontWeight = FontWeight.Bold)
                        Text("${money(payment.amount)} FBu",
                            color = Orange)
                        Text("Date: ${payment.paymentDate}", color = Muted)
                        Text("Method: ${payment.method}", color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsPage(members: List<Member>, payments: List<Payment>) {
    val month = todayString().takeLast(7)
    val monthly = payments.filter { it.paymentDate.endsWith(month) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("MONTHLY REPORT", color = White,
            style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        StatLine("Total members", members.size.toString())
        StatLine("Active members", members.count {
            it.paid && it.expiry >= todayString()
        }.toString())
        StatLine("Unpaid members", members.count { !it.paid }.toString())
        StatLine("Payments this month", monthly.size.toString())
        StatLine("Money this month", "${money(monthly.sumOf { it.amount })} FBu")
        StatLine("All money received", "${money(payments.sumOf { it.amount })} FBu")
    }
}

@Composable
fun SettingsPage(
    price: Long,
    language: String,
    onSave: (Long, String) -> Unit
) {
    var priceText by remember(price) { mutableStateOf(price.toString()) }
    var selectedLanguage by remember(language) { mutableStateOf(language) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("SETTINGS", color = White,
            style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Text("MONTHLY SUBSCRIPTION PRICE (FBu)", color = Muted)
        OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = it.filter(Char::isDigit) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = fieldColors()
        )
        Spacer(Modifier.height(16.dp))
        Text("LANGUAGE", color = Muted)
        listOf("Kirundi", "English", "French").forEach { lang ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    selectedLanguage = lang
                }.padding(8.dp)
            ) {
                RadioButton(
                    selected = selectedLanguage == lang,
                    onClick = { selectedLanguage = lang },
                    colors = RadioButtonDefaults.colors(selectedColor = Orange)
                )
                Text(lang, color = White,
                    modifier = Modifier.padding(top = 12.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("ADMIN ACCOUNTS", color = Muted)
        Text("grnzpatricks@gmail.com", color = White)
        Text("gatoreeloi2004@gmail.com", color = White)
        Text("Manage admin access through Firebase Authentication.",
            color = Muted)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                onSave(priceText.toLongOrNull() ?: 2000L, selectedLanguage)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text("SAVE SETTINGS", color = Dark,
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun AddMemberDialog(
    price: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(todayString()) }
    var expiry by remember { mutableStateOf(addOneMonth(todayString())) }
    var method by remember { mutableStateOf("Cash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("ADD NEW MEMBER", color = Orange) },
        text = {
            Column(
                Modifier.heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                FormField("Full name", name) { name = it }
                FormField("Phone number", phone) { phone = it }
                FormField("Amount paid (FBu)", amount) {
                    amount = it.filter(Char::isDigit)
                }
                FormField("Payment date (yyyy-MM-dd)", date) {
                    date = it
                    expiry = addOneMonth(it)
                }
                FormField("Expiry date (yyyy-MM-dd)", expiry) {
                    expiry = it
                }
                Text("Payment method", color = Muted)
                listOf("Lumicash", "EcoCash", "Cash").forEach {
                    Row(Modifier.clickable { method = it }) {
                        RadioButton(
                            selected = method == it,
                            onClick = { method = it },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Orange
                            )
                        )
                        Text(it, color = White,
                            modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank() &&
                        validDate(date) && validDate(expiry)
                    ) {
                        onSave(name, phone, amount.toLongOrNull() ?: 0L,
                            date, expiry, method)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) { Text("SAVE MEMBER", color = Dark) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = White)
            }
        }
    )
}

@Composable
fun PaymentDialog(
    member: Member,
    price: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(todayString()) }
    var method by remember { mutableStateOf("Cash") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("PAYMENT: ${member.name}", color = Orange) },
        text = {
            Column {
                FormField("Amount (FBu)", amount) {
                    amount = it.filter(Char::isDigit)
                }
                FormField("Payment date (yyyy-MM-dd)", date) { date = it }
                listOf("Lumicash", "EcoCash", "Cash").forEach {
                    Row(Modifier.clickable { method = it }) {
                        RadioButton(
                            selected = method == it,
                            onClick = { method = it },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Orange
                            )
                        )
                        Text(it, color = White,
                            modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount.toLongOrNull() ?: 0L
                    if (value > 0 && validDate(date)) {
                        onSave(value, date, method)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) { Text("SAVE PAYMENT", color = Dark) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = White)
            }
        }
    )
}

@Composable
fun FormField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = Muted) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        singleLine = true,
        colors = fieldColors()
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = White,
    unfocusedTextColor = White,
    focusedBorderColor = Orange,
    unfocusedBorderColor = Muted,
    cursorColor = Orange,
    focusedLabelColor = Orange,
    unfocusedLabelColor = Muted
)

@Composable
fun StatLine(label: String, value: String) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = Panel)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = White)
            Text(value, color = Orange, fontWeight = FontWeight.Bold)
        }
    }
}

fun todayString(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun validDate(value: String): Boolean = try {
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    format.isLenient = false
    format.parse(value) != null
} catch (_: Exception) {
    false
}

fun addOneMonth(value: String): String = try {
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

fun money(value: Long): String =
    String.format(Locale.US, "%,d", value)
