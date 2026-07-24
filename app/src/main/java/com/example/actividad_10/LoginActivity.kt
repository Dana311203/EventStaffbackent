package com.example.actividad_10

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlin.math.roundToInt

class LoginActivity : AppCompatActivity() {
    private lateinit var storage: AndroidEventStaffStorage

    private var selectedRole = 0
    private lateinit var roleChips: List<MaterialCardView>

    private val validStaffNames = listOf(
        "Ana Lopez", "Carlos Ruiz", "Sofia Perez",
        "Miguel Torres", "Lucia Gomez"
    )
    private var pendingBiometricUser = ""
    private var pendingBiometricRole = ""

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val account = GoogleSignInHelper.getSignedInAccountFromIntent(result.data)
        if (account != null) {
            val displayName = account.displayName ?: account.email ?: "Cliente"
            storage.saveLoginUser(displayName, "Cliente", "Client")
            goToClient()
        } else {
            showGoogleError()
        }
    }

    private val biometricPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            performBiometricAuth()
        } else {
            showBiometricError("Permiso de biometria denegado")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storage = AndroidEventStaffStorage(this)

        if (storage.isLoggedIn()) {
            if (storage.loadLoginType() == "Staff") {
                goToMain()
            } else {
                goToClient()
            }
            return
        }

        setContentView(buildLoginScreen())
    }

    private fun buildLoginScreen(): View {
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.WHITE)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), systemBarHeight("status_bar_height") + dp(40), dp(24), dp(24))
        }

        scrollView.addView(
            root,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(buildLogoSection())
        root.addView(buildStaffLoginCard())
        root.addView(buildDivider("o"))
        root.addView(buildClientSection())

        return scrollView
    }

    private fun buildLogoSection(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = blockLayout(bottom = 24)
        }

        container.addView(
            TextView(this).apply {
                text = "EventStaff"
                textSize = 34f
                setTextColor(UiColors.PrimaryDark)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
            }
        )

        container.addView(
            TextView(this).apply {
                text = "Personal & Clientes"
                textSize = 15f
                setTextColor(UiColors.Muted)
                gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, 0)
            }
        )

        return container
    }

    private fun buildDivider(text: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = blockLayout(top = 20, bottom = 12)
        }

        row.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(1), 1f).apply { marginEnd = dp(12) }
            setBackgroundColor(UiColors.Border)
        })

        row.addView(TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(UiColors.Muted)
        })

        row.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(1), 1f).apply { marginStart = dp(12) }
            setBackgroundColor(UiColors.Border)
        })

        return row
    }

    private fun buildStaffLoginCard(): View {
        val card = MaterialCardView(this).apply {
            radius = dp(12).toFloat()
            cardElevation = 2f
            strokeColor = UiColors.Border
            strokeWidth = dp(1)
            setCardBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }

        container.addView(
            TextView(this).apply {
                text = "Acceso para personal"
                textSize = 13f
                setTextColor(UiColors.Muted)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 0, 0, dp(8))
            }
        )

        val nameInput = TextInputLayout(this).apply {
            hint = "Nombre de usuario"
            setHintTextColor(ColorStateList.valueOf(UiColors.Muted))
            boxStrokeColor = UiColors.Primary
            hintTextColor = ColorStateList.valueOf(UiColors.Primary)
            setPadding(0, 0, 0, dp(8))

            val editText = TextInputEditText(this.context).apply {
                id = View.generateViewId()
                textSize = 16f
                setTextColor(UiColors.Text)
            }
            addView(editText)
        }

        container.addView(nameInput)

        val roleLabel = TextView(this).apply {
            text = "Selecciona tu rol"
            textSize = 13f
            setTextColor(UiColors.Muted)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(8))
        }
        container.addView(roleLabel)

        val roleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val roles = listOf("Mesero", "Recepcionista", "Encargado")
        roleChips = roles.map { label ->
            val idx = roles.indexOf(label)
            val chip = roleButton(label, idx == 0)
            chip.setOnClickListener {
                roleChips.forEachIndexed { i, c ->
                    c.isSelected = i == idx
                    c.setCardBackgroundColor(if (i == idx) UiColors.PrimarySoft else Color.WHITE)
                    c.strokeWidth = dp(if (i == idx) 2 else 1)
                }
                selectedRole = idx
            }
            roleRow.addView(chip)
            chip
        }

        container.addView(roleRow)

        val loginBtn = MaterialButton(this).apply {
            text = "Iniciar sesion"
            isAllCaps = false
            minHeight = dp(50)
            cornerRadius = dp(10)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(UiColors.Primary)
            rippleColor = ColorStateList.valueOf(UiColors.PrimaryDark)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) }

            setOnClickListener {
                val username = nameInput.editText?.text?.toString()?.trim().orEmpty()
                val roleName = roles[selectedRole]

                if (username.isBlank()) {
                    nameInput.error = "Ingresa tu nombre"
                    return@setOnClickListener
                }

                if (!isValidStaffName(username)) {
                    nameInput.error = "Nombre o correo incorrecto"
                    return@setOnClickListener
                }

                nameInput.error = null
                storage.saveLoginUser(username, roleName, "Staff")
                goToMain()
            }
        }

        container.addView(loginBtn)

        val fingerprintBtn = MaterialButton(this).apply {
            text = "  Iniciar sesion con huella"
            isAllCaps = false
            minHeight = dp(50)
            cornerRadius = dp(10)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(UiColors.PrimaryDark)
            rippleColor = ColorStateList.valueOf(UiColors.Primary)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }

            setOnClickListener {
                val username = nameInput.editText?.text?.toString()?.trim().orEmpty()
                if (username.isBlank()) {
                    nameInput.error = "Ingresa tu nombre primero"
                    return@setOnClickListener
                }
                if (!isValidStaffName(username)) {
                    nameInput.error = "Nombre o correo incorrecto"
                    return@setOnClickListener
                }
                nameInput.error = null
                launchBiometric(username, roles[selectedRole])
            }
        }
        container.addView(fingerprintBtn)

        card.addView(container)
        return card
    }

    private fun buildClientSection(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = blockLayout(top = 4)
        }

        container.addView(
            TextView(this).apply {
                text = "Acceso para clientes"
                textSize = 13f
                setTextColor(UiColors.Muted)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(12))
            }
        )

        val googleBtn = MaterialButton(this).apply {
            text = "  Continuar con Google"
            isAllCaps = false
            minHeight = dp(50)
            cornerRadius = dp(10)
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(UiColors.Primary)
            rippleColor = ColorStateList.valueOf(UiColors.PrimaryDark)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )

            setOnClickListener { startGoogleSignIn() }
        }

        container.addView(googleBtn)

        container.addView(
            TextView(this).apply {
                text = "o continua como invitado"
                textSize = 12f
                setTextColor(UiColors.Muted)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
                setOnClickListener {
                    storage.saveLoginUser("Invitado", "Cliente", "Client")
                    goToClient()
                }
            }
        )

        return container
    }

    private fun startGoogleSignIn() {
        val signInIntent = GoogleSignInHelper.getSignInIntent(this)
        googleSignInLauncher.launch(signInIntent)
    }

    private fun showGoogleError() {
        com.google.android.material.snackbar.Snackbar.make(
            findViewById(android.R.id.content),
            "No se pudo iniciar sesion con Google. Verifica tu cuenta o usa invitado.",
            com.google.android.material.snackbar.Snackbar.LENGTH_LONG
        ).apply {
            setBackgroundTint(UiColors.PrimaryDark)
            setTextColor(Color.WHITE)
            show()
        }
    }

    private fun isValidStaffName(name: String): Boolean {
        return validStaffNames.any { it.equals(name, ignoreCase = true) }
    }

    private fun roleButton(label: String, selected: Boolean): MaterialCardView {
        return MaterialCardView(this).apply {
            radius = dp(8).toFloat()
            cardElevation = 0f
            strokeColor = UiColors.Primary
            strokeWidth = dp(if (selected) 2 else 1)
            isClickable = true
            isFocusable = true
            setCardBackgroundColor(if (selected) UiColors.PrimarySoft else Color.WHITE)
            isSelected = selected
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(6)
                topMargin = dp(4)
            }

            val text = TextView(context).apply {
                this.text = label
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(if (selected) UiColors.Primary else UiColors.Text)
                setTypeface(typeface, Typeface.BOLD)
            }
            addView(text)
        }
    }

    private fun launchBiometric(username: String, role: String) {
        pendingBiometricUser = username
        pendingBiometricRole = role

        if (checkSelfPermission(Manifest.permission.USE_BIOMETRIC) == PackageManager.PERMISSION_GRANTED) {
            performBiometricAuth()
        } else {
            biometricPermissionLauncher.launch(Manifest.permission.USE_BIOMETRIC)
        }
    }

    private fun performBiometricAuth() {
        if (!BiometricHelper.canAuthenticate(this)) {
            showBiometricError("El dispositivo no soporta autenticacion biométrica")
            return
        }

        BiometricHelper.authenticate(
            activity = this,
            title = "Autenticacion biométrica",
            subtitle = "Verifica tu identidad con tu huella digital",
            onSuccess = {
                storage.saveLoginUser(pendingBiometricUser, pendingBiometricRole, "Staff")
                goToMain()
            },
            onError = { msg -> showBiometricError(msg) },
            onFailed = {
                showBiometricError("Huella no reconocida. Intenta de nuevo.")
            }
        )
    }

    private fun showBiometricError(msg: String) {
        com.google.android.material.snackbar.Snackbar.make(
            findViewById(android.R.id.content),
            msg,
            com.google.android.material.snackbar.Snackbar.LENGTH_LONG
        ).apply {
            setBackgroundTint(UiColors.PrimaryDark)
            setTextColor(Color.WHITE)
            show()
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun goToClient() {
        startActivity(Intent(this, ClientActivity::class.java))
        finish()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }

    private fun systemBarHeight(resourceName: String): Int {
        val resourceId = resources.getIdentifier(resourceName, "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun blockLayout(top: Int = 0, bottom: Int = 0): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(top)
            bottomMargin = dp(bottom)
        }
    }
}
