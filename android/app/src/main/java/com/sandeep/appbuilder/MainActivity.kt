package com.sandeep.appbuilder

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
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
        listOf("Home", "Chat", "Projects", "Settings").forEach { item ->
            val v = TextView(this).apply {
                text = item
                gravity = Gravity.CENTER
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(if (item == active) Color.WHITE else muted)
                setPadding(dp(8), dp(12), dp(8), dp(12))
                if (item == active) background = rounded(accent, 12)
                setOnClickListener {
                    when (item) {
                        "Home" -> showHome()
                        "Chat" -> showChat()
                        "Projects" -> showProjects()
                        else -> showSettings()
                    }
                }
            }
            nav.addView(v, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun showHome() {
        setPage("Build something great", "Your AI-powered workspace by Sandeep Developments.")
        val hero = card()
        hero.addView(text("SANDEEP APP BUILDER", 12f, accent, true))
        addSpace(8)
        hero.addView(text("Turn ideas into apps and websites.", 22f, Color.WHITE, true))
        addSpace(8)
        hero.addView(text("Describe your idea, organize your files, and manage your projects from one native Android workspace.", 14f, muted))
        addSpace(16)
        hero.addView(button("Start a conversation") { showChat() })
        content.addView(hero)
        addSpace(18)
        content.addView(text("WORKSPACE", 12f, muted, true))
        addSpace(10)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("AI CHAT" to "Create with AI", "PROJECTS" to "${projects.size} saved locally").forEach { pair ->
            val c = card()
            c.addView(text(pair.first, 11f, accent, true))
            addSpace(6)
            c.addView(text(pair.second, 16f, Color.WHITE, true))
            grid.addView(c, LinearLayout.LayoutParams(0, dp(100), 1f).apply { marginEnd = dp(8) })
        }
        content.addView(grid)
        addSpace(18)
        val note = card()
        note.addView(text("Native Android app", 16f, Color.WHITE, true))
        addSpace(6)
        note.addView(text("This app no longer loads the placeholder Workers URL. AI generation, cloud project execution, GitHub sync and live preview will be enabled as their secure backend services are connected.", 13f, muted))
        content.addView(note)
    }

    private fun showChat() {
        setPage("AI workspace", "Describe the app or website you want to build.")
        val info = card()
        info.addView(text("Sandeep AI Gateway", 16f, Color.WHITE, true))
        addSpace(7)
        info.addView(text("The native chat screen is ready. A secure authenticated mobile API is still required before messages can be sent. The gateway key will not be stored in this APK.", 13f, muted))
        content.addView(info)
        addSpace(16)
        val prompt = EditText(this).apply {
            hint = "Describe your app idea…"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            textSize = 15f
            minLines = 4
            gravity = Gravity.TOP
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(panel)
        }
        content.addView(prompt, LinearLayout.LayoutParams(-1, dp(130)))
        addSpace(10)
        content.addView(button("Connect AI service to send") {
            Toast.makeText(this, "Secure mobile AI API is not connected yet.", Toast.LENGTH_LONG).show()
        })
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
            hint = "New file name, e.g. index.html"
            setHintTextColor(muted)
            setTextColor(Color.WHITE)
            setSingleLine(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(panel)
        }
        content.addView(filename)
        addSpace(8)
        content.addView(button("Create file") {
            val name = filename.text.toString().trim()
            if (name.isBlank() || name.contains("/") || name.contains("\\\\") || name == "." || name == "..") {
                filename.error = "Enter a valid file name"
            } else {
                val target = File(folder, name)
                if (target.exists()) filename.error = "That file already exists"
                else { target.writeText(""); showWorkspace(project) }
            }
        })
        addSpace(8)
        content.addView(button("Add starter website") {
            val html = File(folder, "index.html")
            val css = File(folder, "style.css")
            val js = File(folder, "script.js")
            if (html.exists() || css.exists() || js.exists()) {
                Toast.makeText(this, "Starter files already exist; existing files were not changed.", Toast.LENGTH_LONG).show()
            } else {
                html.writeText("<!doctype html>\\n<html lang=\\"en\\">\\n<head>\\n  <meta charset=\\"utf-8\\">\\n  <meta name=\\"viewport\\" content=\\"width=device-width, initial-scale=1\\">\\n  <title>My Website</title>\\n  <link rel=\\"stylesheet\\" href=\\"style.css\\">\\n</head>\\n<body>\\n  <main><h1>Welcome</h1><p>Your new website starts here.</p><button id=\\"hello\\">Click me</button></main>\\n  <script src=\\"script.js\\"></script>\\n</body>\\n</html>")
                css.writeText("body { font-family: system-ui, sans-serif; margin: 0; padding: 3rem; background: #f4f4f8; color: #202033; } main { max-width: 42rem; margin: auto; } button { padding: .7rem 1rem; border: 0; border-radius: .6rem; background: #7357e8; color: white; }")
                js.writeText("document.querySelector('#hello')?.addEventListener('click', () => alert('Hello from your website!'));")
                showWorkspace(project)
            }
        })
        addSpace(8)
        content.addView(button("Preview website") { showPreview(project) })
        addSpace(8)
        content.addView(button("Export project ZIP") { exportProject(project) })
        addSpace(16)
        content.addView(text("PROJECT FILES", 12f, muted, true))
        addSpace(8)
        val files = folder.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
        if (files.isEmpty()) {
            content.addView(text("No files yet. Create your first file above.", 14f, muted))
        } else {
            files.forEach { file ->
                val item = card()
                item.addView(text(file.name, 16f, Color.WHITE, true))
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
        setPage("Settings", "App information and service status.")
        val c = card()
        c.addView(text("Sandeep App Builder", 18f, Color.WHITE, true))
        addSpace(8)
        c.addView(text("Version 1.1.0 • Native Android interface", 13f, muted))
        addSpace(16)
        c.addView(text("AI service: Not connected", 14f, Color.rgb(255, 190, 100), true))
        addSpace(8)
        c.addView(text("Project runtime: Not connected", 14f, muted))
        addSpace(8)
        c.addView(text("GitHub sync: Not connected", 14f, muted))
        addSpace(16)
        c.addView(text("No API key is embedded in this application. Connect services through a secured backend before enabling cloud features.", 13f, muted))
        content.addView(c)
    }
}
