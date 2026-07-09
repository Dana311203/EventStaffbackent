package com.example.actividad_10

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.actividad_10.eventstaff.TableAssignment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlin.math.roundToInt

class ClientActivity : AppCompatActivity() {
    private val storage by lazy { AndroidEventStaffStorage(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!storage.isLoggedIn() || storage.loadLoginType() != "Client") {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(buildClientView())
    }

    private fun buildClientView(): View {
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.WHITE)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), systemBarHeight("status_bar_height") + dp(40), dp(24), dp(24))
        }

        scrollView.addView(root, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(buildHeader())
        root.addView(buildWelcomeCard())
        root.addView(buildReservationHint())
        root.addView(buildTableStatusCard())
        root.addView(buildLogoutButton())

        return scrollView
    }

    private fun buildHeader(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = blockLayout(bottom = 20)
        }

        container.addView(
            TextView(this).apply {
                text = "Restaurante Central"
                textSize = 28f
                setTextColor(UiColors.PrimaryDark)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
            }
        )

        return container
    }

    private fun buildWelcomeCard(): View {
        val card = cardBase()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val name = storage.loadLoginName() ?: "Cliente"

        container.addView(
            TextView(this).apply {
                text = "Bienvenido, $name"
                textSize = 18f
                setTextColor(UiColors.PrimaryDark)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        container.addView(
            TextView(this).apply {
                text = "Disfruta tu experiencia en nuestro restaurante. " +
                        "Consulta el estado de tu mesa y realiza reservaciones."
                textSize = 14f
                setTextColor(UiColors.Text)
                setPadding(0, dp(8), 0, 0)
            }
        )

        card.addView(container)
        return card
    }

    private fun buildReservationHint(): View {
        val card = cardBase().apply {
            layoutParams = blockLayout(top = 12)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        container.addView(
            TextView(this).apply {
                text = "Reservaciones"
                textSize = 15f
                setTextColor(UiColors.Primary)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        container.addView(
            TextView(this).apply {
                text = "Para hacer una reservacion, contacta a nuestro equipo de recepcion " +
                        "en el restaurante o llama al (555) 1234-5678."
                textSize = 14f
                setTextColor(UiColors.Text)
                setPadding(0, dp(6), 0, 0)
            }
        )

        card.addView(container)
        return card
    }

    private fun buildTableStatusCard(): View {
        val card = cardBase().apply {
            layoutParams = blockLayout(top = 12)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        container.addView(
            TextView(this).apply {
                text = "Estado de mesas"
                textSize = 15f
                setTextColor(UiColors.Primary)
                setTypeface(typeface, Typeface.BOLD)
            }
        )

        val sampleTables = listOf(
            TableAssignment(5, "Ana Lopez", 4, "20:00", "Ocupada"),
            TableAssignment(8, "Carlos Ruiz", 2, "20:30", "Disponible"),
            TableAssignment(3, "Ana Lopez", 6, "19:00", "Ocupada")
        )

        for (table in sampleTables) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, 0)
            }

            val statusColor = if (table.status == "Disponible") {
                UiColors.Primary
            } else {
                Color.parseColor("#E57373")
            }

            row.addView(
                View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(4), dp(36)).apply {
                        marginEnd = dp(8)
                    }
                    setBackgroundColor(statusColor)
                }
            )

            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            info.addView(
                TextView(this).apply {
                    text = "Mesa ${table.tableNumber} - ${table.guestCount} personas"
                    textSize = 14f
                    setTextColor(UiColors.Text)
                    setTypeface(typeface, Typeface.BOLD)
                }
            )

            info.addView(
                TextView(this).apply {
                    text = "${table.status} - ${table.time} - Mesero: ${table.waiterName}"
                    textSize = 12f
                    setTextColor(UiColors.Muted)
                }
            )

            row.addView(info)
            container.addView(row)
        }

        card.addView(container)
        return card
    }

    private fun buildLogoutButton(): View {
        val btn = MaterialButton(this).apply {
            text = "Cerrar sesion"
            isAllCaps = false
            minHeight = dp(50)
            cornerRadius = dp(10)
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(UiColors.Primary)
            rippleColor = android.content.res.ColorStateList.valueOf(UiColors.PrimaryDark)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) }

            setOnClickListener {
                GoogleSignInHelper.signOut(this@ClientActivity)
                storage.logout()
                startActivity(Intent(this@ClientActivity, LoginActivity::class.java))
                finish()
            }
        }
        return btn
    }

    private fun cardBase(): MaterialCardView {
        return MaterialCardView(this).apply {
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

    private fun systemBarHeight(resourceName: String): Int {
        val resourceId = resources.getIdentifier(resourceName, "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).roundToInt()
    }
}
