package com.sandeep.appbuilder

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.util.zip.ZipInputStream

class MainActivity : Activity() {
    private val bg = Color.rgb(12, 13, 18)
    private val panel = Color.rgb(25, 27, 36)
    private val accent = Color.rgb(139, 112, 255)
    private val muted = Color.rgb(160, 164, 180)
    private lateinit var content: LinearLayout
    private lateinit var nav: LinearLayout
    private val projects = mutableListOf<String>()
    private var activeProject: String? = null
    private var activeFile: File? = null
    private var pendingExport: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(18))
        }
        val scroll = ScrollView(this).apply { addView(content) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.rgb(19, 20, 27))
        }
        root.addView(nav, LinearLayout.LayoutParams(-1, dp(64)))
        setContentView(root)
        projects.addAll(getPreferences(Context.MODE_PRIVATE).getStringSet("projects", emptySet()) ?: emptySet())
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, radius: Int = 18): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun text(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun addSpace(height: Int) {
        content.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(panel)
    }

    private fun button(label: String, action: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = rounded(accent, 14)
            setOnClickListener { action() }
        }

    private fun heading(title: String, subtitle: String? = null) {
        content.addView(text(title, 27f, Color.WHITE, true))
        if (subtitle != null) {
            addSpace(5)
            content.addView(text(subtitle, 14f, muted))
        }
    }

    private fun setPage(title: String, subtitle: String? = null) {
        content.removeAllViews()
        heading(title, subtitle)
        addSpace(22)
        drawNav(title)
    }

    private fun drawNav(active: String) {
        nav.removeAllViews()
        listOf("Home", "Build", "Projects", "Settings").forEach { item ->
            val symbol = when (item) {
                "Home" -> "⌂"
                "Build" -> "✦"
                "Projects" -> "▦"
                else -> "⚙"
            }
            val v = TextView(this).apply {
                text = "$symbol\n$item"
                gravity = Gravity.CENTER
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setLineSpacing(dp(1).toFloat(), 1f)
                setTextColor(if (item == active) Color.WHITE else muted)
                setPadding(dp(7), dp(5), dp(7), dp(5))
                if (item == active) background = rounded(Color.rgb(65, 53, 105), 14)
                setOnClickListener {
                    when (item) {
                        "Home" -> showHome()
                        "Build" -> showChat()
                        "Projects" -> showProjects()
                        else -> showSettings()
                    }
                }
            }
            nav.addView(v, LinearLayout.LayoutParams(0, -1, 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        }
    }

    private fun showHome() {
        setPage("Home", "Your creative workspace, powered by Sandeep AI.")
        val connected = readGatewayKey() != null
        fun gap(parent: LinearLayout, height: Int) {
            parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
        }
        fun tile(icon: String, title: String, subtitle: String, action: () -> Unit): LinearLayout {
            val item = card().apply {
                background = rounded(Color.rgb(27, 29, 40), 18)
                setOnClickListener { action() }
                isClickable = true
                isFocusable = true
            }
            item.addView(text(icon, 22f, accent, true))
            gap(item, 9)
            item.addView(text(title, 14f, Color.WHITE, true))
            gap(item, 4)
            item.addView(text(subtitle, 11f, muted))
            return item
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher_foreground)
            background = rounded(Color.rgb(39, 34, 57), 15)
            setPadding(dp(5), dp(5), dp(5), dp(5))
            contentDescription = "Sandeep App Builder"
        }
        top.addView(logo, LinearLayout.LayoutParams(dp(46), dp(46)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
            addView(text("SANDEEP", 12f, Color.WHITE, true))
            addView(text("APP BUILDER", 11f, accent, true))
        }
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val status = text(if (connected) "● AI CONNECTED" else "● CONNECT AI", 10f,
            if (connected) Color.rgb(104, 220, 160) else Color.rgb(255, 190, 95), true)
        status.setPadding(dp(10), dp(8), dp(10), dp(8))
        status.background = rounded(Color.rgb(31, 34, 45), 30)
        status.setOnClickListener { if (!connected) showSettings() }
        top.addView(status)
        content.addView(top)

        gap(content, 28)
        content.addView(text("YOUR IDEAS.", 12f, accent, true))
        gap(content, 5)
        content.addView(text("Built with AI.", 31f, Color.WHITE, true))
        gap(content, 7)
        content.addView(text("Describe it. Let Sandeep AI create the first version.", 14f, muted))

        gap(content, 20)
        val composer = card().apply {
            background = rounded(Color.rgb(27, 29, 41), 22)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        composer.addView(text("✦  WHAT DO YOU WANT TO BUILD?", 11f, Color.WHITE, true))
        gap(composer, 12)
        val idea = EditText(this).apply {
            hint = "A modern portfolio, a shop, a business website…"
            setHintTextColor(Color.rgb(126, 131, 151))
            setTextColor(Color.WHITE)
            textSize = 15f
            minLines = 3
            maxLines = 5
            gravity = Gravity.TOP
            setPadding(dp(13), dp(13), dp(13), dp(13))
            background = rounded(Color.rgb(18, 20, 29), 14)
        }
        composer.addView(idea, LinearLayout.LayoutParams(-1, dp(112)))
        gap(composer, 12)
        composer.addView(button("✦  Build with Sandeep AI") {
            showAIGenerateDialog(idea.text.toString().trim())
        }, LinearLayout.LayoutParams(-1, -2))
        gap(composer, 8)
        composer.addView(text("Creates a local HTML, CSS and JavaScript project you can preview and edit.", 11f, muted))
        content.addView(composer)

        gap(content, 24)
        content.addView(text("START WITH A TEMPLATE", 12f, muted, true))
        gap(content, 10)
        val templates = listOf(
            "🌐  Business website" to "Create a professional business website with home, about, services and contact sections.",
            "✦  Personal portfolio" to "Create a polished personal portfolio with an introduction, skills, projects and contact section.",
            "🛍  Online storefront" to "Create a responsive storefront UI with product cards, categories, search and a shopping cart demo.",
            "📊  Admin dashboard" to "Create a modern responsive admin dashboard UI with summary cards, charts and a sidebar."
        )
        templates.forEach { (label, brief) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(Color.rgb(25, 27, 37), 15)
                isClickable = true
                isFocusable = true
                setOnClickListener { showAIGenerateDialog(brief) }
            }
            item.addView(text(label, 13f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
            item.addView(text("›", 22f, accent, true))
            content.addView(item)
            gap(content, 8)
        }

        gap(content, 16)
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        section.addView(text("YOUR WORKSPACE", 12f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        val viewAll = text("View all", 12f, accent, true)
        viewAll.setOnClickListener { showProjects() }
        section.addView(viewAll)
        content.addView(section)
        gap(content, 10)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        grid.addView(tile("✦", "AI builder", "Create a new project") { showChat() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(7) })
        grid.addView(tile("▦", "My projects", "${projects.size} saved locally") { showProjects() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(7) })
        content.addView(grid)

        if (projects.isNotEmpty()) {
            gap(content, 22)
            content.addView(text("RECENT PROJECTS", 12f, muted, true))
            gap(content, 10)
            projects.takeLast(3).asReversed().forEach { project ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(13), dp(12), dp(13), dp(12))
                    background = rounded(Color.rgb(25, 27, 37), 14)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { showWorkspace(project) }
                }
                row.addView(text("▣", 19f, accent, true))
                row.addView(text(project, 13f, Color.WHITE, true),
                    LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(11) })
                row.addView(text("›", 21f, muted, true))
                content.addView(row)
                gap(content, 7)
            }
        }
        gap(content, 18)
        val footer = text("Made for creators  •  Sandeep Developments", 11f, muted)
        footer.gravity = Gravity.CENTER
        content.addView(footer)
    }

    private fun showChat() {
        setPage("AI Builder", "Describe your idea, generate a project, then preview and edit it.")
        val connected = readGatewayKey() != null
        val status = card()
        status.orientation = LinearLayout.HORIZONTAL
        status.gravity = Gravity.CENTER_VERTICAL
        status.addView(text(if (connected) "●" else "●", 18f,
            if (connected) Color.rgb(104, 220, 160) else Color.rgb(255, 190, 95), true))
        val statusText = if (connected) "Sandeep AI Gateway connected" else "Connect Sandeep AI Gateway in Settings"
        status.addView(text(statusText, 13f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(9) })
        if (!connected) status.addView(button("Settings") { showSettings() })
        content.addView(status)
        addSpace(14)

        content.addView(text("What are we building today?", 23f, Color.WHITE, true))
        addSpace(5)
        content.addView(text("Create a complete website project or ask AI to improve an existing one.", 13f, muted))
        addSpace(14)

        val prompt = EditText(this).apply {
            hint = "Build a modern food delivery app UI with restaurant cards, search and cart…"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            textSize = 15f
            minLines = 4
            maxLines = 7
            gravity = Gravity.TOP
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(Color.rgb(18, 20, 29), 16)
        }
        content.addView(prompt, LinearLayout.LayoutParams(-1, dp(132)))
        addSpace(10)
        content.addView(button("✦  Generate a new project") {
            val brief = prompt.text.toString().trim()
            if (brief.length < 10) {
                prompt.error = "Describe what you want to build"
            } else {
                showAIGenerateDialog(brief)
            }
        }, LinearLayout.LayoutParams(-1, -2))
        addSpace(8)
        content.addView(text("AI generation creates editable project files on this device. No separate web app is opened.", 11f, muted))
        addSpace(18)

        content.addView(text("STARTER IDEAS", 12f, muted, true))
        addSpace(9)
        val templates = listOf(
            "🌐  Business website" to "Create a professional responsive business website with home, about, services, pricing and contact sections.",
            "📱  App dashboard" to "Create a responsive app dashboard UI with sidebar navigation, overview cards, charts and settings.",
            "🛍  Online store" to "Create a responsive online store UI with product search, categories, product cards and a working demo cart.",
            "✦  Portfolio" to "Create a polished personal portfolio with hero, skills, projects, experience and contact sections."
        )
        templates.forEach { (label, brief) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(Color.rgb(25, 27, 37), 15)
                isClickable = true
                isFocusable = true
                setOnClickListener { showAIGenerateDialog(brief) }
            }
            item.addView(text(label, 13f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
            item.addView(text("›", 22f, accent, true))
            content.addView(item)
            addSpace(8)
        }

        if (projects.isNotEmpty()) {
            addSpace(10)
            content.addView(text("CONTINUE A PROJECT", 12f, muted, true))
            addSpace(8)
            projects.takeLast(5).asReversed().forEach { project ->
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(13), dp(11), dp(13), dp(11))
                    background = rounded(panel, 14)
                }
                item.addView(text("▣  $project", 13f, Color.WHITE, true),
                    LinearLayout.LayoutParams(0, -2, 1f))
                item.addView(button("Open") { showWorkspace(project) })
                content.addView(item)
                addSpace(7)
            }
        }
        addSpace(8)
        content.addView(button("View all projects") { showProjects() })
    }

    private fun showAIProjectEditDialog(project: String) {
        if (readGatewayKey() == null) {
            Toast.makeText(this, "Connect Sandeep AI Gateway in Settings first.", Toast.LENGTH_LONG).show()
            return
        }
        val request = EditText(this).apply {
            hint = "Describe the changes you want, e.g. add a responsive contact section and improve the navigation…"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            minLines = 4
            gravity = Gravity.TOP
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(request, LinearLayout.LayoutParams(-1, dp(130)))
            addView(text("Sandeep AI reads the project's text files and applies returned file updates locally. It does not run shell commands or install packages.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Edit project with AI")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply changes", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val brief = request.text.toString().trim()
                        if (brief.length < 8) {
                            request.error = "Describe the changes"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        applyAIProjectEdit(project, brief)
                    }
                }
                dialog.show()
            }
    }

    private fun applyAIProjectEdit(project: String, brief: String) {
        val apiKey = readGatewayKey() ?: return
        val root = projectDirectory(project)
        val allowed = setOf("html", "css", "js", "json", "md", "txt", "svg", "xml", "yml", "yaml", "toml")
        val sourceFiles = root.walkTopDown().filter { file ->
            file.isFile && file.extension.lowercase() in allowed &&
                !file.relativeTo(root).invariantSeparatorsPath.split("/").any { it.startsWith(".") }
        }.toList()
        if (sourceFiles.isEmpty()) {
            Toast.makeText(this, "Create or generate some text source files first.", Toast.LENGTH_LONG).show()
            return
        }
        if (sourceFiles.size > 30 || sourceFiles.any { it.length() > 120L * 1024L } ||
            sourceFiles.sumOf { it.length() } > 700L * 1024L) {
            Toast.makeText(this, "AI editing is limited to 30 text files and 700 KB of project context.", Toast.LENGTH_LONG).show()
            return
        }
        val context = org.json.JSONArray()
        sourceFiles.forEach { file ->
            context.put(org.json.JSONObject()
                .put("path", file.relativeTo(root).invariantSeparatorsPath)
                .put("content", file.readText()))
        }
        val status = text("Sandeep AI is reviewing the project…", 13f, muted)
        val progress = ProgressBar(this)
        content.addView(status)
        content.addView(progress)
        Thread {
            var failure: String? = null
            var changed = 0
            try {
                val system = """You are Sandeep AI, a careful senior software developer. The user wants edits to an existing project. Review the supplied files and implement the requested changes. Return ONLY valid JSON in this exact shape: {"files":[{"path":"relative/path.ext","content":"complete replacement file contents"}]}. Include only files that need to be created or updated. Preserve unrelated existing behavior. Do not return markdown, explanations, shell commands, package installation instructions, binaries, secrets, ../ paths, absolute paths, or hidden files. Allowed extensions: html, css, js, json, md, txt, svg, xml, yml, yaml, toml. Limit to 30 files, 120 KB per file and 2 MB total. Ensure referenced local assets and file paths are consistent."""
                val prompt = "PROJECT FILES:\n$context\n\nUSER REQUEST:\n$brief"
                val result = gatewayCompletion(apiKey, system, prompt)
                if (result.first !in 200..299) throw IllegalStateException("Gateway request failed (HTTP ${result.first}): ${result.second}")
                val raw = result.second.trim()
                    .removePrefix("```json").removePrefix("```")
                    .removeSuffix("```").trim()
                val returned = org.json.JSONObject(raw).getJSONArray("files")
                require(returned.length() in 1..30) { "AI returned an invalid number of file changes." }
                var total = 0L
                val updates = mutableListOf<Pair<File, String>>()
                val seenPaths = mutableSetOf<String>()
                for (i in 0 until returned.length()) {
                    val item = returned.getJSONObject(i)
                    val relative = item.getString("path").replace('\\', '/')
                    val parts = relative.split("/")
                    val target = File(root, relative).canonicalFile
                    require(relative.isNotBlank() && !relative.startsWith("/") &&
                        parts.none { it.isBlank() || it == "." || it == ".." || it.startsWith(".") } &&
                        target.path.startsWith(root.canonicalPath + File.separator)) { "AI returned an unsafe file path." }
                    require(seenPaths.add(relative)) { "AI returned the same file path more than once." }
                    require(relative.substringAfterLast(".", "").lowercase() in allowed) { "AI returned an unsupported file type." }
                    val body = item.getString("content")
                    val bytes = body.toByteArray(Charsets.UTF_8).size
                    require(bytes <= 120 * 1024) { "An AI-generated file exceeded 120 KB." }
                    total += bytes
                    require(total <= 2L * 1024L * 1024L) { "AI changes exceeded 2 MB total." }
                    updates.add(target to body)
                }
                // Validate the complete AI response before touching any existing project file.
                updates.forEach { (target, body) ->
                    target.parentFile?.mkdirs()
                    target.writeText(body)
                    changed++
                }
            } catch (error: Exception) {
                failure = error.message ?: "AI editing failed"
            }
            runOnUiThread {
                progress.visibility = View.GONE
                status.text = failure ?: "Applied $changed AI file updates."
                if (failure == null) {
                    Toast.makeText(this, "AI updated $changed project files.", Toast.LENGTH_LONG).show()
                    showWorkspace(project)
                } else {
                    Toast.makeText(this, "AI edit failed: $failure", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun showAIGenerateDialog(initialBrief: String = "") {
        if (readGatewayKey() == null) {
            Toast.makeText(this, "Connect Sandeep AI Gateway in Settings first.", Toast.LENGTH_LONG).show()
            showSettings()
            return
        }
        val projectName = EditText(this).apply {
            hint = "Project name"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val requirements = EditText(this).apply {
            hint = "Describe the website, pages, sections, style and features…"
            if (initialBrief.isNotBlank()) setText(initialBrief)
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            minLines = 4
            gravity = Gravity.TOP
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(projectName)
            addView(requirements, LinearLayout.LayoutParams(-1, dp(120)).apply { topMargin = dp(10) })
            addView(text("Generates a static HTML/CSS/JavaScript website locally. It will not execute shell commands or install packages.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Generate website with AI")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Generate", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val name = projectName.text.toString().trim()
                        val brief = requirements.text.toString().trim()
                        if (name.isBlank()) {
                            projectName.error = "Enter a project name"
                            return@setOnClickListener
                        }
                        if (brief.length < 10) {
                            requirements.error = "Describe what you want to build"
                            return@setOnClickListener
                        }
                        if (projects.any { it.equals(name, ignoreCase = true) }) {
                            projectName.error = "A project with this name already exists"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        generateWebsiteProject(name, brief)
                    }
                }
                dialog.show()
            }
    }

    private fun generateWebsiteProject(project: String, brief: String) {
        val apiKey = readGatewayKey() ?: return
        val loading = ProgressBar(this)
        val status = text("Sandeep AI is creating your website files…", 13f, muted)
        content.addView(status)
        content.addView(loading)
        Thread {
            val system = """You are Sandeep AI, a senior frontend developer. Create a complete, polished, responsive static website using only HTML, CSS and browser JavaScript. The response MUST be one valid JSON object matching exactly {"files":[{"path":"index.html","content":"complete source code"}]}. Include complete index.html, style.css and script.js files. JSON string values must escape every quotation mark, backslash and line break correctly. Never omit HTML tag names or attributes; write complete source code. Do not truncate any file. Keep each file concise and below 20 KB. Keep paths relative; no ../, absolute paths, hidden files, package managers, shell commands, backend services, external API secrets or remote scripts. Use accessible semantic HTML, responsive CSS and working client-side interactions. Return JSON only, without markdown fences or explanations."""
            val result = gatewayCompletion(apiKey, system, brief, jsonObject = true)
            var created = false
            var message = result.second
            if (result.first in 200..299) {
                try {
                    val raw = result.second.trim()
                        .removePrefix("```json").removePrefix("```")
                        .removeSuffix("```").trim()
                    val parsed = org.json.JSONTokener(raw).nextValue()
                    require(parsed is org.json.JSONObject) { "AI response must be a JSON object. Please retry project generation." }
                    val files = parsed.getJSONArray("files")
                    require(files.length() in 1..30) { "AI must return between 1 and 30 files." }
                    val base = projectDirectory(project)
                    var total = 0L
                    val written = mutableListOf<File>()
                    for (i in 0 until files.length()) {
                        val item = files.getJSONObject(i)
                        val relative = item.getString("path").replace('\\', '/')
                        val parts = relative.split("/")
                        val target = File(base, relative).canonicalFile
                        require(relative.isNotBlank() && !relative.startsWith("/") && !relative.startsWith(".") &&
                            parts.none { it.isBlank() || it == "." || it == ".." } &&
                            target.path.startsWith(base.canonicalPath + File.separator)) { "AI returned an unsafe file path." }
                        require(relative.endsWith(".html") || relative.endsWith(".css") || relative.endsWith(".js") || relative.endsWith(".svg")) {
                            "Only HTML, CSS, JavaScript and SVG files are allowed in this generator."
                        }
                        val body = item.getString("content")
                        require(body.toByteArray(Charsets.UTF_8).size <= 120 * 1024) { "A generated file exceeded 120 KB." }
                        total += body.toByteArray(Charsets.UTF_8).size
                        require(total <= 2L * 1024L * 1024L) { "Generated project exceeded 2 MB." }
                        target.parentFile?.mkdirs()
                        target.writeText(body)
                        written.add(target)
                    }
                    require(written.any { it.name.equals("index.html", true) }) { "AI did not create index.html." }
                    projects.add(project)
                    getPreferences(Context.MODE_PRIVATE).edit().putStringSet("projects", projects.toSet()).apply()
                    created = true
                    message = "Created ${written.size} files."
                } catch (error: Exception) {
                    projectDirectory(project).deleteRecursively()
                    message = if (error is org.json.JSONException) {
                        "Could not create project: Sandeep AI returned incomplete or invalid JSON. Please tap Generate again; the project was not saved."
                    } else {
                        "Could not create project: " + (error.message ?: "Unknown error")
                    }
                }
            }
            runOnUiThread {
                status.text = message
                loading.visibility = View.GONE
                if (created) {
                    Toast.makeText(this, "AI website project created.", Toast.LENGTH_LONG).show()
                    showWorkspace(project)
                } else {
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun saveGatewayKey(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateEncryptionKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        getPreferences(Context.MODE_PRIVATE).edit()
            .putString("gateway_api_key_enc", Base64.encodeToString(packed, Base64.NO_WRAP))
            .apply()
    }

    private fun readGatewayKey(): String? {
        return try {
            val value = getPreferences(Context.MODE_PRIVATE).getString("gateway_api_key_enc", null) ?: return null
            val packed = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP))
            val ivSize = packed.int
            require(ivSize in 12..16)
            val iv = ByteArray(ivSize).also { packed.get(it) }
            val encrypted = ByteArray(packed.remaining()).also { packed.get(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateEncryptionKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun gatewayChat(apiKey: String, message: String): Pair<Int, String> =
        gatewayCompletion(apiKey, "You are Sandeep AI, a helpful coding and app-building assistant.", message)

    private fun gatewayCompletion(apiKey: String, system: String, message: String, jsonObject: Boolean = false): Pair<Int, String> {
        val connection = URL("https://sandeep-ai-gateway.fancy-sunset-3893.workers.dev/v1/chat/completions")
            .openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 90000
            connection.doOutput = true
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            val messages = org.json.JSONArray()
                .put(org.json.JSONObject().put("role", "system").put("content", system))
                .put(org.json.JSONObject().put("role", "user").put("content", message))
            val payload = org.json.JSONObject().put("model", "auto").put("stream", false).put("messages", messages)
            if (jsonObject) {
                payload.put("response_format", org.json.JSONObject().put("type", "json_object"))
            }
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code in 200..299) {
                val content = org.json.JSONObject(response).optJSONArray("choices")
                    ?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                    ?.takeIf { it.isNotBlank() } ?: "The Gateway returned an empty response."
                code to content
            } else {
                val detail = try { org.json.JSONObject(response).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                code to (detail?.takeIf { it.isNotBlank() } ?: "Gateway request failed.")
            }
        } catch (error: Exception) {
            -1 to (error.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private fun showProjects() {
        setPage("Your projects", "Projects saved on this device.")
        val name = EditText(this).apply {
            hint = "New project name"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        content.addView(name)
        addSpace(10)
        content.addView(button("Create project") {
            val value = name.text.toString().trim()
            if (value.isEmpty()) {
                name.error = "Enter a project name"
            } else if (projects.any { it.equals(value, ignoreCase = true) }) {
                name.error = "A project with this name already exists"
            } else {
                projects.add(value)
                getPreferences(Context.MODE_PRIVATE).edit().putStringSet("projects", projects.toSet()).apply()
                showProjects()
                Toast.makeText(this, "Project added on this device.", Toast.LENGTH_SHORT).show()
            }
        })
        addSpace(8)
        content.addView(button("Import project ZIP") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 7102)
        })
        addSpace(18)
        if (projects.isEmpty()) {
            content.addView(text("No projects yet. Create your first project above.", 14f, muted))
        } else {
            projects.forEachIndexed { index, project ->
                val c = card()
                c.addView(text(project, 16f, Color.WHITE, true))
                addSpace(8)
                c.addView(text("Local draft • Not synced", 12f, muted))
                addSpace(8)
                c.addView(button("Open workspace") { showWorkspace(project) })
                addSpace(8)
                c.addView(button("Remove project") {
                    AlertDialog.Builder(this)
                        .setTitle("Remove $project?")
                        .setMessage("This permanently deletes this project's local files from this device.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Remove") { _, _ ->
                            projectDirectory(project).deleteRecursively()
                            projects.remove(project)
                            getPreferences(Context.MODE_PRIVATE).edit().putStringSet("projects", projects.toSet()).apply()
                            showProjects()
                        }
                        .show()
                })
                content.addView(c)
                addSpace(10)
            }
        }
    }

    private fun projectDirectory(project: String): File {
        val safeName = project.replace(Regex("[^A-Za-z0-9._-]"), "_").take(60).ifBlank { "project" }
        return File(File(filesDir, "projects"), safeName).apply { mkdirs() }
    }

    private fun showWorkspace(project: String) {
        activeProject = project
        activeFile = null
        setPage(project, "Files stored privately on this device.")
        val folder = projectDirectory(project)
        val filename = EditText(this).apply {
            hint = "New file path, e.g. src/main.js"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        val workspaceTabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        workspaceTabs.addView(button("✦ Chat") { showChat() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(5) })
        workspaceTabs.addView(button("Preview") { showPreview(project) },
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(5); marginEnd = dp(5) })
        workspaceTabs.addView(button("Code") {
            val firstCode = folder.walkTopDown().filter { it.isFile }
                .sortedBy { it.relativeTo(folder).invariantSeparatorsPath }
                .firstOrNull { it.extension.lowercase() in setOf("html", "css", "js") }
            if (firstCode != null) openFile(project, firstCode)
            else Toast.makeText(this, "Create an HTML, CSS or JavaScript file first.", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(5) })
        content.addView(workspaceTabs)
        addSpace(12)
        content.addView(filename)
        addSpace(8)
        content.addView(button("Create file") {
            val name = filename.text.toString().trim()
            val relative = name.replace('\\', '/')
            val parts = relative.split("/")
            val target = File(folder, relative).canonicalFile
            val rootPath = folder.canonicalPath + File.separator
            if (relative.isBlank() || relative.startsWith("/") || parts.any { it.isBlank() || it == "." || it == ".." } || !target.path.startsWith(rootPath)) {
                filename.error = "Enter a safe relative path, e.g. src/main.js"
            } else if (target.exists()) {
                filename.error = "That file or folder already exists"
            } else {
                target.parentFile?.mkdirs()
                target.writeText("")
                showWorkspace(project)
            }
        })
        addSpace(8)
        content.addView(button("Choose starter template") { showTemplatePicker(project) })
        addSpace(8)
        if (readGatewayKey() != null) {
            content.addView(button("Ask AI to edit this project") { showAIProjectEditDialog(project) })
            addSpace(8)
        }
        content.addView(button("Preview website") { showPreview(project) })
        addSpace(8)
        content.addView(button("Export project ZIP") { exportProject(project) })
        addSpace(8)
        if (readGitHubToken() != null) {
            content.addView(button("Push project to GitHub") { pushProjectToGitHub(project) })
            addSpace(8)
        }
        if (readCloudflareToken() != null) {
            content.addView(button("Deploy static site to Cloudflare Pages") { showCloudflareDeployDialog(project) })
            addSpace(8)
        }
        addSpace(16)
        content.addView(text("PROJECT FILES", 12f, muted, true))
        addSpace(8)
        val files = folder.walkTopDown().filter { it.isFile }.sortedBy { it.relativeTo(folder).invariantSeparatorsPath }.toList()
        if (files.isEmpty()) {
            content.addView(text("No files yet. Create your first file above.", 14f, muted))
        } else {
            files.forEach { file ->
                val item = card()
                val relativePath = file.relativeTo(folder).invariantSeparatorsPath
                item.addView(text(relativePath, 16f, Color.WHITE, true))
                addSpace(5)
                item.addView(text("${file.length()} bytes", 12f, muted))
                addSpace(8)
                item.addView(button("Open and edit") { openFile(project, file) })
                content.addView(item)
                addSpace(8)
            }
        }
        addSpace(12)
        content.addView(button("Back to projects") { showProjects() })
    }

    private fun showTemplatePicker(project: String) {
        val choices = arrayOf("Personal portfolio", "Business landing page", "Product launch page")
        AlertDialog.Builder(this)
            .setTitle("Choose a starter template")
            .setItems(choices) { _, which -> createStarterTemplate(project, which) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createStarterTemplate(project: String, template: Int) {
        val folder = projectDirectory(project)
        val targets = listOf("index.html", "style.css", "script.js").map { File(folder, it) }
        if (targets.any { it.exists() }) {
            AlertDialog.Builder(this)
                .setTitle("Starter files already exist")
                .setMessage("To protect your work, the template will not overwrite index.html, style.css or script.js. Rename or remove those files first.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val templateData = when (template) {
            0 -> listOf("My Portfolio", "HELLO, I'M A CREATOR", "Ideas made real.", "A simple place to introduce yourself, show selected work and help people get in touch.", "Explore my work", "#101827", "#8B70FF")
            1 -> listOf("Your Business", "WELCOME", "A better way to get things done.", "Tell visitors what your business offers, who you help and how they can contact you.", "Contact us", "#10251F", "#31B88A")
            else -> listOf("Product Launch", "INTRODUCING", "Meet your next favourite tool.", "Explain the problem your product solves, highlight its benefits and invite visitors to learn more.", "Get started", "#21172D", "#D58CFF")
        }
        val title = templateData[0]
        val eyebrow = templateData[1]
        val headline = templateData[2]
        val description = templateData[3]
        val action = templateData[4]
        val background = templateData[5]
        val accentColor = templateData[6]

        val html = """<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="description" content="$description">
  <title>$title</title>
  <link rel="stylesheet" href="style.css">
</head>
<body>
  <header class="top"><a class="brand" href="#">$title</a><nav><a href="#about">About</a><a href="#contact">Contact</a></nav></header>
  <main>
    <section class="hero">
      <p class="eyebrow">$eyebrow</p>
      <h1>$headline</h1>
      <p class="intro">$description</p>
      <a class="cta" href="#contact">$action</a>
    </section>
    <section id="about" class="section"><h2>Made with purpose</h2><p>Replace this section with your story, services, project details or product features.</p></section>
    <section id="contact" class="section contact"><h2>Let's connect</h2><p>Add your email address and social links here.</p><a href="mailto:hello@example.com">hello@example.com</a></section>
  </main>
  <footer>© <span id="year"></span> $title. Built with Sandeep App Builder.</footer>
  <script src="script.js"></script>
</body>
</html>"""
        val css = """* { box-sizing: border-box; }
:root { color-scheme: dark; }
body { margin: 0; font-family: Inter, ui-sans-serif, system-ui, sans-serif; background: $background; color: #f7f5ff; line-height: 1.6; }
.top { max-width: 1080px; margin: auto; padding: 24px; display: flex; justify-content: space-between; align-items: center; }
.brand { color: white; font-weight: 800; text-decoration: none; }
nav { display: flex; gap: 22px; } nav a { color: #c7c4d5; text-decoration: none; }
main { max-width: 1080px; margin: auto; padding: 30px 24px; }
.hero { padding: 90px 0 100px; max-width: 760px; }
.eyebrow { color: $accentColor; font-size: 12px; font-weight: 800; letter-spacing: .16em; }
h1 { font-size: clamp(42px, 8vw, 76px); line-height: 1.05; letter-spacing: -.04em; margin: 16px 0; }
.intro { color: #c7c4d5; font-size: 18px; max-width: 620px; }
.cta { display: inline-block; margin-top: 22px; padding: 13px 20px; background: $accentColor; color: #111; border-radius: 12px; text-decoration: none; font-weight: 800; }
.section { border-top: 1px solid #ffffff20; padding: 48px 0; max-width: 700px; }
.section p, .section a { color: #c7c4d5; }
footer { border-top: 1px solid #ffffff20; padding: 24px; text-align: center; color: #aaa6bb; font-size: 13px; }
@media (max-width: 600px) { .top { padding: 18px; } nav { gap: 12px; } .hero { padding: 60px 0 72px; } }"""
        targets[0].writeText(html)
        targets[1].writeText(css)
        targets[2].writeText("document.querySelector('#year').textContent = new Date().getFullYear();")
        showWorkspace(project)
        Toast.makeText(this, "Starter template added. Edit the files to customize it.", Toast.LENGTH_LONG).show()
    }

    private fun folderPreviewBase(project: String): String =
        "file://" + projectDirectory(project).absolutePath.trimEnd('/') + "/"

    private fun showPreview(project: String) {
        val html = File(projectDirectory(project), "index.html")
        if (!html.exists()) {
            Toast.makeText(this, "Create index.html or add the starter website first.", Toast.LENGTH_LONG).show()
            return
        }
        setPage("Website preview", project)
        val web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.allowFileAccess = true
            webViewClient = WebViewClient()
            setBackgroundColor(Color.WHITE)
            loadDataWithBaseURL(
                folderPreviewBase(project),
                html.readText(),
                "text/html",
                "UTF-8",
                null
            )
        }
        content.addView(web, LinearLayout.LayoutParams(-1, dp(480)))
        addSpace(10)
        content.addView(button("Back to workspace") { showWorkspace(project) })
    }

    private fun exportProject(project: String) {
        val folder = projectDirectory(project)
        val files = folder.walkTopDown().filter { it.isFile }.toList()
        if (files.isEmpty()) {
            Toast.makeText(this, "There are no files to export.", Toast.LENGTH_SHORT).show()
            return
        }
        val zip = File(cacheDir, "sandeep-${project.replace(Regex("[^A-Za-z0-9_-]"), "_")}.zip")
        try {
            ZipOutputStream(zip.outputStream().buffered()).use { output ->
                files.forEach { file ->
                    val relative = file.relativeTo(folder).invariantSeparatorsPath
                    output.putNextEntry(ZipEntry(relative))
                    file.inputStream().use { input -> input.copyTo(output) }
                    output.closeEntry()
                }
            }
            pendingExport = zip
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/zip"
                putExtra(Intent.EXTRA_TITLE, zip.name)
            }
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 7101)
        } catch (error: Exception) {
            Toast.makeText(this, "Export failed: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Use the Activity Result API when modernizing this screen.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7101 && resultCode == RESULT_OK && data?.data != null) {
            try {
                val source = pendingExport ?: throw IllegalStateException("Export file not found")
                contentResolver.openOutputStream(data.data!!)?.use { output ->
                    source.inputStream().use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not open the selected destination")
                Toast.makeText(this, "Project ZIP exported.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(this, "Export failed: ${error.message}", Toast.LENGTH_LONG).show()
            } finally {
                pendingExport?.delete()
                pendingExport = null
            }
        } else if (requestCode == 7101) {
            pendingExport?.delete()
            pendingExport = null
        } else if (requestCode == 7102 && resultCode == RESULT_OK && data?.data != null) {
            importProjectZip(data.data!!)
        }
    }

    private fun importProjectZip(uri: Uri) {
        val suggested = "Imported project ${projects.size + 1}"
        val nameInput = EditText(this).apply {
            setText(suggested)
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        AlertDialog.Builder(this)
            .setTitle("Name imported project")
            .setView(nameInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Import") { _, _ ->
                val name = nameInput.text.toString().trim()
                if (name.isBlank() || name.contains("/") || name.contains("\\\\")) {
                    Toast.makeText(this, "Enter a valid project name.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                if (projects.any { it.equals(name, ignoreCase = true) }) {
                    Toast.makeText(this, "A project with this name already exists.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val root = projectDirectory(name).canonicalFile
                var imported = 0
                var totalBytes = 0L
                try {
                    contentResolver.openInputStream(uri)?.use { raw ->
                        ZipInputStream(raw).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                val target = File(root, entry.name).canonicalFile
                                if (target.path != root.path && !target.path.startsWith(root.path + File.separator)) {
                                    throw SecurityException("ZIP contains an unsafe file path")
                                }
                                if (entry.isDirectory) {
                                    target.mkdirs()
                                } else {
                                    imported++
                                    if (imported > 500) throw IllegalArgumentException("ZIP contains too many files")
                                    target.parentFile?.mkdirs()
                                    var entryBytes = 0L
                                    target.outputStream().buffered().use { output ->
                                        val buffer = ByteArray(8192)
                                        while (true) {
                                            val count = zip.read(buffer)
                                            if (count < 0) break
                                            entryBytes += count
                                            totalBytes += count
                                            if (entryBytes > 5L * 1024L * 1024L || totalBytes > 25L * 1024L * 1024L) {
                                                throw IllegalArgumentException("ZIP exceeds the 25 MB import limit")
                                            }
                                            output.write(buffer, 0, count)
                                        }
                                    }
                                }
                                zip.closeEntry()
                                entry = zip.nextEntry
                            }
                        }
                    } ?: throw IllegalStateException("Could not read selected ZIP")
                    projects.add(name)
                    getPreferences(Context.MODE_PRIVATE).edit().putStringSet("projects", projects.toSet()).apply()
                    showProjects()
                    Toast.makeText(this, "Imported $imported files.", Toast.LENGTH_LONG).show()
                } catch (error: Exception) {
                    root.deleteRecursively()
                    Toast.makeText(this, "Import failed: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun openFile(project: String, file: File) {
        activeFile = file
        setPage(file.name, "Editing ${project}/${file.name}")
        val editor = EditText(this).apply {
            setText(file.readText())
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            textSize = 14f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.TOP or Gravity.START
            minLines = 14
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(panel)
        }
        content.addView(editor, LinearLayout.LayoutParams(-1, dp(360)))
        addSpace(10)
        content.addView(button("Save file") {
            try {
                file.writeText(editor.text.toString())
                Toast.makeText(this, "Saved ${file.name}", Toast.LENGTH_SHORT).show()
            } catch (error: Exception) {
                Toast.makeText(this, "Could not save file: ${error.message}", Toast.LENGTH_LONG).show()
            }
        })
        addSpace(8)
        content.addView(button("Delete file") {
            AlertDialog.Builder(this)
                .setTitle("Delete ${file.name}?")
                .setMessage("This file will be permanently removed from this device.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    if (file.delete()) {
                        Toast.makeText(this, "File deleted", Toast.LENGTH_SHORT).show()
                        showWorkspace(project)
                    } else {
                        Toast.makeText(this, "Could not delete file", Toast.LENGTH_LONG).show()
                    }
                }
                .show()
        })
        addSpace(8)
        content.addView(button("Back to file list") { showWorkspace(project) })
    }
    private fun showSettings() {
        setPage("Settings", "App information and service connections.")
        val c = card()
        c.addView(text("Sandeep App Builder", 18f, Color.WHITE, true))
        addSpace(8)
        c.addView(text("Version 1.1.0 • Native Android interface", 13f, muted))
        addSpace(16)
        c.addView(text(if (readGatewayKey() == null) "AI service: Not connected" else "AI service: Gateway key saved securely", 14f, if (readGatewayKey() == null) Color.rgb(255, 190, 100) else Color.rgb(110, 210, 150), true))
        val gatewayEmail = getPreferences(Context.MODE_PRIVATE).getString("gateway_account_email", null)
        if (!gatewayEmail.isNullOrBlank()) {
            addSpace(5)
            c.addView(text("Gateway account: $gatewayEmail", 12f, muted))
        }
        addSpace(8)
        c.addView(button("Sign in / create Sandeep AI Gateway account") { showFirebaseGatewaySignInDialog() })
        addSpace(8)
        c.addView(button(if (readGatewayKey() == null) "Use an existing Gateway API key" else "Update Gateway API key manually") { showGatewayKeyDialog() })
        addSpace(8)
        if (readGatewayKey() != null) {
            c.addView(button("Disconnect Sandeep AI Gateway") {
                disconnectGatewayAccount()
            })
            addSpace(8)
        }
        c.addView(text("Cloudflare Pages: " + if (readCloudflareToken() == null) "Not connected" else "Connected securely", 14f, if (readCloudflareToken() == null) muted else Color.rgb(110, 210, 150), true))
        addSpace(8)
        c.addView(button(if (readCloudflareToken() == null) "Connect Cloudflare Pages" else "Update Cloudflare credentials") { showCloudflareConnectDialog() })
        addSpace(8)
        if (readCloudflareToken() != null) {
            c.addView(button("Disconnect Cloudflare") {
                getPreferences(Context.MODE_PRIVATE).edit().remove("cloudflare_token_enc").remove("cloudflare_account_id").apply()
                showSettings()
                Toast.makeText(this, "Cloudflare credentials removed from this device.", Toast.LENGTH_SHORT).show()
            })
            addSpace(8)
        }
        c.addView(text("Project runtime: Not connected. Cloudflare Pages deployment publishes static website files; it does not run Node.js build commands.", 13f, muted))
        addSpace(8)
        c.addView(text(if (readGitHubToken() == null) "GitHub: Not connected" else "GitHub: Token saved securely on this device", 14f, muted))
        addSpace(14)
        c.addView(text("GitHub access is encrypted with an Android Keystore key. The token is not written into project files or sent to Sandeep's server.", 13f, muted))
        addSpace(12)
        c.addView(button(if (readGitHubToken() == null) "Connect GitHub" else "Update GitHub token") { showGitHubConnectDialog() })
        addSpace(8)
        if (readGitHubToken() != null) {
            c.addView(button("View my GitHub repositories") { loadGitHubRepositories() })
            addSpace(8)
            c.addView(button("Create a GitHub repository") { showCreateRepositoryDialog() })
            addSpace(8)
            c.addView(button("Disconnect GitHub") {
                getPreferences(Context.MODE_PRIVATE).edit().remove("github_token_enc").apply()
                showSettings()
                Toast.makeText(this, "GitHub token removed from this device.", Toast.LENGTH_SHORT).show()
            })
        }
        content.addView(c)
    }

    private fun showCloudflareConnectDialog() {
        val account = EditText(this).apply {
            hint = "Cloudflare Account ID"
            setText(getPreferences(Context.MODE_PRIVATE).getString("cloudflare_account_id", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val token = EditText(this).apply {
            hint = "Cloudflare API token (Pages: Edit)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(account)
            addView(token, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            addView(text("Create a Cloudflare API token with Account → Cloudflare Pages → Edit. Credentials are encrypted locally. Never share the token in chat.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Connect Cloudflare Pages")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Verify and save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val accountId = account.text.toString().trim()
                        val apiToken = token.text.toString().trim()
                        if (!accountId.matches(Regex("[A-Fa-f0-9]{32}"))) {
                            account.error = "Enter the 32-character Account ID"
                            return@setOnClickListener
                        }
                        if (apiToken.length < 20) {
                            token.error = "Enter a valid API token"
                            return@setOnClickListener
                        }
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
                        Thread {
                            val result = cloudflareRequest(apiToken, "GET", "/accounts/$accountId/pages/projects?page=1&per_page=1")
                            runOnUiThread {
                                if (result.first in 200..299) {
                                    try {
                                        saveCloudflareToken(apiToken)
                                        getPreferences(Context.MODE_PRIVATE).edit().putString("cloudflare_account_id", accountId).apply()
                                        dialog.dismiss()
                                        showSettings()
                                        Toast.makeText(this, "Cloudflare account connected.", Toast.LENGTH_LONG).show()
                                    } catch (error: Exception) {
                                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                                        Toast.makeText(this, "Secure save failed: ${error.message}", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                                    Toast.makeText(this, "Cloudflare verification failed (HTTP ${result.first}). Check Account ID and Pages Edit permission.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }
                }
                dialog.show()
            }
    }

    private fun saveCloudflareToken(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateEncryptionKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        getPreferences(Context.MODE_PRIVATE).edit()
            .putString("cloudflare_token_enc", Base64.encodeToString(packed, Base64.NO_WRAP))
            .apply()
    }

    private fun readCloudflareToken(): String? {
        return try {
            val value = getPreferences(Context.MODE_PRIVATE).getString("cloudflare_token_enc", null) ?: return null
            val packed = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP))
            val ivSize = packed.int
            require(ivSize in 12..16)
            val iv = ByteArray(ivSize).also { packed.get(it) }
            val encrypted = ByteArray(packed.remaining()).also { packed.get(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateEncryptionKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun cloudflareRequest(
        token: String,
        method: String,
        path: String,
        body: ByteArray? = null,
        contentType: String = "application/json; charset=utf-8"
    ): Pair<Int, String> {
        val connection = URL("https://api.cloudflare.com/client/v4$path").openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 90000
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (error: Exception) {
            -1 to (error.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private fun showCloudflareDeployDialog(project: String) {
        val slug = EditText(this).apply {
            val suggestion = project.lowercase().replace(Regex("[^a-z0-9-]+"), "-").trim('-').take(55).ifBlank { "my-site" }
            setText(suggestion)
            hint = "Cloudflare Pages project name"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        AlertDialog.Builder(this)
            .setTitle("Deploy $project")
            .setMessage("This publishes the project's static website files to Cloudflare Pages. Use a lowercase project name with letters, numbers and hyphens.")
            .setView(slug)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Deploy", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val name = slug.text.toString().trim()
                        if (!name.matches(Regex("[a-z0-9][a-z0-9-]{0,62}"))) {
                            slug.error = "Use lowercase letters, numbers and hyphens"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        deployStaticProject(project, name)
                    }
                }
                dialog.show()
            }
    }

    private fun deployStaticProject(project: String, slug: String) {
        val token = readCloudflareToken() ?: return
        val accountId = getPreferences(Context.MODE_PRIVATE).getString("cloudflare_account_id", null) ?: return
        val root = projectDirectory(project)
        val files = root.walkTopDown().filter { file ->
            file.isFile && !file.relativeTo(root).invariantSeparatorsPath.split("/").any { it.startsWith(".") }
        }.toList()
        if (files.isEmpty() || files.none { it.name.equals("index.html", true) }) {
            Toast.makeText(this, "A static site needs an index.html file.", Toast.LENGTH_LONG).show()
            return
        }
        if (files.size > 100 || files.any { it.length() > 2L * 1024L * 1024L } || files.sumOf { it.length() } > 10L * 1024L * 1024L) {
            Toast.makeText(this, "Deployment limit: 100 files, 2 MB per file and 10 MB total.", Toast.LENGTH_LONG).show()
            return
        }
        val progress = ProgressBar(this)
        val status = text("Preparing Cloudflare Pages deployment…", 13f, muted)
        content.addView(status)
        content.addView(progress)
        Thread {
            var success = false
            var resultMessage = "Deployment failed."
            try {
                val basePath = "/accounts/$accountId/pages/projects/$slug"
                val existing = cloudflareRequest(token, "GET", basePath)
                if (existing.first == 404) {
                    val create = org.json.JSONObject().put("name", slug).put("production_branch", "main")
                    val created = cloudflareRequest(token, "POST", "/accounts/$accountId/pages/projects", create.toString().toByteArray())
                    require(created.first in 200..299) { cloudflareError(created.second, created.first) }
                } else {
                    require(existing.first in 200..299) { cloudflareError(existing.second, existing.first) }
                }

                val tokenResponse = cloudflareRequest(token, "GET", "$basePath/upload-token")
                require(tokenResponse.first in 200..299) { cloudflareError(tokenResponse.second, tokenResponse.first) }
                val uploadJwt = org.json.JSONObject(tokenResponse.second).getJSONObject("result").getString("jwt")

                data class DeployFile(val path: String, val bytes: ByteArray, val hash: String, val mime: String)
                val deployFiles = files.map { file ->
                    val relative = file.relativeTo(root).invariantSeparatorsPath
                    val bytes = file.readBytes()
                    val hash = java.security.MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
                    val mime = when (file.extension.lowercase()) {
                        "html" -> "text/html"
                        "css" -> "text/css"
                        "js" -> "application/javascript"
                        "json" -> "application/json"
                        "svg" -> "image/svg+xml"
                        "png" -> "image/png"
                        "jpg", "jpeg" -> "image/jpeg"
                        "webp" -> "image/webp"
                        "gif" -> "image/gif"
                        "ico" -> "image/x-icon"
                        "txt" -> "text/plain"
                        else -> "application/octet-stream"
                    }
                    DeployFile(relative, bytes, hash, mime)
                }
                val manifest = org.json.JSONObject()
                deployFiles.forEach { manifest.put(it.path, it.hash) }
                val hashes = org.json.JSONArray()
                deployFiles.forEach { hashes.put(it.hash) }

                val missingResponse = cloudflareRequest(
                    uploadJwt, "POST", "/pages/assets/check-missing",
                    org.json.JSONObject().put("hashes", hashes).toString().toByteArray()
                )
                require(missingResponse.first in 200..299) { cloudflareError(missingResponse.second, missingResponse.first) }
                val missing = org.json.JSONObject(missingResponse.second).optJSONArray("result") ?: org.json.JSONArray()
                val missingSet = (0 until missing.length()).map { missing.getString(it) }.toSet()

                val batch = org.json.JSONArray()
                deployFiles.filter { it.hash in missingSet }.forEach { item ->
                    batch.put(org.json.JSONObject()
                        .put("base64", true)
                        .put("key", item.hash)
                        .put("metadata", org.json.JSONObject().put("contentType", item.mime))
                        .put("value", Base64.encodeToString(item.bytes, Base64.NO_WRAP)))
                }
                if (batch.length() > 0) {
                    val uploaded = cloudflareRequest(uploadJwt, "POST", "/pages/assets/upload", batch.toString().toByteArray())
                    require(uploaded.first in 200..299) { cloudflareError(uploaded.second, uploaded.first) }
                }

                val upserted = cloudflareRequest(
                    uploadJwt, "POST", "/pages/assets/upsert-hashes",
                    org.json.JSONObject().put("hashes", hashes).toString().toByteArray()
                )
                require(upserted.first in 200..299) { cloudflareError(upserted.second, upserted.first) }

                val boundary = "----SandeepPages" + System.currentTimeMillis().toString()
                val multipart = java.io.ByteArrayOutputStream()
                val writer = multipart.writer(Charsets.UTF_8)
                writer.append("--$boundary\r\n")
                writer.append("Content-Disposition: form-data; name=\"manifest\"\r\n\r\n")
                writer.append(manifest.toString()).append("\r\n")
                writer.append("--$boundary\r\n")
                writer.append("Content-Disposition: form-data; name=\"branch\"\r\n\r\nmain\r\n")
                writer.append("--$boundary--\r\n")
                writer.flush()
                val deployed = cloudflareRequest(
                    token, "POST", "$basePath/deployments", multipart.toByteArray(),
                    "multipart/form-data; boundary=$boundary"
                )
                require(deployed.first in 200..299) { cloudflareError(deployed.second, deployed.first) }
                val result = org.json.JSONObject(deployed.second).optJSONObject("result")
                val url = result?.optString("url")?.takeIf { it.isNotBlank() }
                    ?: result?.optString("alias")?.takeIf { it.isNotBlank() }
                val deploymentUrl = url?.let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
                resultMessage = "Cloudflare Pages deployment created" + if (deploymentUrl != null) ": $deploymentUrl" else "."
                success = true
            } catch (error: Exception) {
                resultMessage = error.message ?: "Deployment failed."
            }
            runOnUiThread {
                progress.visibility = View.GONE
                status.text = resultMessage
                Toast.makeText(this, resultMessage, Toast.LENGTH_LONG).show()
                if (success) {
                    status.setOnClickListener {
                        val url = resultMessage.substringAfter(": ", "").trim()
                        if (url.startsWith("https://")) startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
            }
        }.start()
    }

    private fun cloudflareError(body: String, statusCode: Int): String {
        return try {
            val errors = org.json.JSONObject(body).optJSONArray("errors")
            val first = errors?.optJSONObject(0)?.optString("message")
            "Cloudflare API error (HTTP $statusCode): ${first?.takeIf { it.isNotBlank() } ?: "request rejected"}"
        } catch (_: Exception) {
            "Cloudflare API error (HTTP $statusCode)."
        }
    }

    // Firebase Web API key is a public client identifier, not a server secret.
    // Firebase ID tokens are verified by the Gateway before API keys are issued.
    private val firebaseWebApiKey = "AIzaSyDsAwUplm90XLCh-n60XXF1Dz37w8akcYU"

    private fun disconnectGatewayAccount() {
        val prefs = getPreferences(Context.MODE_PRIVATE)
        val refreshToken = readFirebaseRefreshToken()
        val keyId = prefs.getString("gateway_key_id", null)
        val progress = ProgressBar(this)
        content.addView(progress)
        Thread {
            var revoked = false
            try {
                if (!refreshToken.isNullOrBlank() && !keyId.isNullOrBlank()) {
                    val idToken = refreshFirebaseIdToken(refreshToken)
                    if (!idToken.isNullOrBlank()) {
                        val result = gatewayAccountRequest(idToken, "DELETE", "/api/keys/$keyId")
                        revoked = result.first in 200..299
                    }
                }
            } catch (_: Exception) { }
            prefs.edit()
                .remove("gateway_api_key_enc")
                .remove("firebase_refresh_token_enc")
                .remove("gateway_key_id")
                .remove("gateway_account_email")
                .remove("gateway_firebase_uid")
                .apply()
            runOnUiThread {
                progress.visibility = View.GONE
                showSettings()
                Toast.makeText(this, if (revoked) "Gateway API key revoked and account disconnected." else "Local Gateway credentials removed. If the API key was not revoked, revoke it from your Gateway dashboard.", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun refreshFirebaseIdToken(refreshToken: String): String? {
        val connection = URL("https://securetoken.googleapis.com/v1/token?key=$firebaseWebApiKey")
            .openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 20000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            val body = "grant_type=refresh_token&refresh_token=" +
                java.net.URLEncoder.encode(refreshToken, "UTF-8")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (connection.responseCode in 200..299) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                org.json.JSONObject(response).optString("id_token").takeIf { it.isNotBlank() }
            } else null
        } finally {
            connection.disconnect()
        }
    }

    private fun showFirebaseGatewaySignInDialog() {
        val email = EditText(this).apply {
            hint = "Email address"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val password = EditText(this).apply {
            hint = "Password"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(email)
            addView(password, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            addView(text("Sign in with your Gateway dashboard account, or create an account. Your password is used only for this sign-in request and is not saved. The app receives its own revocable Gateway API key.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Sandeep AI Gateway account")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Create account", null)
            .setPositiveButton("Sign in", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        authenticateGatewayAccount(email.text.toString().trim(), password.text.toString(), false, dialog)
                    }
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                        authenticateGatewayAccount(email.text.toString().trim(), password.text.toString(), true, dialog)
                    }
                }
                dialog.show()
            }
    }

    private fun authenticateGatewayAccount(email: String, password: String, createAccount: Boolean, dialog: AlertDialog) {
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter a valid email address.", Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "Password must contain at least 6 characters.", Toast.LENGTH_SHORT).show()
            return
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = false
        Thread {
            var failure: String? = null
            try {
                val endpoint = if (createAccount) "accounts:signUp" else "accounts:signInWithPassword"
                val authPayload = org.json.JSONObject()
                    .put("email", email)
                    .put("password", password)
                    .put("returnSecureToken", true)
                val authResponse = firebaseRequest(endpoint, authPayload.toString())
                if (authResponse.first !in 200..299) {
                    val detail = try {
                        org.json.JSONObject(authResponse.second).optJSONObject("error")?.optString("message")
                    } catch (_: Exception) { null }
                    throw IllegalStateException(firebaseAuthMessage(detail))
                }
                val authData = org.json.JSONObject(authResponse.second)
                val idToken = authData.getString("idToken")
                val refreshToken = authData.getString("refreshToken")
                val oldKeyId = getPreferences(Context.MODE_PRIVATE).getString("gateway_key_id", null)
                val keyPayload = org.json.JSONObject().put("name", "Sandeep App Builder Android")
                val keyResponse = gatewayAccountRequest(idToken, "POST", "/api/keys", keyPayload.toString())
                if (keyResponse.first !in 200..299) {
                    throw IllegalStateException("Signed in, but Gateway key creation failed (HTTP ${keyResponse.first}).")
                }
                val keyData = org.json.JSONObject(keyResponse.second)
                saveGatewayKey(keyData.getString("api_key"))
                getPreferences(Context.MODE_PRIVATE).edit()
                    .putString("gateway_key_id", keyData.optString("id"))
                    .apply()
                if (!oldKeyId.isNullOrBlank()) {
                    gatewayAccountRequest(idToken, "DELETE", "/api/keys/$oldKeyId")
                }
                saveFirebaseRefreshToken(refreshToken)
                getPreferences(Context.MODE_PRIVATE).edit()
                    .putString("gateway_account_email", email)
                    .putString("gateway_firebase_uid", authData.optString("localId"))
                    .apply()
            } catch (error: Exception) {
                failure = error.message ?: "Gateway sign-in failed."
            }
            runOnUiThread {
                if (failure == null) {
                    dialog.dismiss()
                    showSettings()
                    Toast.makeText(this, if (createAccount) "Gateway account created and connected." else "Gateway account connected.", Toast.LENGTH_LONG).show()
                } else {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).isEnabled = true
                    Toast.makeText(this, failure, Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun firebaseAuthMessage(message: String?): String {
        return when (message) {
            "EMAIL_EXISTS" -> "This email already has an account. Choose Sign in."
            "EMAIL_NOT_FOUND", "INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD" -> "Email or password is incorrect."
            "WEAK_PASSWORD : Password should be at least 6 characters" -> "Choose a password with at least 6 characters."
            "USER_DISABLED" -> "This account is disabled."
            "TOO_MANY_ATTEMPTS_TRY_LATER" -> "Too many attempts. Try again later."
            else -> message?.replace("_", " ") ?: "Firebase authentication failed."
        }
    }

    private fun firebaseRequest(endpoint: String, body: String): Pair<Int, String> {
        val connection = URL("https://identitytoolkit.googleapis.com/v1/$endpoint?key=$firebaseWebApiKey")
            .openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (error: Exception) {
            -1 to (error.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private fun gatewayAccountRequest(idToken: String, method: String, path: String, body: String? = null): Pair<Int, String> {
        val connection = URL("https://sandeep-ai-gateway.fancy-sunset-3893.workers.dev$path")
            .openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = method
            connection.connectTimeout = 20000
            connection.readTimeout = 30000
            connection.setRequestProperty("Authorization", "Bearer $idToken")
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (error: Exception) {
            -1 to (error.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private fun saveFirebaseRefreshToken(value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateEncryptionKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        getPreferences(Context.MODE_PRIVATE).edit()
            .putString("firebase_refresh_token_enc", Base64.encodeToString(packed, Base64.NO_WRAP))
            .apply()
    }

    private fun readFirebaseRefreshToken(): String? {
        return try {
            val value = getPreferences(Context.MODE_PRIVATE).getString("firebase_refresh_token_enc", null) ?: return null
            val packed = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP))
            val ivSize = packed.int
            require(ivSize in 12..16)
            val iv = ByteArray(ivSize).also { packed.get(it) }
            val encrypted = ByteArray(packed.remaining()).also { packed.get(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateEncryptionKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun showGatewayKeyDialog() {
        val keyInput = EditText(this).apply {
            hint = "Your personal Sandeep AI Gateway API key"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(keyInput)
            addView(text("Use your own API key from your Sandeep AI Gateway dashboard. It is encrypted with Android Keystore and sent only to your Gateway endpoint. Do not enter a shared server secret.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Connect Sandeep AI Gateway")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save key", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val key = keyInput.text.toString().trim()
                        if (key.length < 12) {
                            keyInput.error = "Enter a valid API key"
                            return@setOnClickListener
                        }
                        try {
                            saveGatewayKey(key)
                            dialog.dismiss()
                            showSettings()
                            Toast.makeText(this, "Gateway key encrypted and saved on this device.", Toast.LENGTH_LONG).show()
                        } catch (error: Exception) {
                            Toast.makeText(this, "Could not save key securely: ${error.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun getOrCreateEncryptionKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "sandeep_appbuilder_github_token"
        val existing = store.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun saveGitHubToken(token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateEncryptionKey())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val packed = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
            .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
        getPreferences(Context.MODE_PRIVATE).edit()
            .putString("github_token_enc", Base64.encodeToString(packed, Base64.NO_WRAP))
            .apply()
    }

    private fun readGitHubToken(): String? {
        return try {
            val value = getPreferences(Context.MODE_PRIVATE).getString("github_token_enc", null) ?: return null
            val packed = ByteBuffer.wrap(Base64.decode(value, Base64.NO_WRAP))
            val ivSize = packed.int
            require(ivSize in 12..16)
            val iv = ByteArray(ivSize).also { packed.get(it) }
            val encrypted = ByteArray(packed.remaining()).also { packed.get(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateEncryptionKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun importGitHubRepository(fullName: String, branch: String) {
        val token = readGitHubToken() ?: run {
            Toast.makeText(this, "Connect GitHub first.", Toast.LENGTH_LONG).show()
            return
        }
        val defaultName = fullName.substringAfter("/").replace(Regex("[^A-Za-z0-9._-]"), "-").take(55)
        val nameInput = EditText(this).apply {
            setText(defaultName)
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        AlertDialog.Builder(this)
            .setTitle("Import $fullName")
            .setMessage("Download the selected repository branch and copy its files into a new local project.")
            .setView(nameInput)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Import", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val projectName = nameInput.text.toString().trim()
                        if (projectName.isBlank() || projectName.contains("/") || projectName.contains("\\")) {
                            nameInput.error = "Enter a valid project name"
                            return@setOnClickListener
                        }
                        if (projects.any { it.equals(projectName, ignoreCase = true) }) {
                            nameInput.error = "A project with this name already exists"
                            return@setOnClickListener
                        }
                        dialog.dismiss()
                        val progress = ProgressBar(this)
                        content.addView(progress)
                        Thread {
                            var importedCount = 0
                            var totalBytes = 0L
                            var failure: String? = null
                            val root = projectDirectory(projectName).canonicalFile
                            try {
                                val encodedBranch = java.net.URLEncoder.encode(branch, "UTF-8").replace("+", "%20")
                                val url = URL("https://api.github.com/repos/$fullName/zipball/$encodedBranch")
                                val connection = url.openConnection() as HttpURLConnection
                                connection.instanceFollowRedirects = true
                                connection.connectTimeout = 20000
                                connection.readTimeout = 90000
                                connection.setRequestProperty("Authorization", "Bearer $token")
                                connection.setRequestProperty("Accept", "application/vnd.github+json")
                                connection.setRequestProperty("User-Agent", "Sandeep-App-Builder-Android")
                                try {
                                    val code = connection.responseCode
                                    if (code !in 200..299) {
                                        val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                                        throw IllegalStateException("GitHub download failed (HTTP $code): " +
                                            (try { org.json.JSONObject(detail).optString("message") } catch (_: Exception) { "check repository access" }))
                                    }
                                    connection.inputStream.use { raw ->
                                        ZipInputStream(raw).use { zip ->
                                            var entry = zip.nextEntry
                                            while (entry != null) {
                                                val rawPath = entry.name.replace('\\', '/')
                                                val parts = rawPath.split("/")
                                                val relative = if (parts.size > 1) parts.drop(1).joinToString("/") else ""
                                                if (relative.isNotBlank()) {
                                                    val target = File(root, relative).canonicalFile
                                                    if (!target.path.startsWith(root.path + File.separator)) {
                                                        throw SecurityException("Repository archive contains an unsafe path")
                                                    }
                                                    if (entry.isDirectory) {
                                                        target.mkdirs()
                                                    } else {
                                                        val pathParts = relative.split("/")
                                                        if (pathParts.any { part ->
                                                                part == ".git" || part == ".DS_Store" ||
                                                                    (part.startsWith(".env") && part !in setOf(".env.example", ".env.sample", ".env.template"))
                                                            } ||
                                                            !(relative.endsWith(".html", true) || relative.endsWith(".css", true) ||
                                                              relative.endsWith(".js", true) || relative.endsWith(".json", true) ||
                                                              relative.endsWith(".md", true) || relative.endsWith(".txt", true) ||
                                                              relative.endsWith(".svg", true) || relative.endsWith(".png", true) ||
                                                              relative.endsWith(".jpg", true) || relative.endsWith(".jpeg", true) ||
                                                              relative.endsWith(".webp", true) || relative.endsWith(".gif", true) ||
                                                              relative.endsWith(".ico", true) || relative.endsWith(".xml", true) ||
                                                              relative.endsWith(".yml", true) || relative.endsWith(".yaml", true) ||
                                                              relative.endsWith(".toml", true) || relative.endsWith(".gradle", true) ||
                                                              relative.endsWith(".properties", true) || relative.endsWith(".kt", true) ||
                                                              relative.endsWith(".java", true) || relative.endsWith(".py", true) ||
                                                              relative.endsWith(".sql", true) || relative.endsWith(".sh", true) ||
                                                              relative.endsWith(".c", true) || relative.endsWith(".h", true) ||
                                                              relative.endsWith(".cpp", true) || relative.endsWith(".go", true) ||
                                                              relative.endsWith(".rs", true) || relative.endsWith(".lock", true))) {
                                                            // Skip hidden files and unsupported/binary archive entries.
                                                        } else {
                                                            importedCount++
                                                            if (importedCount > 500) throw IllegalArgumentException("Repository has more than 500 importable files")
                                                            target.parentFile?.mkdirs()
                                                            var entryBytes = 0L
                                                            target.outputStream().buffered().use { output ->
                                                                val buffer = ByteArray(8192)
                                                                while (true) {
                                                                    val count = zip.read(buffer)
                                                                    if (count <= 0) break
                                                                    entryBytes += count
                                                                    totalBytes += count
                                                                    if (entryBytes > 5L * 1024L * 1024L || totalBytes > 25L * 1024L * 1024L) {
                                                                        throw IllegalArgumentException("Repository import limit is 5 MB per file and 25 MB total")
                                                                    }
                                                                    output.write(buffer, 0, count)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                zip.closeEntry()
                                                entry = zip.nextEntry
                                            }
                                        }
                                    }
                                } finally {
                                    connection.disconnect()
                                }
                                if (importedCount == 0) throw IllegalArgumentException("No supported source files were found")
                                projects.add(projectName)
                                getPreferences(Context.MODE_PRIVATE).edit().putStringSet("projects", projects.toSet()).apply()
                            } catch (error: Exception) {
                                root.deleteRecursively()
                                failure = error.message ?: "Import failed"
                            }
                            runOnUiThread {
                                progress.visibility = View.GONE
                                if (failure == null) {
                                    Toast.makeText(this, "Imported $importedCount files from $fullName.", Toast.LENGTH_LONG).show()
                                    showWorkspace(projectName)
                                } else {
                                    Toast.makeText(this, "GitHub import failed: $failure", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }
                }
                dialog.show()
            }
    }

    private fun showCreateRepositoryDialog() {
        if (readGitHubToken() == null) {
            Toast.makeText(this, "Connect GitHub first.", Toast.LENGTH_LONG).show()
            return
        }
        val name = EditText(this).apply {
            hint = "Repository name"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val description = EditText(this).apply {
            hint = "Description (optional)"
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(panel)
        }
        val privateRepo = CheckBox(this).apply {
            text = "Private repository"
            setTextColor(Color.WHITE)
            isChecked = true
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(name)
            addView(description, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            addView(privateRepo)
            addView(text("GitHub may require repository creation permission on your token.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Create GitHub repository")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val repoName = name.text.toString().trim()
                        if (!repoName.matches(Regex("[A-Za-z0-9._-]{1,100}"))) {
                            name.error = "Use letters, numbers, dots, hyphens or underscores"
                            return@setOnClickListener
                        }
                        val token = readGitHubToken() ?: return@setOnClickListener
                        val payload = org.json.JSONObject()
                            .put("name", repoName)
                            .put("description", description.text.toString().trim())
                            .put("private", privateRepo.isChecked)
                            .put("auto_init", true)
                        dialog.dismiss()
                        val progress = ProgressBar(this)
                        content.addView(progress)
                        Thread {
                            val result = githubRequest(token, "POST", "/user/repos", payload.toString())
                            runOnUiThread {
                                progress.visibility = View.GONE
                                if (result.first in 200..299) {
                                    val url = try { org.json.JSONObject(result.second).optString("html_url") } catch (_: Exception) { "" }
                                    Toast.makeText(this, "Repository created: ${url.ifBlank { repoName }}", Toast.LENGTH_LONG).show()
                                    loadGitHubRepositories()
                                } else {
                                    val detail = try { org.json.JSONObject(result.second).optString("message") } catch (_: Exception) { "" }
                                    Toast.makeText(this, "Repository creation failed (HTTP ${result.first}): ${detail.ifBlank { "check token permissions" }}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }
                }
                dialog.show()
            }
    }

    private fun showGitHubConnectDialog() {
        val tokenInput = EditText(this).apply {
            hint = "GitHub personal access token"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(tokenInput)
            addView(text("Use a fine-grained token with Metadata read and Contents read/write for the target repositories. Never share it in chat or screenshots.", 12f, muted))
        }
        AlertDialog.Builder(this)
            .setTitle("Connect GitHub")
            .setView(wrapper)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Verify and save", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val token = tokenInput.text.toString().trim()
                        if (token.isBlank()) {
                            tokenInput.error = "Enter a token"
                            return@setOnClickListener
                        }
                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
                        Thread {
                            val result = githubRequest(token, "GET", "/user")
                            runOnUiThread {
                                if (result.first in 200..299) {
                                    try {
                                        saveGitHubToken(token)
                                        dialog.dismiss()
                                        showSettings()
                                        Toast.makeText(this, "GitHub connected securely.", Toast.LENGTH_LONG).show()
                                    } catch (error: Exception) {
                                        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                                        Toast.makeText(this, "Secure storage failed: ${error.message}", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = true
                                    Toast.makeText(this, "GitHub verification failed (HTTP ${result.first}). Check token permissions.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }.start()
                    }
                }
                dialog.show()
            }
    }

    private fun githubRequest(token: String, method: String, path: String, body: String? = null): Pair<Int, String> {
        val connection = (URL("https://api.github.com$path").openConnection() as HttpURLConnection)
        return try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("User-Agent", "Sandeep-App-Builder-Android")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            code to body
        } catch (error: Exception) {
            -1 to (error.message ?: "Network error")
        } finally {
            connection.disconnect()
        }
    }

    private fun pushProjectToGitHub(project: String) {
        val token = readGitHubToken()
        if (token == null) {
            Toast.makeText(this, "Connect GitHub in Settings first.", Toast.LENGTH_LONG).show()
            return
        }
        val files = projectDirectory(project).walkTopDown().filter { it.isFile }.toList()
        if (files.isEmpty()) {
            Toast.makeText(this, "This project has no files to push.", Toast.LENGTH_SHORT).show()
            return
        }
        if (files.size > 50 || files.any { it.length() > 900L * 1024L } || files.sumOf { it.length() } > 8L * 1024L * 1024L) {
            Toast.makeText(this, "For safety, GitHub push is limited to 50 files and 8 MB total.", Toast.LENGTH_LONG).show()
            return
        }
        val loading = ProgressBar(this)
        content.addView(loading)
        Thread {
            val response = githubRequest(token, "GET", "/user/repos?sort=updated&per_page=50")
            runOnUiThread {
                loading.visibility = View.GONE
                if (response.first !in 200..299) {
                    Toast.makeText(this, "Could not load repositories (HTTP ${response.first}).", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                try {
                    val repos = org.json.JSONArray(response.second)
                    val names = Array(repos.length()) { index -> repos.getJSONObject(index).optString("full_name") }
                    if (names.isEmpty()) {
                        Toast.makeText(this, "No repositories available for this token.", Toast.LENGTH_LONG).show()
                        return@runOnUiThread
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Choose destination repository")
                        .setItems(names) { _, which ->
                            val selected = repos.getJSONObject(which)
                            val fullName = selected.optString("full_name")
                            val branch = selected.optString("default_branch", "main")
                            AlertDialog.Builder(this)
                                .setTitle("Push $project?")
                                .setMessage("Upload ${files.size} files to $fullName on branch $branch. Existing files with matching paths will be updated.")
                                .setNegativeButton("Cancel", null)
                                .setPositiveButton("Push") { _, _ ->
                                    pushProjectFiles(token, project, fullName, branch, files)
                                }
                                .show()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } catch (error: Exception) {
                    Toast.makeText(this, "Could not read repositories: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun pushProjectFiles(token: String, project: String, repository: String, branch: String, files: List<File>) {
        val progress = ProgressBar(this)
        content.addView(progress)
        Thread {
            var uploaded = 0
            var failure: String? = null
            for (file in files) {
                try {
                    val relative = file.relativeTo(projectDirectory(project)).invariantSeparatorsPath
                    val encodedPath = relative.split("/").joinToString("/") {
                        URLEncoder.encode(it, "UTF-8").replace("+", "%20")
                    }
                    val existing = githubRequest(
                        token,
                        "GET",
                        "/repos/$repository/contents/$encodedPath?ref=${URLEncoder.encode(branch, "UTF-8")}"
                    )
                    val existingSha = if (existing.first == 200) {
                        org.json.JSONObject(existing.second).optString("sha").takeIf { it.isNotBlank() }
                    } else if (existing.first == 404) {
                        null
                    } else {
                        throw IllegalStateException("Could not check $relative (HTTP ${existing.first})")
                    }
                    val payload = org.json.JSONObject()
                        .put("message", "Update $relative from Sandeep App Builder")
                        .put("content", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
                        .put("branch", branch)
                    if (existingSha != null) payload.put("sha", existingSha)
                    val result = githubRequest(
                        token,
                        "PUT",
                        "/repos/$repository/contents/$encodedPath",
                        payload.toString()
                    )
                    if (result.first !in 200..299) {
                        throw IllegalStateException("GitHub rejected $relative (HTTP ${result.first})")
                    }
                    uploaded++
                } catch (error: Exception) {
                    failure = error.message ?: "Upload failed"
                    break
                }
            }
            runOnUiThread {
                progress.visibility = View.GONE
                if (failure == null) {
                    Toast.makeText(this, "Uploaded $uploaded files to $repository.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Uploaded $uploaded of ${files.size}. $failure", Toast.LENGTH_LONG).show()
                }
                showWorkspace(project)
            }
        }.start()
    }

    private fun loadGitHubRepositories() {
        val token = readGitHubToken()
        if (token == null) {
            Toast.makeText(this, "Connect GitHub first.", Toast.LENGTH_SHORT).show()
            return
        }
        val loading = ProgressBar(this)
        content.addView(loading)
        Thread {
            val result = githubRequest(token, "GET", "/user/repos?sort=updated&per_page=50")
            runOnUiThread {
                loading.visibility = View.GONE
                if (result.first !in 200..299) {
                    Toast.makeText(this, "Could not load repositories (HTTP ${result.first}).", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                try {
                    val repos = org.json.JSONArray(result.second)
                    setPage("GitHub repositories", "Repositories linked to your GitHub account.")
                    if (repos.length() == 0) {
                        content.addView(text("No repositories found.", 14f, muted))
                    }
                    for (i in 0 until repos.length()) {
                        val repo = repos.getJSONObject(i)
                        val item = card()
                        item.addView(text(repo.optString("full_name"), 15f, Color.WHITE, true))
                        addSpace(5)
                        item.addView(text(if (repo.optBoolean("private")) "Private repository" else "Public repository", 12f, muted))
                        addSpace(8)
                        item.addView(button("Open on GitHub") {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo.optString("html_url"))))
                        })
                        addSpace(6)
                        item.addView(button("Import repository to this device") {
                            importGitHubRepository(
                                repo.optString("full_name"),
                                repo.optString("default_branch", "main")
                            )
                        })
                        content.addView(item)
                        addSpace(8)
                    }
                    content.addView(button("Back to settings") { showSettings() })
                } catch (error: Exception) {
                    Toast.makeText(this, "Invalid GitHub response: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
