@Composable
private fun LoginScreen(
    auth: FirebaseAuth,
    onLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val admins = listOf(
        "grnzpatricks@gmail.com",
        "gatoreeloi2004@gmail.com"
    )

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

        Text(
            "ADMIN LOGIN",
            color = White,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim() },
            label = { Text("Admin Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            colors = fieldColors()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            colors = fieldColors()
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (email.lowercase() !in admins) {
                    error = "This account is not an authorized admin."
                } else if (email.isBlank() || password.isBlank()) {
                    error = "Enter email and password."
                } else {
                    loading = true
                    error = ""
                    auth.signInWithEmailAndPassword(email, password)
                        .addOnSuccessListener {
                            loading = false
                            onLogin()
                        }
                        .addOnFailureListener {
                            loading = false
                            error = "Login failed. Check email and password."
                        }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Orange
            )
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
        Text(
            "AUTHORIZED ADMINISTRATORS ONLY",
            color = Muted
        )
    }
}
