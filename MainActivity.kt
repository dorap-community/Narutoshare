package com.narutoshare.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Color
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import android.content.ClipboardManager
import android.content.ClipData
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.NetworkInterface
import java.util.Collections

class MainActivity : Activity() {
    private var server: ShareServer? = null
    private lateinit var address: TextView
    private lateinit var qr: ImageView
    private lateinit var status: TextView
    private lateinit var joinInput: EditText
    private val port = 8765

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 26)
            setBackgroundColor(Color.rgb(23, 25, 35))
        }
        scroll.addView(layout)

        val logo = TextView(this).apply {
            text = "🍥"
            textSize = 54f
            gravity = Gravity.CENTER
        }
        layout.addView(logo)
        layout.addView(label("NARUTO SHARE", 28f, Color.rgb(255, 133, 49), true, Gravity.CENTER))
        layout.addView(label("NINJA SPEED • PHONE ↔ PHONE ↔ PC", 12f, Color.LTGRAY, true, Gravity.CENTER))
        layout.addView(space(22))

        status = label("● NOT SHARING", 15f, Color.rgb(255, 203, 120), true, Gravity.CENTER)
        layout.addView(status)
        layout.addView(space(12))

        val start = button("⚡ START SHARING")
        start.setOnClickListener { startSharing() }
        layout.addView(start)
        val stop = button("STOP SHARING").apply {
            setBackgroundColor(Color.rgb(64, 70, 86))
            setOnClickListener { stopSharing() }
        }
        layout.addView(stop)

        address = label("Start sharing to get your connection address.", 15f, Color.WHITE, true, Gravity.CENTER)
        address.setPadding(0, 18, 0, 10)
        layout.addView(address)
        qr = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.WHITE)
            visibility = View.GONE
        }
        val qrHolder = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(35, 10, 35, 10)
            addView(qr, LinearLayout.LayoutParams(250, 250))
        }
        layout.addView(qrHolder)

        val copy = button("COPY SHARE LINK").apply {
            setBackgroundColor(Color.rgb(64, 70, 86))
            setOnClickListener {
                val text = address.text.toString().substringAfter("http", "")
                val link = "http$text"
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Naruto Share link", link))
                Toast.makeText(this@MainActivity, "Share link copied", Toast.LENGTH_SHORT).show()
            }
        }
        layout.addView(copy)

        layout.addView(space(26))
        layout.addView(label("JOIN ANOTHER DEVICE", 17f, Color.rgb(255, 203, 120), true, Gravity.START))
        layout.addView(label("Connect to the same Wi-Fi / hotspot as the host, then enter its address.", 12f, Color.LTGRAY, false, Gravity.START))
        joinInput = EditText(this).apply {
            hint = "Example: http://192.168.43.1:8765"
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
        }
        layout.addView(joinInput)
        layout.addView(button("OPEN SHARE PAGE").apply {
            setOnClickListener {
                var url = joinInput.text.toString().trim()
                if (url.isBlank()) {
                    Toast.makeText(this@MainActivity, "Enter the host address", Toast.LENGTH_SHORT).show()
                } else {
                    if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://$url"
                    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    catch (_: Exception) { Toast.makeText(this@MainActivity, "Cannot open address", Toast.LENGTH_SHORT).show() }
                }
            }
        })
        layout.addView(space(18))
        layout.addView(label("HOW IT WORKS", 17f, Color.rgb(255, 203, 120), true, Gravity.START))
        layout.addView(label(
            "1. Connect both devices to the same Wi-Fi or phone hotspot.\\n" +
            "2. Tap START SHARING on one device.\\n" +
            "3. Scan the QR code or open the shown link on the other phone / PC.\\n" +
            "4. Choose files to upload. Download shared files from the page.\\n\\n" +
            "Either phone can host a session, so transfers work in both directions by switching the host.",
            13f, Color.LTGRAY, false, Gravity.START
        ))
        layout.addView(space(18))
        layout.addView(label("Keep Naruto Share open while sharing. Use a trusted private Wi-Fi network.", 11f, Color.GRAY, false, Gravity.CENTER))
        setContentView(scroll)
    }

    private fun startSharing() {
        try {
            if (server != null) stopSharing()
            val s = ShareServer(this, port)
            s.start()
            server = s
            val ip = wifiIpAddress()
            if (ip == null) {
                status.text = "● SERVER STARTED — NO WI-FI IP FOUND"
                address.text = "Connect to Wi-Fi / hotspot, then restart sharing."
                qr.visibility = View.GONE
            } else {
                val url = "http://$ip:$port"
                status.text = "● SHARING ACTIVE"
                address.text = url
                qr.setImageBitmap(makeQr(url))
                qr.visibility = View.VISIBLE
                Toast.makeText(this, "Share page is ready", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            status.text = "● COULD NOT START"
            Toast.makeText(this, e.message ?: "Server error", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopSharing() {
        try { server?.stop() } catch (_: Exception) {}
        server = null
        status.text = "● NOT SHARING"
        address.text = "Start sharing to get your connection address."
        qr.visibility = View.GONE
    }

    private fun wifiIpAddress(): String? {
        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            for (intf in interfaces) {
                for (addr in Collections.list(intf.inetAddresses)) {
                    if (!addr.isLoopbackAddress && addr.hostAddress?.contains(':') == false) {
                        val ip = addr.hostAddress
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) return ip
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun makeQr(value: String): Bitmap {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, 420, 420)
        val bitmap = Bitmap.createBitmap(420, 420, Bitmap.Config.RGB_565)
        for (x in 0 until 420) for (y in 0 until 420) {
            bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
        }
        return bitmap
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean, gravity: Int) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            this.gravity = gravity
            setPadding(0, 5, 0, 5)
        }

    private fun button(text: String) = Button(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.rgb(242, 105, 35))
        isAllCaps = false
        setPadding(10, 7, 10, 7)
    }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, height)
    }

    override fun onDestroy() {
        stopSharing()
        super.onDestroy()
    }
}
