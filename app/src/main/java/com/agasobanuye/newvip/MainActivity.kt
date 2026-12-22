
@Composable
private fun LoginScreen(
    auth: FirebaseAuth,
    onLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val admins = setOf(
        "grnzpatricks@gmail.com",
        "gatoreeloi2004@gmail.com"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Dark)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🎬 AGASOBANUYE NEW VIP 🔥",
            color = Orange,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "ADMIN LOGIN",
            color = White,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it.trim()
                error = ""
            },
            label = { Text("Admin Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Email
            ),
            colors = fieldColors()
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                error = ""
            },
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation =
                androidx.compose.ui.text.input.PasswordVisualTransformation(),
            colors = fieldColors()
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                val cleanEmail = email.trim().lowercase()

                when {
                    cleanEmail.isBlank() || password.isBlank() -> {
                        error = "Enter email and password."
                    }

                    cleanEmail !in admins -> {
                        error = "This account is not an authorized admin."
                    }

                    else -> {
                        loading = true
                        error = ""

                        auth.signInWithEmailAndPassword(
                            cleanEmail,
                            password
                        ).addOnCompleteListener { task ->
                            loading = false

                            if (task.isSuccessful) {
                                onLogin()
                            } else {
                                error = task.exception?.localizedMessage
                                    ?: "Login failed. Check email and password."
                            }
                        }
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
                text = if (loading) "PLEASE WAIT..." else "LOGIN",
                color = Dark,
                fontWeight = FontWeight.Bold
            )
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = error,
                color = Color.Red
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = "AUTHORIZED ADMINISTRATORS ONLY",
            color = Muted
        )
    }
}
