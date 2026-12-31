package com.argisofttechnology.argialarm

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * Ajustes: tamano de letra, contraste y los permisos que hacen falta para que la alarma suene a su
 * hora. Los permisos se piden aqui, uno a uno, con una frase que dice para que es cada uno; cuando
 * ya estan todos, esa parte de la pantalla no aparece.
 */
class SettingsActivity : BaseActivity() {

    private lateinit var contenido: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20f), dp(16f), dp(20f), dp(24f))
        }
        scroll.addView(contenido, fullWidth())
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
    }

    override fun onResume() {
        super.onResume()
        refrescar()
    }

    private fun refrescar() {
        contenido.removeAllViews()
        contenido.addView(makeHeading(getString(R.string.settings_title), palette))

        contenido.addView(makeSectionTitle(getString(R.string.section_text), palette))
        contenido.addView(makeBody(getString(R.string.text_now, nombreTexto()), palette))
        contenido.addView(
            makeButton(getString(R.string.text_normal), palette) { cambiarTexto(0) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.text_large), palette) { cambiarTexto(1) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.text_huge), palette) { cambiarTexto(2) },
            fullWidth()
        )

        contenido.addView(makeSectionTitle(getString(R.string.section_contrast), palette))
        contenido.addView(makeBody(getString(R.string.contrast_now, nombreContraste()), palette))
        contenido.addView(
            makeButton(getString(R.string.contrast_light), palette) { cambiarContraste(0) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.contrast_dark), palette) { cambiarContraste(1) },
            fullWidth()
        )
        contenido.addView(
            makeButton(getString(R.string.contrast_high), palette) { cambiarContraste(2) },
            fullWidth()
        )

        contenido.addView(makeSectionTitle(getString(R.string.section_permissions), palette))
        if (Permisos.faltan(this) == 0) {
            contenido.addView(makeBody(getString(R.string.permissions_ok), palette))
        }
        if (Permisos.alarmasExactas(this)) {
            contenido.addView(makeBody(getString(R.string.permission_exact_why), palette))
            contenido.addView(
                makeButton(getString(R.string.permission_exact_button), palette) { pedirAlarmasExactas() },
                fullWidth()
            )
        }
        if (Permisos.notificaciones(this)) {
            contenido.addView(makeBody(getString(R.string.permission_notifications_why), palette))
            contenido.addView(
                makeButton(getString(R.string.permission_notifications_button), palette) { pedirNotificaciones() },
                fullWidth()
            )
        }
        if (Permisos.pantallaCompleta(this)) {
            contenido.addView(makeBody(getString(R.string.permission_fullscreen_why), palette))
            contenido.addView(
                makeButton(getString(R.string.permission_fullscreen_button), palette) { pedirPantallaCompleta() },
                fullWidth()
            )
        }
        if (Permisos.bateria(this)) {
            contenido.addView(makeBody(getString(R.string.permission_battery_why), palette))
            contenido.addView(
                makeButton(getString(R.string.permission_battery_button), palette) { pedirBateria() },
                fullWidth()
            )
            contenido.addView(makeBody(getString(R.string.permission_battery_extra), palette))
        }

        contenido.addView(makeSectionTitle(getString(R.string.section_about), palette))
        contenido.addView(
            makeBody(
                getString(R.string.about_version, BuildConfig.VERSION_NAME),
                palette
            )
        )
    }

    private fun nombreTexto(): String = when (Prefs.textStep) {
        1 -> getString(R.string.text_large)
        2 -> getString(R.string.text_huge)
        else -> getString(R.string.text_normal)
    }

    private fun nombreContraste(): String = when (Prefs.contrast) {
        1 -> getString(R.string.contrast_dark)
        2 -> getString(R.string.contrast_high)
        else -> getString(R.string.contrast_light)
    }

    private fun cambiarTexto(paso: Int) {
        Prefs.textStep = paso
        announce(getString(R.string.text_now, nombreTexto()))
        recreate()
    }

    private fun cambiarContraste(paso: Int) {
        Prefs.contrast = paso
        announce(getString(R.string.contrast_now, nombreContraste()))
        recreate()
    }

    private fun pedirAlarmasExactas() {
        if (Build.VERSION.SDK_INT < 31) return
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                )
            )
        }.onFailure { announce(getString(R.string.permission_no_settings)) }
    }

    private fun pedirNotificaciones() {
        if (Build.VERSION.SDK_INT < 33) return
        requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            Permisos.CODIGO_NOTIFICACIONES
        )
    }

    private fun pedirPantallaCompleta() {
        if (Build.VERSION.SDK_INT < 34) return
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:$packageName")
                )
            )
        }.onFailure { announce(getString(R.string.permission_no_settings)) }
    }

    private fun pedirBateria() {
        runCatching {
            startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                )
            )
        }.onFailure { announce(getString(R.string.permission_no_settings)) }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == Permisos.CODIGO_NOTIFICACIONES) refrescar()
    }
}
