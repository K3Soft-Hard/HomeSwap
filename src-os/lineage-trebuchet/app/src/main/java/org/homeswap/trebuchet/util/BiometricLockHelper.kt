package org.homeswap.trebuchet.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast

object BiometricLockHelper {

    fun authenticate(
        activity: Activity?,
        title: String,
        subtitle: String,
        fallbackIntentLauncher: ((Intent) -> Unit)? = null,
        onSuccess: () -> Unit,
        onError: () -> Unit = {},
    ) {
        if (activity == null) {
            onError()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val builder = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }

                val prompt = builder.build()
                val cancelSignal = CancellationSignal()
                prompt.authenticate(
                    cancelSignal,
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            activity.runOnUiThread { onSuccess() }
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            activity.runOnUiThread {
                                // If no biometric/credential is enrolled on the device, allow or inform user
                                if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL
                                ) {
                                    Toast.makeText(
                                        activity,
                                        "Set up a screen lock or biometric in System Settings",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                onError()
                            }
                        }
                    },
                )
                return
            } catch (_: Throwable) {
                // Fall through to KeyguardManager below
            }
        }

        // API 26-28 fallback using system KeyguardManager device credential
        try {
            val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val intent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
            if (intent != null && fallbackIntentLauncher != null) {
                fallbackIntentLauncher(intent)
            } else if (km != null && !km.isDeviceSecure) {
                Toast.makeText(
                    activity,
                    "Set up a screen lock in System Settings to use App Lock",
                    Toast.LENGTH_SHORT,
                ).show()
                onError()
            } else {
                onError()
            }
        } catch (_: Throwable) {
            onError()
        }
    }
}
