package com.example.boardsathi

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import android.view.Gravity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var boardContainer: View
    private lateinit var recycler: RecyclerView
    private lateinit var btnChangeChapter: Button
    // 🔐 यहाँ पासवर्ड सेट करें (जिस फोल्डर का नाम नहीं लिखेंगे, वो बिना पासवर्ड खुलेगा)
    private val folderPasswords = mapOf(
        "math" to "bsmob",
        "chemistry" to "chembs"
    )

    // --- NEW: यहाँ आपके सारे फोल्डर्स के नाम हैं ---
    private val subjectFolders = listOf(
        "math", "physics", "chemistry", "biology",
        "history", "polity", "geography", "economics",
        "hindi", "urdu", "sanskrit"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. चीजों को जोड़ना
        webView = findViewById(R.id.webView)
        boardContainer = findViewById(R.id.boardContainer)
        recycler = findViewById(R.id.chapterListRecycler)
        btnChangeChapter = findViewById(R.id.btnChangeChapter)

        setupWebView()

        // 2. बटन दबाने पर लिस्ट वापस आएगी
        btnChangeChapter.setOnClickListener {
            toggleChapterList()
        }

        // 3. BACK BUTTON LOGIC (Same as before)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (boardContainer.visibility == View.VISIBLE) {
                    // अगर बोर्ड खुला है, तो लिस्ट पर वापस जाओ
                    toggleChapterList()
                } else {
                    // अगर लिस्ट पर हैं, तो ऐप बंद करो
                    isEnabled = false
                    finish()
                }
            }
        })

        // 4. ऐप खुलते ही लिस्ट दिखाओ
        loadChapters()
    }
    private fun setupWebView() {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = true
        webView.loadUrl("file:///android_asset/index.html")
        webView.webViewClient = WebViewClient()
        webView.setBackgroundColor(0xFF000000.toInt())
    }

    private fun loadChapters() {
        try {
            val allFilesList = mutableListOf<String>()

            for (folder in subjectFolders) {
                try {
                    val files = assets.list(folder)?.filter { it.endsWith(".json") }
                    files?.forEach { fileName ->
                        allFilesList.add("$folder/$fileName")
                    }
                } catch (e: Exception) {}
            }

            if (allFilesList.isEmpty()) {
                Toast.makeText(this, "No chapters found!", Toast.LENGTH_LONG).show()
            }

            recycler.layoutManager = LinearLayoutManager(this)
            recycler.adapter = object : RecyclerView.Adapter<FileViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
                    val v = android.view.LayoutInflater.from(parent.context).inflate(android.R.layout.simple_list_item_1, parent, false)
                    v.setBackgroundColor(0xFF222222.toInt())
                    return FileViewHolder(v)
                }

                override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
                    val fullPath = allFilesList[position]
                    val parts = fullPath.split("/")
                    val folderName = parts[0].uppercase(Locale.ROOT)
                    val fileName = parts[1].replace(".json", "")

                    val textView = holder.itemView.findViewById<TextView>(android.R.id.text1)
                    textView.text = "$folderName : $fileName"
                    textView.setTextColor(0xFFFFFFFF.toInt())
                    textView.textSize = 18f

                    holder.itemView.setOnClickListener {
                        // 👇 यहाँ बदलाव किया है: पासवर्ड चेक करो
                        checkPasswordAndOpen(fullPath)
                    }
                }

                override fun getItemCount() = allFilesList.size
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error loading chapters", Toast.LENGTH_SHORT).show()
        }
    }

    class FileViewHolder(v: View) : RecyclerView.ViewHolder(v)

    private fun toggleChapterList() {
        if (recycler.visibility == View.VISIBLE) {
            recycler.visibility = View.GONE
            boardContainer.visibility = View.VISIBLE
            btnChangeChapter.visibility = View.GONE
        } else {
            loadChapters() // रिफ्रेश लिस्ट
            recycler.visibility = View.VISIBLE
            boardContainer.visibility = View.GONE
            btnChangeChapter.visibility = View.VISIBLE
        }
    }

    // --- UPDATED: अब यह "Subject/File" फॉर्मेट को हैंडल करेगा ---
    private fun openChapter(fullPath: String) {
        try {
            // अब हम assets.open में सीधा fullPath (जैसे "math/chapter1.json") डाल रहे हैं
            val jsonContent = assets.open(fullPath).bufferedReader().use { it.readText() }

            // JSON को JavaScript के लिए साफ़ करना
            val escapedJson = jsonContent.replace("'", "\\'").replace("\n", " ").replace("\r", " ")

            recycler.visibility = View.GONE
            boardContainer.visibility = View.VISIBLE
            btnChangeChapter.visibility = View.GONE

            webView.evaluateJavascript("loadChapterData('$escapedJson')", null)
        } catch (e: Exception) {
            Toast.makeText(this, "Error reading: $fullPath", Toast.LENGTH_SHORT).show()
        }
    }
    // 🔐 पासवर्ड चेक करने वाला नया फंक्शन
    private fun checkPasswordAndOpen(fullPath: String) {
        val folderName = fullPath.split("/")[0] // फोल्डर का नाम निकालो (जैसे math)
        val requiredPass = folderPasswords[folderName] // पासवर्ड लिस्ट में ढूंढो

        if (requiredPass != null) {
            // अगर पासवर्ड है, तो बॉक्स दिखाओ
            val input = EditText(this)
            input.hint = "Enter Password"
            input.gravity = Gravity.CENTER
            input.setTextColor(0xFF000000.toInt())

            AlertDialog.Builder(this)
                .setTitle("🔒 Locked Folder")
                .setMessage("$folderName के लिए पासवर्ड डालें:")
                .setView(input)
                .setPositiveButton("Open") { _, _ ->
                    if (input.text.toString().trim() == requiredPass) {
                        openChapter(fullPath) // पासवर्ड सही है -> खोलो
                    } else {
                        Toast.makeText(this, "Wrong Password! ❌", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            // अगर पासवर्ड सेट नहीं है, तो सीधा खोलो
            openChapter(fullPath)
        }
    }
}