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
private val White = Color(0xFFFFF8F1)
private val Muted = Color(0xFFB9A99E)

private val ADMIN_EMAILS = setOf(
    "grnzpatricks@gmail.com",
    "gatoreeloi2004@gmail.com"
)

data class Member(
    val id: String = "", val name: String = "", val phone: String = "",
    val paid: Boolean = false, val expiry: String = "", val lastPaymentAt: String = ""
)

data class Payment(
    val id: String = "", val memberId: String = "", val memberName: String = "",
    val amount: Long = 0, val paymentDate: String = "", val method: String = "",
    val adminEmail: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AppScreen() } }
    }
}

private fun tr(language: String, key: String): String {
    val en = mapOf(
        "home" to "Home", "members" to "Members", "payments" to "Payments",
        "reports" to "Reports", "settings" to "Settings", "dashboard" to "DASHBOARD",
        "total" to "TOTAL MEMBERS", "active" to "ACTIVE MEMBERS",
        "unpaid" to "UNPAID MEMBERS", "expired" to "EXPIRED MEMBERS",
        "month" to "THIS MONTH (FBu)", "allmoney" to "TOTAL PAYMENTS (FBu)",
        "view" to "VIEW DETAILS", "add" to "+ ADD MEMBER",
        "history" to "PAYMENT HISTORY", "monthly" to "MONTHLY REPORT",
        "price" to "MONTHLY SUBSCRIPTION PRICE (FBu)", "language" to "LANGUAGE",
        "admins" to "ADMIN ACCOUNTS", "save" to "SAVE SETTINGS",
        "name" to "Full name", "phone" to "Phone number", "amount" to "Amount paid (FBu)",
        "paydate" to "Payment date (yyyy-MM-dd)", "expiry" to "Expiry date (yyyy-MM-dd)",
        "method" to "Payment method", "saveMember" to "SAVE MEMBER",
        "record" to "RECORD PAYMENT", "delete" to "DELETE", "edit" to "EDIT",
        "savePayment" to "SAVE PAYMENT", "cancel" to "CANCEL", "unpaidTag" to "UNPAID",
        "date" to "Date", "totalReceived" to "All money received",
        "paymentsMonth" to "Payments this month", "activeCount" to "Active members",
        "unpaidCount" to "Unpaid members", "allMembers" to "Total members",
        "methodLabel" to "Method", "logout" to "LOG OUT"
    )
    val rn = mapOf(
        "home" to "Ahabanza", "members" to "Abanywanyi", "payments" to "Amafaranga",
        "reports" to "Raporo", "settings" to "Amatunganyo", "dashboard" to "IBIRANGA",
        "total" to "ABANYWANYI BOSE", "active" to "ABAKORA", "unpaid" to "ABATARISHURA",
        "expired" to "ABARENZWE N'IGIHE", "month" to "AYAKIRIWE MURI UKWEZI",
        "allmoney" to "AMAFARANGA YOSE", "view" to "RABA", "add" to "+ ONGEREKO",
        "history" to "AMATEKA Y'UBWISHYU", "monthly" to "RAPORO Y'UKWEZI",
        "price" to "IGICIRO C'UKWEZI (FBu)", "language" to "URURIMI",
        "admins" to "ABA-ADMIN", "save" to "BIKA", "name" to "Amazina",
        "phone" to "Numero ya telefone", "amount" to "Amafaranga yishuwe (FBu)",
        "paydate" to "Itariki yishuye (yyyy-MM-dd)", "expiry" to "Itariki izorangirirako (yyyy-MM-dd)",
        "method" to "Uburyo bwo kwishura", "saveMember" to "BIKA UMUNYWANYI",
        "record" to "ANDIKA UBWISHYU", "delete" to "SIBA", "edit" to "HINDURA",
        "savePayment" to "BIKA UBWISHYU", "cancel" to "HEMBA", "unpaidTag" to "NTIYARISHURA",
        "date" to "Itariki", "totalReceived" to "Amafaranga yose yinjiye",
        "paymentsMonth" to "Ubwishyu bwo muri uku kwezi", "activeCount" to "Abanywanyi bakora",
        "unpaidCount" to "Abatarishura", "allMembers" to "Abanywanyi bose",
        "methodLabel" to "Uburyo", "logout" to "SOHOKA"
    )
    val fr = mapOf(
        "home" to "Accueil", "members" to "Membres", "payments" to "Paiements",
        "reports" to "Rapports", "settings" to "Paramètres", "dashboard" to "TABLEAU DE BORD",
        "total" to "TOTAL DES MEMBRES", "active" to "MEMBRES ACTIFS",
        "unpaid" to "MEMBRES IMPAYÉS", "expired" to "ABONNEMENTS EXPIRÉS",
        "month" to "CE MOIS (FBu)", "allmoney" to "TOTAL DES PAIEMENTS (FBu)",
        "view" to "VOIR", "add" to "+ AJOUTER", "history" to "HISTORIQUE DES PAIEMENTS",
        "monthly" to "RAPPORT MENSUEL", "price" to "PRIX MENSUEL (FBu)",
        "language" to "LANGUE", "admins" to "COMPTES ADMIN", "save" to "ENREGISTRER",
        "name" to "Nom complet", "phone" to "Téléphone", "amount" to "Montant payé (FBu)",
        "paydate" to "Date de paiement (yyyy-MM-dd)", "expiry" to "Date d'expiration (yyyy-MM-dd)",
        "method" to "Mode de paiement", "saveMember" to "ENREGISTRER LE MEMBRE",
        "record" to "ENREGISTRER PAIEMENT", "delete" to "SUPPRIMER", "edit" to "MODIFIER",
        "savePayment" to "ENREGISTRER PAIEMENT", "cancel" to "ANNULER", "unpaidTag" to "IMPAYÉ",
        "date" to "Date", "totalReceived" to "Total reçu", "paymentsMonth" to "Paiements ce mois",
        "activeCount" to "Membres actifs", "unpaidCount" to "Membres impayés",
        "allMembers" to "Total des membres", "methodLabel" to "Mode", "logout" to "DÉCONNEXION"
    )
    return when (language) {
        "English" -> en[key] ?: key
        "French" -> fr[key] ?: key
        else -> rn[key] ?: key
    }
}

@Composable
fun AppScreen() {
    val auth = remember { FirebaseAuth.getInstance() }
    var loggedIn by remember {
        mutableStateOf(
            auth.currentUser?.email?.lowercase(Locale.ROOT) in ADMIN_EMAILS
        )
    }

    if (!loggedIn) {
        LoginScreen(auth = auth) { loggedIn = true }
        return
    }

    val db = remember { FirebaseFirestore.getInstance() }
    var members by remember { mutableStateOf(listOf<Member>()) }
    var payments by remember { mutableStateOf(listOf<Payment>()) }
    var price by remember { mutableLongStateOf(2000L) }
    var language by remember { mutableStateOf("Kirundi") }
    var page by remember { mutableStateOf("home") }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Member?>(null) }
    var paying by remember { mutableStateOf<Member?>(null) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(auth.currentUser?.uid) {
        val a: ListenerRegistration = db.collection("members").addSnapshotListener { s, e ->
            if (e != null) error = e.localizedMessage ?: "Members load failed"
            members = s?.documents?.map { d ->
                Member(
                    d.id, d.getString("name") ?: "", d.getString("phone") ?: "",
                    d.getBoolean("paid") ?: false, d.getString("expiry") ?: "",
                    d.getString("lastPaymentAt") ?: ""
                )
            } ?: emptyList()
        }
        val b: ListenerRegistration = db.collection("payments").addSnapshotListener { s, e ->
            if (e != null) error = e.localizedMessage ?: "Payments load failed"
            payments = s?.documents?.map { d ->
                Payment(
                    d.id, d.getString("memberId") ?: "", d.getString("memberName") ?: "",
                    d.getLong("amount") ?: 0L, d.getString("paymentDate") ?: "",
                    d.getString("method") ?: "", d.getString("adminEmail") ?: ""
                )
            } ?: emptyList()
        }
        val c: ListenerRegistration = db.collection("settings").document("app")
            .addSnapshotListener { s, _ ->
                price = s?.getLong("price") ?: 2000L
                language = s?.getString("language") ?: "Kirundi"
            }
        onDispose { a.remove(); b.remove(); c.remove() }
    }

    val today = todayString()
    val monthKey = today.substring(0, 7)
    val active = members.count { it.paid && it.expiry >= today }
    val unpaid = members.count { !it.paid }
    val expired = members.count { it.paid && it.expiry.isNotBlank() && it.expiry < today }
    val monthlyPayments = payments.filter { it.paymentDate.startsWith(monthKey) }
    val monthlyMoney = monthlyPayments.sumOf { it.amount }
    val allMoney = payments.sumOf { it.amount }

    Column(Modifier.fillMaxSize().background(Dark)) {
        Column(Modifier.weight(1f).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "🎬 AGASOBANUYE NEW VIP 🔥", color = Orange,
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black
                    )
                    Text("MEMBER SUBSCRIPTION TRACKER", color = White,
                        style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = {
                    auth.signOut()
                    loggedIn = false
                }) {
                    Text(tr(language, "logout"), color = Orange, fontWeight = FontWeight.Bold)
                }
            }

            if (error.isNotBlank()) {
                Text(error, color = Color.Red, modifier = Modifier.padding(12.dp))
            }

            when (page) {
                "home" -> Dashboard(members.size, active, unpaid, expired, monthlyMoney, allMoney, language) { page = it }
                "members" -> MembersPage(
                    members, language, { adding = true }, { editing = it }, { paying = it },
                    { m ->
                        db.collection("members").document(m.id).delete()
                            .addOnFailureListener { error = it.localizedMessage ?: "Delete failed" }
                    }
                )
                "payments" -> PaymentsPage(payments, language)
                "reports" -> ReportsPage(members, payments, language)
                "settings" -> SettingsPage(price, language) { p, l ->
                    db.collection("settings").document("app")
                        .set(mapOf("price" to p, "language" to l))
                        .addOnFailureListener { error = it.localizedMessage ?: "Settings save failed" }
                }
            }
        }

        NavigationBar(containerColor = Panel) {
            listOf(
                "home" to "⌂", "members" to "♟", "payments" to "$",
                "reports" to "▤", "settings" to "⚙"
            ).forEach { (key, icon) ->
                NavigationBarItem(
                    selected = page == key, onClick = { page = key },
                    icon = { Text(icon) }, label = { Text(tr(language, key)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Orange, selectedTextColor = Orange,
                        unselectedIconColor = Muted, unselectedTextColor = Muted,
                        indicatorColor = Dark
                    )
                )
            }
        }
    }

    if (adding) AddMemberDialog(price, language, { adding = false }) { n, ph, amount, date, expiry, method ->
        val ref = db.collection("members").document()
        val batch = db.batch()
        batch.set(
            ref, mapOf(
                "name" to n, "phone" to ph, "paid" to (amount > 0),
                "expiry" to if (amount > 0) expiry else "",
                "lastPaymentAt" to if (amount > 0) date else ""
            )
        )
        if (amount > 0) {
            val p = db.collection("payments").document()
            batch.set(
                p, mapOf(
                    "memberId" to ref.id, "memberName" to n, "amount" to amount,
                    "paymentDate" to date, "method" to method,
                    "adminEmail" to (auth.currentUser?.email ?: ""),
                    "createdAt" to System.currentTimeMillis()
                )
            )
        }
        batch.commit().addOnFailureListener { error = it.localizedMessage ?: "Save failed" }
        adding = false
    }

    editing?.let { m ->
        EditMemberDialog(m, language, { editing = null }) { n, ph ->
            db.collection("members").document(m.id).update(mapOf("name" to n, "phone" to ph))
                .addOnFailureListener { error = it.localizedMessage ?: "Update failed" }
            editing = null
        }
    }

    paying?.let { m ->
        PaymentDialog(m, price, language, { paying = null }) { amount, date, method ->
            val base = if (m.expiry.isNotBlank() && m.expiry > date) m.expiry else date
            val expiry = addOneMonth(base)
            val batch = db.batch()
            batch.update(
                db.collection("members").document(m.id),
                mapOf("paid" to true, "expiry" to expiry, "lastPaymentAt" to date)
            )
            val ref = db.collection("payments").document()
            batch.set(
                ref, mapOf(
                    "memberId" to m.id, "memberName" to m.name, "amount" to amount,
                    "paymentDate" to date, "method" to method,
                    "adminEmail" to (auth.currentUser?.email ?: ""),
                    "createdAt" to System.currentTimeMillis()
                )
            )
            batch.commit().addOnFailureListener { error = it.localizedMessage ?: "Payment save failed" }
            paying = null
        }
    }
}

@Composable
private fun LoginScreen(auth: FirebaseAuth, onLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().background(Dark).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "🎬 AGASOBANUYE NEW VIP 🔥", color = Orange,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black
        )
        Spacer(Modifier.height(8.dp))
        Text("MEMBER SUBSCRIPTION TRACKER", color = White)
        Spacer(Modifier.height(28.dp))
        Text("ADMIN LOGIN", color = White, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = email, onValueChange = { email = it.trim() },
            label = { Text("Admin Email", color = Muted) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            colors = fieldColors()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password", color = Muted) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = fieldColors()
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val normalizedEmail = email.trim().lowercase(Locale.ROOT)
                if (normalizedEmail !in ADMIN_EMAILS) {
                    error = "This account is not an authorized admin."
                } else if (normalizedEmail.isBlank() || password.isBlank()) {
                    error = "Enter email and password."
                } else {
                    loading = true
                    error = ""
                    auth.signInWithEmailAndPassword(normalizedEmail, password)
                        .addOnSuccessListener { result ->
                            val signedEmail = result.user?.email?.lowercase(Locale.ROOT)
                            if (signedEmail in ADMIN_EMAILS) {
                                loading = false
                                onLogin()
                            } else {
                                auth.signOut()
                                loading = false
                                error = "This account is not an authorized admin."
                            }
                        }
                        .addOnFailureListener {
                            loading = false
                            error = "Login failed. Check email and password."
                        }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text(
                if (loading) "PLEASE WAIT..." else "LOGIN",
                color = Dark, fontWeight = FontWeight.Bold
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
private fun Dashboard(
    total: Int, active: Int, unpaid: Int, expired: Int, month: Long, all: Long,
    language: String, navigate: (String) -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(
            tr(language, "dashboard"), color = White,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(14.dp))
        val cards = listOf(
            Triple("total", total.toString(), "members"),
            Triple("active", active.toString(), "members"),
            Triple("unpaid", unpaid.toString(), "members"),
            Triple("expired", expired.toString(), "members"),
            Triple("month", money(month), "reports"),
            Triple("allmoney", money(all), "payments")
        )
        cards.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { item ->
                    Card(
                        Modifier.weight(1f).padding(bottom = 12.dp).clickable { navigate(item.third) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Panel)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(tr(language, item.first), color = Muted, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                item.second, color = Orange,
                                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black
                            )
                            Text(tr(language, "view") + " →", color = White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersPage(
    members: List<Member>, language: String, add: () -> Unit,
    edit: (Member) -> Unit, pay: (Member) -> Unit, delete: (Member) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr(language, "members").uppercase(), color = White, style = MaterialTheme.typography.titleLarge)
            Button(onClick = add, colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                Text(tr(language, "add"), color = Dark)
            }
        }
        LazyColumn {
            items(members) { m ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(m.name, color = White, fontWeight = FontWeight.Bold)
                        Text(m.phone, color = Muted)
                        Text(
                            if (m.paid) "${tr(language, "expiry")}: ${m.expiry}" else tr(language, "unpaidTag"),
                            color = if (m.paid) Orange else Color.Red
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { pay(m) }, colors = ButtonDefaults.buttonColors(containerColor = Orange)) {
                                Text(tr(language, "record"), color = Dark)
                            }
                            OutlinedButton(onClick = { edit(m) }) { Text(tr(language, "edit"), color = White) }
                            OutlinedButton(onClick = { delete(m) }) { Text(tr(language, "delete"), color = White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentsPage(payments: List<Payment>, language: String) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(tr(language, "history"), color = White, style = MaterialTheme.typography.titleLarge)
        LazyColumn {
            items(payments.sortedByDescending { it.paymentDate }) { p ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Panel)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(p.memberName, color = White, fontWeight = FontWeight.Bold)
                        Text("${money(p.amount)} FBu", color = Orange)
                        Text("${tr(language, "date")}: ${p.paymentDate}", color = Muted)
                        Text("${tr(language, "methodLabel")}: ${p.method}", color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportsPage(members: List<Member>, payments: List<Payment>, language: String) {
    val today = todayString()
    val month = payments.filter { it.paymentDate.startsWith(today.substring(0, 7)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr(language, "monthly"), color = White, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        StatLine(tr(language, "allMembers"), members.size.toString())
        StatLine(tr(language, "activeCount"), members.count { it.paid && it.expiry >= today }.toString())
        StatLine(tr(language, "unpaidCount"), members.count { !it.paid }.toString())
        StatLine(tr(language, "paymentsMonth"), month.size.toString())
        StatLine(tr(language, "month"), "${money(month.sumOf { it.amount })} FBu")
        StatLine(tr(language, "totalReceived"), "${money(payments.sumOf { it.amount })} FBu")
    }
}

@Composable
private fun SettingsPage(price: Long, language: String, save: (Long, String) -> Unit) {
    var priceText by remember(price) { mutableStateOf(price.toString()) }
    var lang by remember(language) { mutableStateOf(language) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr(language, "settings").uppercase(), color = White, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(14.dp))
        Text(tr(language, "price"), color = Muted)
        OutlinedTextField(
            priceText, { priceText = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(),
            singleLine = true, colors = fieldColors()
        )
        Spacer(Modifier.height(14.dp))
        Text(tr(language, "language"), color = Muted)
        listOf("Kirundi", "English", "French").forEach { option ->
            Row(Modifier.fillMaxWidth().clickable { lang = option }.padding(6.dp)) {
                RadioButton(lang == option, { lang = option }, colors = RadioButtonDefaults.colors(selectedColor = Orange))
                Text(option, color = White, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(tr(language, "admins"), color = Muted)
        Text("grnzpatricks@gmail.com", color = White)
        Text("gatoreeloi2004@gmail.com", color = White)
        Text("Manage admin accounts in Firebase Authentication.", color = Muted)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { save(priceText.toLongOrNull() ?: 2000L, lang) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Orange)
        ) {
            Text(tr(language, "save"), color = Dark, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddMemberDialog(
    price: Long, language: String, dismiss: () -> Unit,
    save: (String, String, Long, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(todayString()) }
    var expiry by remember { mutableStateOf(addOneMonth(todayString())) }
    var method by remember { mutableStateOf("Lumicash") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text(tr(language, "add").removePrefix("+ "), color = Orange) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                FormField(tr(language, "name"), name) { name = it }
                FormField(tr(language, "phone"), phone) { phone = it }
                FormField(tr(language, "amount"), amount) { amount = it.filter(Char::isDigit) }
                FormField(tr(language, "paydate"), date) {
                    date = it
                    if (validDate(it)) expiry = addOneMonth(it)
                }
                FormField(tr(language, "expiry"), expiry) { expiry = it }
                Text(tr(language, "method"), color = Muted)
                listOf("Lumicash", "EcoCash", "Cash").forEach { opt ->
                    Row(Modifier.clickable { method = opt }) {
                        RadioButton(method == opt, { method = opt }, colors = RadioButtonDefaults.colors(selectedColor = Orange))
                        Text(opt, color = White, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                if (invalid) Text("Check name, phone and dates (yyyy-MM-dd).", color = Color.Red)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val paidAmount = amount.toLongOrNull() ?: 0L
                    if (name.isNotBlank() && phone.isNotBlank() && validDate(date) &&
                        (paidAmount == 0L || validDate(expiry))) {
                        save(name.trim(), phone.trim(), paidAmount, date, expiry, method)
                    } else invalid = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) { Text(tr(language, "saveMember"), color = Dark) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(tr(language, "cancel"), color = White) } }
    )
}

@Composable
private fun EditMemberDialog(
    member: Member, language: String, dismiss: () -> Unit, save: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(member.name) }
    var phone by remember { mutableStateOf(member.phone) }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text(tr(language, "edit"), color = Orange) },
        text = {
            Column {
                FormField(tr(language, "name"), name) { name = it }
                FormField(tr(language, "phone"), phone) { phone = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank() && phone.isNotBlank()) save(name.trim(), phone.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) { Text(tr(language, "save"), color = Dark) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(tr(language, "cancel"), color = White) } }
    )
}

@Composable
private fun PaymentDialog(
    member: Member, price: Long, language: String, dismiss: () -> Unit,
    save: (Long, String, String) -> Unit
) {
    var amount by remember { mutableStateOf(price.toString()) }
    var date by remember { mutableStateOf(todayString()) }
    var method by remember { mutableStateOf("Lumicash") }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = Panel,
        title = { Text("${tr(language, "record")}: ${member.name}", color = Orange) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FormField(tr(language, "amount"), amount) { amount = it.filter(Char::isDigit) }
                FormField(tr(language, "paydate"), date) { date = it }
                listOf("Lumicash", "EcoCash", "Cash").forEach { opt ->
                    Row(Modifier.clickable { method = opt }) {
                        RadioButton(method == opt, { method = opt }, colors = RadioButtonDefaults.colors(selectedColor = Orange))
                        Text(opt, color = White, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                if (invalid) Text("Enter a positive amount and valid date.", color = Color.Red)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount.toLongOrNull() ?: 0L
                    if (value > 0 && validDate(date)) save(value, date, method) else invalid = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Orange)
            ) { Text(tr(language, "savePayment"), color = Dark) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(tr(language, "cancel"), color = White) } }
    )
}

@Composable
private fun FormField(label: String, value: String, change: (String) -> Unit) {
    OutlinedTextField(
        value, change, label = { Text(label, color = Muted) },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        singleLine = true, colors = fieldColors()
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = White, unfocusedTextColor = White,
    focusedBorderColor = Orange, unfocusedBorderColor = Muted,
    cursorColor = Orange, focusedLabelColor = Orange, unfocusedLabelColor = Muted
)

@Composable
private fun StatLine(label: String, value: String) {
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

private fun todayString(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun validDate(value: String): Boolean {
    return try {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        f.isLenient = false
        val d = f.parse(value) ?: return false
        f.format(d) == value
    } catch (_: Exception) {
        false
    }
}

private fun addOneMonth(value: String): String {
    return try {
        val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        f.isLenient = false
        val d = f.parse(value) ?: return value
        val cal = Calendar.getInstance()
        cal.time = d
        val day = cal.get(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, 1)
        cal.set(Calendar.DAY_OF_MONTH, minOf(day, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
        f.format(cal.time)
    } catch (_: Exception) {
        value
    }
}

private fun money(value: Long): String = String.format(Locale.US, "%,d", value)
