package com.calberto_barbosa_jr.liberpecuniae


import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey

@Composable
fun BiometricLoginScreen(
    onLoginClick: (String) -> Unit,
    activity: FragmentActivity,
    securePreferences: SecurePreferences,
    keyName: String
) {
    var mensagem by remember { mutableStateOf("") }

    // Verifica disponibilidade da biometria ao iniciar
    LaunchedEffect(Unit) {
        mensagem = checkBiometricAvailability(activity)
    }

    val executor = ContextCompat.getMainExecutor(activity)

    val biometricPrompt = remember {
        BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    val cipher = result.cryptoObject?.cipher
                    val encrypted = cipher?.doFinal("user_token_secure".toByteArray())
                    securePreferences.saveToken(encrypted.toString())
                    mensagem = "Login realizado com segurança 🔐"
                }

                override fun onAuthenticationFailed() {
                    mensagem = "Biometria não reconhecida"
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    mensagem = "Erro: $errString"
                }
            }
        )
    }

    val promptInfo = remember {
        BiometricPrompt.PromptInfo.Builder()
            .setTitle("Login biométrico")
            .setSubtitle("Use sua biometria para acessar sua conta")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Login Seguro",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 40.dp)
        )

        Button(
            onClick = {
                val cipher = initCipher(keyName)
                val cryptoObject = BiometricPrompt.CryptoObject(cipher)
                biometricPrompt.authenticate(promptInfo, cryptoObject)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Entrar com biometria")
        }

        if (mensagem.isNotEmpty()) {
            Text(
                text = mensagem,
                fontSize = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
            )
        }
    }
}

private fun checkBiometricAvailability(activity: FragmentActivity): String {
    val biometricManager = BiometricManager.from(activity)
    return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
        BiometricManager.BIOMETRIC_SUCCESS -> "Biometria disponível"
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Dispositivo não possui biometria"
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biometria indisponível"
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Nenhuma biometria cadastrada"
        else -> ""
    }
}

private fun getSecretKey(keyName: String): SecretKey {
    val keyStore = KeyStore.getInstance("AndroidKeyStore")
    keyStore.load(null)
    return keyStore.getKey(keyName, null) as SecretKey
}

private fun getCipher(): Cipher {
    return Cipher.getInstance(
        "${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_CBC}/${KeyProperties.ENCRYPTION_PADDING_PKCS7}"
    )
}

private fun initCipher(keyName: String): Cipher {
    val cipher = getCipher()
    cipher.init(Cipher.ENCRYPT_MODE, getSecretKey(keyName))
    return cipher
}