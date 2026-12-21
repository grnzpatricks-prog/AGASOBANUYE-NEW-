package com.agasobanuye.newvip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgasobanuyeApp() }
    }
}

@Composable
fun AgasobanuyeApp() {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loggedIn by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val auth = remember { FirebaseAuth.getInstance() }

    if (!loggedIn) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("AGASOBANUYE NEW", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(email, { email = it }, label = { Text("Email") })
            OutlinedTextField(password, { password = it }, label = { Text("Password") })
            Button(onClick = {
                auth.signInWithEmailAndPassword(email.trim(), password)
                    .addOnSuccessListener { loggedIn = true }
                    .addOnFailureListener { error = it.message ?: "Login failed" }
            }) { Text("LOGIN") }
            Text(error)
        }
    } else {
        MembersScreen()
    }
}

data class Member(val id: String, val name: String, val phone: String, val paid: Boolean)

@Composable
fun MembersScreen() {
    val db = remember { FirebaseFirestore.getInstance() }
    var members by remember { mutableStateOf(listOf<Member>()) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener: ListenerRegistration = db.collection("members")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    error = e.message ?: "Error"
                } else {
                    members = snapshot?.documents?.map {
                        Member(
                            it.id,
                            it.getString("name") ?: "",
                            it.getString("phone") ?: "",
                            it.getBoolean("paid") ?: false
                        )
                    } ?: emptyList()
                }
            }
        onDispose { listener.remove() }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("AGASOBANUYE NEW", style = MaterialTheme.typography.headlineMedium)
        Text("Abanywanyi: ${members.size}")
        OutlinedTextField(name, { name = it }, label = { Text("Izina ry'umunywanyi") })
        OutlinedTextField(phone, { phone = it }, label = { Text("Telefone") })
        Button(onClick = {
            if (name.isNotBlank() && phone.isNotBlank()) {
                db.collection("members").add(
                    mapOf(
                        "name" to name.trim(),
                        "phone" to phone.trim(),
                        "paid" to false,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).addOnFailureListener { error = it.message ?: "Error" }
                name = ""
                phone = ""
            }
        }) { Text("ONGERA UMWANYI") }

        Text(error)
        LazyColumn {
            items(members) { member ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(member.name)
                        Text(member.phone)
                        Text(if (member.paid) "YARISHUYE" else "NTIYARIHA")
                    }
                    Column {
                        Button(onClick = {
                            db.collection("members").document(member.id)
                                .update("paid", true, "lastPaymentAt", System.currentTimeMillis())
                        }) { Text("RIHA") }
                        Button(onClick = {
                            db.collection("members").document(member.id).delete()
                        }) { Text("SIBA") }
                    }
                }
                Divider()
            }
        }
    }
}
