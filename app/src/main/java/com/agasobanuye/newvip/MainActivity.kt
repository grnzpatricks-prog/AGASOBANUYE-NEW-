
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
import java.util.Date
import java.util.Locale
import java.util.Calendar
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
        setContent {
            MaterialTheme {
                AgasobanuyeApp()
            }
        }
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

    var signedIn by remember {
        mutableStateOf(auth.currentUser != null)
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var members by remember { mutableStateOf(listOf<Member>()) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var language by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<Member?>(null) }

    DisposableEffect(signedIn) {
        var listener: ListenerRegistration? = null

        if (signedIn) {
            listener = db.collection("members")
                .addSnapshotListener { snapshot, exception ->
                    if (exception != null) {
                        error = exception.localizedMessage
                            ?: "Could not load members"
                    } else {
                        members = snapshot?.documents?.map { doc ->
                            Member(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                phone = doc.getString("phone") ?: "",
                                paid = doc.getBoolean("paid") ?: false,
                                expiry = doc.getLong("expiry") ?: 0L,
                                lastPaymentAt =
                                    doc.getLong("lastPaymentAt") ?: 0L
                            )
                        } ?: emptyList()
                    }
                }
        }

        onDispose {
            listener?.remove()
        }
    }

    val now = System.currentTimeMillis()

    val active = members.count {
        it.paid && it.expiry > now
    }

    val overdue = members.count {
        !it.paid || it.expiry <= now
    }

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

    val collected = members.count {
        it.lastPaymentAt >= monthStart
    } * 2000

    val filtered = members.filter { member ->
        val matches =
            member.name.contains(search, ignoreCase = true) ||
            member.phone.contains(search, ignoreCase = true)

        val status = when (filter) {
            "Overdue" -> !member.paid || member.expiry <= now
            "Expiring Soon" ->
                member.paid && member.expiry > now &&
                member.expiry - now <= TimeUnit.DAYS.toMillis(5)
            "Paid" -> member.paid && member.expiry > now
            else -> true
        }

        matches && status
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Bg
    ) {
        if (!signedIn) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "🎬 AGASOBANUYE",
                    color = Orange,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )

                Text(
                    "NEW VIP 🔥",
                    color = White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(Modifier.height(28.dp))

                InputBox(email, { email = it }, "Email")

                Spacer(Modifier.height(12.dp))

                PasswordBox(password, { password = it })

                Spacer(Modifier.height(18.dp))

                OrangeButton("LOGIN") {
                    error = ""

                    auth.signInWithEmailAndPassword(
                        email.trim(),
                        password
                    ).addOnSuccessListener {
                        signedIn = true
                    }.addOnFailureListener {
                        error = it.localizedMessage ?: "Login failed"
                    }
                }

                if (error.isNotBlank()) {
                    Text(error, color = Red)
                }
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
                            Text(
                                "🎬 AGASOBANUYE",
                                color = Orange,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black
                            )

                            Text(
                                "NEW VIP 🔥",
                                color = White,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Black
                            )

                            Text(
                                "MEMBER SUBSCRIPTION TRACKER",
                                color = Muted,
                                fontSize = 10.sp,
                                letterSpacing = 2.sp
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(
                                onClick = { language = !language }
                            ) {
                                Text(
                                    if (language) "KIR 🇧🇮" else "EN 🇬🇧",
                                    color = Orange
                                )
                            }

                            TextButton(
                                onClick = {
                                    auth.signOut()
                                    signedIn = false
                                    error = ""
                                }
                            ) {
                                Text("LOG OUT", color = Muted)
                            }
                        }
                    }
                }

                item {
                    Text(
                        "DASHBOARD OVERVIEW",
                        color = Orange,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(
                                "REGISTERED MEMBERS",
                                members.size.toString(),
                                "👥",
                                Modifier.weight(1f)
                            )
                            StatCard(
                                "PAID / ACTIVE",
                                active.toString(),
                                "✅",
                                Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(
                                "EXPIRING SOON",
                                expiring.toString(),
                                "⏳",
                                Modifier.weight(1f)
                            )
                            StatCard(
                                "OVERDUE",
                                overdue.toString(),
                                "⚠️",
                                Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard(
                                "COLLECTED THIS MONTH",
                                "$collected FBU",
                                "💰",
                                Modifier.weight(1f)
                            )
                            StatCard(
                                "MONTHLY PRICE",
                                "2,000 FBU",
                                "🎟️",
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Panel
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "TOTAL RECORDED AMOUNT",
                                color = Muted,
                                fontSize = 11.sp
                            )
                            Text(
                                "$collected FBU",
                                color = Orange,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (language) "ABANYWANYI"
                            else "MEMBER MANAGEMENT",
                            color = White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        OrangeButton("+ ADD NEW MEMBER") {
                            error = ""
                            showAdd = true
                        }
                    }
                }

                item {
                    InputBox(
                        search,
                        { search = it },
                        if (language) "Rondera izina canke telefone"
                        else "Search name or phone"
                    )
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            "All",
                            "Overdue",
                            "Expiring Soon",
                            "Paid"
                        ).forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = {
                                    Text(
                                        when {
                                            language && option == "All" -> "Bose"
                                            language && option == "Overdue" -> "Bakererewe"
                                            language && option == "Expiring Soon" -> "Bagira vuba"
                                            language && option == "Paid" -> "Abishuye"
                                            else -> option
                                        },
                                        fontSize = 9.sp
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

                if (error.isNotBlank()) {
                    item {
                        Text(
                            error,
                            color = Red,
                            fontSize = 12.sp
                        )
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 35.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🎬", fontSize = 55.sp)
                            Text(
                                "NO MEMBERS YET",
                                color = White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                "Add your first member to get started",
                                color = Muted,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { member ->
                        MemberCard(
                            member = member,
                            onPaid = {
                                val expiry =
                                    System.currentTimeMillis() +
                                    TimeUnit.DAYS.toMillis(30)

                                db.collection("members")
                                    .document(member.id)
                                    .update(
                                        mapOf(
                                            "paid" to true,
                                            "expiry" to expiry,
                                            "lastPaymentAt" to
                                                System.currentTimeMillis()
                                        )
                                    )
                                    .addOnFailureListener {
                                        error = it.localizedMessage
                                            ?: "Payment update failed"
                                    }
                            },
                            onEdit = {
                                editingMember = member
                            },
                            onDelete = {
                                db.collection("members")
                                    .document(member.id)
                                    .delete()
                                    .addOnFailureListener {
                                        error = it.localizedMessage
                                            ?: "Delete failed"
                                    }
                            }
                        )
                    }
                }
            }
        }

        if (showAdd && signedIn) {
            AddMemberDialog(
                saving = saving,
                onDismiss = {
                    if (!saving) showAdd = false
                },
                onAdd = { name, phone ->
                    error = ""
                    saving = true

                    db.collection("members")
                        .add(
                            mapOf(
                                "name" to name.trim(),
                                "phone" to phone.trim(),
                                "paid" to false,
                                "expiry" to 0L,
                                "lastPaymentAt" to 0L,
                                "createdAt" to System.currentTimeMillis()
                            )
                        )
                        .addOnSuccessListener {
                            saving = false
                            showAdd = false
                            error = ""
                        }
                        .addOnFailureListener { exception ->
                            saving = false
                            error = exception.localizedMessage
                                ?: "Could not save member"
                        }
                }
            )
        }

        editingMember?.let { member ->
            EditMemberDialog(
                member = member,
                onDismiss = { editingMember = null },
                onSave = { name, phone ->
                    db.collection("members")
                        .document(member.id)
                        .update(
                            mapOf(
                                "name" to name.trim(),
                                "phone" to phone.trim()
                            )
                        )
                        .addOnSuccessListener {
                            editingMember = null
                            error = ""
                        }
                        .addOnFailureListener {
                            error = it.localizedMessage
                                ?: "Update failed"
                        }
                }
            )
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    emoji: String,
    modifier: Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(13.dp)) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                value,
                color = Orange,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                title,
                color = Muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MemberCard(
    member: Member,
    onPaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val active =
        member.paid && member.expiry > System.currentTimeMillis()

    val date = if (member.expiry > 0L) {
        SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).format(Date(member.expiry))
    } else {
        "Not paid"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        member.name,
                        color = White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(member.phone, color = Muted, fontSize = 12.sp)
                }

                Text(
                    if (active) "● PAID" else "● OVERDUE",
                    color = if (active) Green else Red,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Text("Expiry: $date", color = Muted, fontSize = 11.sp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onPaid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Orange
                    )
                ) {
                    Text(
                        "MARK PAID • 2,000 FBU",
                        color = Bg,
                        fontSize = 9.sp
                    )
                }
            }

            Row {
                TextButton(onClick = onEdit) {
                    Text("EDIT", color = Orange)
                }
                TextButton(onClick = onDelete) {
                    Text("DELETE", color = Red)
                }
            }
        }
    }
}

@Composable
fun InputBox(
    value: String,
    onValue: (String) -> Unit,
    hint: String
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(10.dp))
            .padding(horizontal = 13.dp, vertical = 14.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = White,
                fontSize = 14.sp
            ),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(hint, color = Muted, fontSize = 13.sp)
                    }
                    inner()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PasswordBox(
    value: String,
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text("Password") },
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
fun OrangeButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Orange
        ),
        shape = RoundedCornerShape(9.dp),
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = 9.dp
        )
    ) {
        Text(
            text,
            color = Bg,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp
        )
    }
}

@Composable
fun AddMemberDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!saving) onDismiss()
        },
        containerColor = Panel,
        title = {
            Text("ADD NEW MEMBER", color = Orange)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving &&
                    name.isNotBlank() &&
                    phone.isNotBlank(),
                onClick = {
                    onAdd(name, phone)
                }
            ) {
                Text(
                    if (saving) "SAVING..." else "ADD",
                    color = Orange
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = onDismiss
            ) {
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
    var name by remember(member.id) {
        mutableStateOf(member.name)
    }
    var phone by remember(member.id) {
        mutableStateOf(member.phone)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Text("EDIT MEMBER", color = Orange)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Member name") }
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number") }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && phone.isNotBlank(),
                onClick = { onSave(name, phone) }
            ) {
                Text("SAVE", color = Orange)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Muted)
            }
        }
    )
}
