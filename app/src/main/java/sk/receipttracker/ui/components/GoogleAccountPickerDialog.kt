package sk.receipttracker.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sk.receipttracker.data.model.UserAccount
import sk.receipttracker.util.GoogleAuthHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleAccountPickerDialog(
    onAccountSelected: (UserAccount) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current

    val deviceAccounts = remember { GoogleAuthHelper.getDeviceGoogleAccounts(context) }

    var isCustomInput by remember { mutableStateOf(deviceAccounts.isEmpty()) }
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Registrácia cez Google", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Vyberte Váš Google účet na tomto zariadení alebo zadajte Google e-mail:",
                    fontSize = 13.sp,
                    color = Color.Gray
                )

                if (deviceAccounts.isNotEmpty() && !isCustomInput) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(deviceAccounts) { email ->
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val user = GoogleAuthHelper.createGoogleUserFromEmail(email)
                                        onAccountSelected(user)
                                    },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = email,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { isCustomInput = true },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Zadať iný Google e-mail", fontSize = 12.sp)
                    }
                } else {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            emailInput = it
                            emailError = false
                        },
                        label = { Text("Google e-mail (@gmail.com)") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        isError = emailError,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Vaše meno (voliteľné)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (deviceAccounts.isNotEmpty()) {
                        TextButton(
                            onClick = { isCustomInput = false },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text("← Späť na zoznam účtov v zariadení", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isCustomInput) {
                Button(
                    onClick = {
                        if (emailInput.isBlank() || !emailInput.contains("@")) {
                            emailError = true
                        } else {
                            val user = GoogleAuthHelper.createGoogleUserFromEmail(emailInput, nameInput)
                            onAccountSelected(user)
                        }
                    }
                ) {
                    Text("Registrovať / Prihlásiť sa")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Zrušiť")
            }
        }
    )
}
