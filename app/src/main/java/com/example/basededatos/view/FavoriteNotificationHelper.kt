package com.example.basededatos.view

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.basededatos.R

/**
 * Métodos para crear el canal y mostrar una notificación
 * cuando un libro se agrega a favoritos.
 */
object FavoriteNotificationHelper {

    const val CANAL_ID = "study_pulse_notifications"
    private const val CODIGO_PERMISO = 1001
    private const val NOTIFICACION_ID = 1002

    // 1. MÉTODO PARA CREAR EL CANAL
    fun crearCanalNoti(activity: Activity) {
        // Verificar el SDK actual
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Crear el canal
            val canal = NotificationChannel(
                CANAL_ID,
                "StudyPulse · Notificaciones",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            canal.description = "Avisos de favoritos y recordatorios académicos"

            // Crear administrador de notificaciones
            val adminNotificaciones =
                activity.getSystemService(NotificationManager::class.java)

            adminNotificaciones.createNotificationChannel(canal)
        }
    }

    // 2. MÉTODO PARA CREAR LA NOTIFICACIÓN
    fun mostrarNoti(activity: Activity, titulo: String) {
        // Crear el canal antes de publicar la notificación
        crearCanalNoti(activity)

        // Verificar el SDK que el usuario está ocupando
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            // Preguntar al usuario por el permiso de notificaciones
            activity.requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                CODIGO_PERMISO
            )

            Toast.makeText(
                activity,
                "Autoriza el permiso y vuelve a intentar",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Crear la notificación y su diseño
        val notificacion = NotificationCompat.Builder(activity, CANAL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Study Pulse")
            .setContentText("$titulo fue agregado a favoritos")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat
            .from(activity)
            .notify(NOTIFICACION_ID, notificacion)
    }
}
