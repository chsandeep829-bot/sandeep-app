package com.sandeep.appbuilder

import android.app.Activity
import android.app.AlertDialog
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
            if (name.isBlank() || name.contains("/") || name == "." || name == "..") {
                filename.error = "Enter a valid file name"
            } else {
                val target = File(folder, name)
                if (target.exists()) filename.error = "That file already exists"
                else { target.writeText(""); showWorkspace(project) }
            }
        })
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
