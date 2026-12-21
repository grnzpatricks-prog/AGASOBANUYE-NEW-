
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent { MaterialTheme { AgasobanuyeApp() } }
    }
}

data class Member(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val paid: Boolean = false,
    val expiry: Long = 0L,
    val lastPaymentAt: Long = 0L
)

@Composable
fun AgasobanuyeApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }

    var signedIn by remember { mutableStateOf(auth.currentUser != null) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    var members by remember { mutableStateOf(listOf<Member>()) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var language by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    DisposableEffect(signedIn) {
        var listener: ListenerRegistration? = null
        if (signedIn) {
            listener = db.collection("members").addSnapshotListener { snap, _ ->
                members = snap?.documents?.map { d ->
                    Member(
                        id = d.id,
                        name = d.getString("name") ?: "",
                        phone = d.getString("phone") ?: "",
                        paid = d.getBoolean("paid") ?: false,
                        expiry = d.getLong("expiry") ?: 0L,
                        lastPaymentAt = d.getLong("lastPaymentAt") ?: 0L
                    )
                } ?: emptyList()
            }
        }
        onDispose { listener?.remove() }
    }

    val now = System.currentTimeMillis()
    val active = members.count { it.paid && it.expiry > now }
    val overdue = members.count { !it.paid || it.expiry <= now }
    val expiring = members.count {
        it.paid && it.expiry > now &&
            it.expiry - now <= TimeUnit.DAYS.toMillis(5)
    }
    val monthStart = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.DAY_OF_MONTH, 1)
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val collected = members.count { it.lastPaymentAt >= monthStart } * 2000

    val filtered = members.filter { m ->
        val matches = m.name.contains(search, true) ||
            m.phone.contains(search, true)
        val status = when (filter) {
            "Overdue" -> !m.paid || m.expiry <= now
            "Expiring Soon" -> m.paid && m.expiry > now &&
                m.expiry - now <= TimeUnit.DAYS.toMillis(5)
            "Paid" -> m.paid && m.expiry > now
            else -> true
        }
        matches && status
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
        if (!signedIn) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("🎬 AGASOBANUYE", color = Orange, fontSize = 30.sp,
                    fontWeight = FontWeight.Black)
                Text("NEW VIP", color = White, fontSize = 25.sp,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(28.dp))
                InputBox(email, { email = it }, "Email")
                Spacer(Modifier.height(12.dp))
                InputBox(password, { password = it }, "Password")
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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🎬 AGASOBANUYE", color = Orange,
                                fontSize = 27.sp, fontWeight = FontWeight.Black)
                            Text("NEW VIP 🔥", color = White,
                                fontSize = 25.sp, fontWeight = FontWeight.Black)
                            Text("MEMBER SUBSCRIPTION TRACKER",
                                color = Muted, fontSize = 10.sp,
                                letterSpacing = 2.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(onClick = { language = !language }) {
                                Text(if (language) "KIR 🇧🇮" else "EN 🇬🇧",
                                    color = Orange)
                            }
                            TextButton(onClick = {
                                auth.signOut()
                                signedIn = false
                            }) {
                                Text("LOG OUT", color = Muted)
                            }
                        }
                    }
                }

                item {
                    Text("DASHBOARD OVERVIEW", color = Orange,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("REGISTERED MEMBERS", members.size.toString(),
                                "👥", Modifier.weight(1f))
                            StatCard("PAID / ACTIVE", active.toString(),
                                "✅", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("EXPIRING SOON", expiring.toString(),
                                "⏳", Modifier.weight(1f))
                            StatCard("OVERDUE", overdue.toString(),
                                "⚠️", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("COLLECTED THIS MONTH",
                                "${collected} FBU", "💰", Modifier.weight(1f))
                            StatCard("MONTHLY PRICE", "2,000 FBU",
                                "🎟️", Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("TOTAL RECORDED AMOUNT",
                                color = Muted, fontSize = 11.sp)
                            Text("$collected FBU", color = Orange,
                                fontSize = 25.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (language) "ABANYWANYI" else "MEMBER MANAGEMENT",
                            color = White, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        OrangeButton("+ ADD NEW MEMBER") {
                            showAdd = true
                        }
                    }
                }

                item {
                    InputBox(search, { search = it },
                        if (language) "Rondera izina canke telefone" else "Search name or phone")
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Overdue", "Expiring Soon", "Paid").forEach {
                            FilterChip(
                                selected = filter == it,
                                onClick = { filter = it },
                                label = {
                                    Text(
                                        when {
                                            language && it == "All" -> "Bose"
                                            language && it == "Overdue" -> "Bakererewe"
                                            language && it == "Expiring Soon" -> "Bagira vuba"
                                            language && it == "Paid" -> "Abishuye"
                                            else -> it
                                        },
                                        fontSize = 10.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Orange,
                                    selectedLabelColor = Bg,
                                    labelColor = Muted
                                )
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 35.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🎬", fontSize = 55.sp)
                            Text("NO MEMBERS YET", color = White,
                                fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Add your first member to get started",
                                color = Muted, fontSize = 12.sp)
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { member ->
                        MemberCard(
                            member = member,
                            onPaid = {
                                val expiry = System.currentTimeMillis() +
                                    TimeUnit.DAYS.toMillis(30)
                                db.collection("members").document(member.id)
                                    .update(
                                        mapOf(
                                            "paid" to true,
                                            "expiry" to expiry,
                                            "lastPaymentAt" to System.currentTimeMillis()
                                        )
                                    )
                            },
                            onDelete = {
                                db.collection("members").document(member.id).delete()
                            }
                        )
                    }
                }
            }
        }
    }

 
if (showAdd) {
    AddMemberDialog(
        onDismiss = { showAdd = false },
        onAdd = { n, p ->
            error = null

            db.collection("members").add(
                mapOf(
                    "name" to n.trim(),
                    "phone" to p.trim(),
                    "paid" to false,
                    "expiry" to 0L,
                    "lastPaymentAt" to 0L,
                    "createdAt" to System.currentTimeMillis()
                )
            ).addOnSuccessListener {
                showAdd = false
            }.addOnFailureListener { e ->
                error = e.localizedMessage ?: "Could not add member"
            }
        }
    )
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
            Spacer(Modifier.height(8.dp))
            Text(value, color = Orange, fontSize = 22.sp,
                fontWeight = FontWeight.Black)
            Text(title, color = Muted, fontSize = 9.sp,
                fontWeight = FontWeight.Bold, lineHeight = 12.sp)
        }
    }
}

@Composable
fun MemberCard(member: Member, onPaid: () -> Unit, onDelete: () -> Unit) {
    val active = member.paid && member.expiry > System.currentTimeMillis()
    val date = if (member.expiry > 0L)
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(member.expiry))
    else "Not paid"

    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(member.name, color = White, fontWeight = FontWeight.Bold,
                        fontSize = 16.sp)
                    Text(member.phone, color = Muted, fontSize = 12.sp)
                }
                Text(
                    if (active) "● PAID" else "● OVERDUE",
                    color = if (active) Green else Red,
                    fontWeight = FontWeight.Bold, fontSize = 10.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Expiry: $date", color = Muted, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onPaid,
                    colors = ButtonDefaults.buttonColors(containerColor = Orange)
                ) {
                    Text("MARK PAID • 2,000 FBU", color = Bg, fontSize = 10.sp)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onDelete) {
                    Text("DELETE", color = Red, fontSize = 10.sp)
                }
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
fun AddMemberDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("ADD NEW MEMBER", color = Orange) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text("Member name") }
                )
                OutlinedTextField(
                    phone, { phone = it },
                    label = { Text("Phone number") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onAdd(name.trim(), phone.trim())
                    }
                }
            ) { Text("ADD", color = Orange) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Muted)
            }
        }
    )
}
