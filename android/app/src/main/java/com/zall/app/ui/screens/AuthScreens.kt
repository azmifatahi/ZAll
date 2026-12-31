package com.zall.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.zall.app.ui.components.GradientButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.zall.app.BuildConfig
import com.zall.app.R
import com.zall.app.ui.theme.ZAllGradient
import com.zall.app.viewmodel.AppViewModel

@Composable
fun AuthScreen(vm: AppViewModel) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var googleBusy by remember { mutableStateOf(false) }
    val loading by vm.isLoading.collectAsState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.horizontalGradient(ZAllGradient)),
    ) {
        val orbTransition = rememberInfiniteTransition(label = "orbs")
        val drift by orbTransition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "drift",
        )
        val logoPulse by orbTransition.animateFloat(
            initialValue = 1f, targetValue = 1.045f,
            animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "logoPulse",
        )
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .size(270.dp)
                    .offset(x = (-70f + drift * 46f).toInt().dp, y = (36f - drift * 30f).toInt().dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(210.dp)
                    .offset(x = (56f - drift * 38f).toInt().dp, y = (-64f + drift * 26f).toInt().dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .size(120.dp)
                    .offset(x = (-30f + drift * 22f).toInt().dp, y = (120f - drift * 18f).toInt().dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f)),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "ZAll logo",
                modifier = Modifier.size(116.dp).graphicsLayer { scaleX = logoPulse; scaleY = logoPulse },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "ZAll",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                "بروفايلك الرقمي في لمسة NFC واحدة",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "صور وملفات وسوشيال ميديا وبيانات تحويل — كلها خلف رابط واحد يفتح بروفايلك عند اللمس أو مسح QR.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // ---- Google sign-in (primary, fastest) ----
                    OutlinedButton(
                        onClick = {
                            error = null
                            googleBusy = true
                            vm.startGoogleSignIn { url, err ->
                                googleBusy = false
                                if (url != null) {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } else {
                                    error = err
                                }
                            }
                        },
                        enabled = !googleBusy && !loading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("G", fontWeight = FontWeight.ExtraBold, color = Color(0xFF4285F4))
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("الاستمرار مع Google")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "أو تابع بالبريد الإلكتروني",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    error?.let {
                        Spacer(Modifier.height(12.dp))
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(16.dp))

                    if (loading || googleBusy) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else if (!isRegister) {
                        GradientButton(
                            text = "تسجيل الدخول",
                            icon = Icons.Filled.Login,
                            enabled = email.isNotBlank() && password.isNotBlank(),
                            onClick = { error = null; vm.login(email, password) { e -> error = e } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { isRegister = true; error = null }) {
                            Text("ليس لديك حساب؟ أنشئ حساباً جديداً")
                        }
                    } else {
                        GradientButton(
                            text = "إنشاء الحساب",
                            icon = Icons.Filled.PersonAdd,
                            enabled = email.isNotBlank() && password.length >= 6,
                            onClick = { error = null; vm.register(email, password) { e -> error = e } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = { isRegister = false; error = null }) {
                            Text("لديك حساب بالفعل؟ سجل الدخول")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        uriHandler.openUri(BuildConfig.PUBLIC_BASE_URL.trimEnd('/') + "/edit")
                    }) {
                        Text("أو عبّئ بياناتك من صفحة الويب")
                    }
                }
            }
        }
    }
}
