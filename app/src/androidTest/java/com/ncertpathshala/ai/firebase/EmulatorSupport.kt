package com.ncertpathshala.ai.firebase

import androidx.test.platform.app.InstrumentationRegistry
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import org.junit.Assume.assumeTrue

/*
 * Connects to the Firebase emulators on the host computer with a "demo-" project,
 * which can never reach a real project. No credentials are involved.
 */

const val PROJECT_ID = "demo-pathshala"
const val PASSWORD = "correct-horse-battery"
private const val HOST = "10.0.2.2"
private const val AUTH_PORT = 9099
private const val FIRESTORE_PORT = 8080

private val arguments get() = InstrumentationRegistry.getArguments()

fun argument(name: String): String? = arguments.getString(name)

/** These tests are skipped unless the run says that the emulators are up. */
fun assumeEmulators() = assumeTrue(
    "Needs the Firebase emulators (-e firebaseEmulator true)",
    argument("firebaseEmulator") == "true",
)

class EmulatorClient(val auth: FirebaseAuth, val firestore: FirebaseFirestore)

private val clients = mutableMapOf<String, EmulatorClient>()

/** A separate named Firebase app, so the app under test is not touched. */
@Synchronized
fun emulatorClient(name: String): EmulatorClient = clients.getOrPut(name) {
    val options = FirebaseOptions.Builder()
        .setProjectId(PROJECT_ID)
        .setApplicationId("1:123456789012:android:0123456789abcdef")
        .setApiKey("fake-api-key")
        .build()
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val app = FirebaseApp.initializeApp(context, options, name)
    val auth = FirebaseAuth.getInstance(app).apply { useEmulator(HOST, AUTH_PORT) }
    val firestore = FirebaseFirestore.getInstance(app).apply { useEmulator(HOST, FIRESTORE_PORT) }
    EmulatorClient(auth, firestore)
}

fun newEmail() = "student-${UUID.randomUUID()}@example.com"

/** The emulator keeps the emails it would have sent, including reset links. */
fun emulatorOutOfBandCodes(): String {
    val url = URL("http://$HOST:$AUTH_PORT/emulator/v1/projects/$PROJECT_ID/oobCodes")
    val connection = url.openConnection() as HttpURLConnection
    return try {
        connection.inputStream.bufferedReader().readText()
    } finally {
        connection.disconnect()
    }
}
