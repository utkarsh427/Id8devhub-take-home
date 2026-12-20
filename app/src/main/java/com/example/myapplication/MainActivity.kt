package com.example.myapplication

import android.os.Bundle
import android.database.sqlite.SQLiteException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.myapplication.sync.SyncScheduler
import com.example.myapplication.visit.PersistentVisitRepository
import com.example.myapplication.visit.Visit
import com.example.myapplication.visit.SyncStatus
import com.example.myapplication.visit.VisitViewModel
import java.text.DateFormat
import java.util.Date
import com.google.android.material.color.MaterialColors

/** Hosts the daily visit list and entry form. The open form is restored alongside Android’s saved view state. */
class MainActivity : AppCompatActivity() {
    private val repository by lazy { PersistentVisitRepository.get(applicationContext) }
    private lateinit var viewModel: VisitViewModel
    private lateinit var visitsScreen: LinearLayout
    private lateinit var formScreen: ScrollView
    private lateinit var visitsContainer: LinearLayout
    private lateinit var shopNameInput: EditText
    private lateinit var outcomeInput: Spinner
    private lateinit var noteInput: EditText
    private lateinit var formError: TextView
    private val dateChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = viewModel.refresh()
    }
    private val formBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = showVisits()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        viewModel = ViewModelProvider(
            this,
            VisitViewModelFactory(repository, SyncScheduler(applicationContext)),
        )[VisitViewModel::class.java]
        bindViews()
        bindForm()
        onBackPressedDispatcher.addCallback(this, formBack)
        if (savedInstanceState?.getBoolean("editingVisit") == true) showForm()
        viewModel.visits.observe(this, ::renderVisits)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("editingVisit", formBack.isEnabled)
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(this, dateChanges, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        viewModel.refresh()
    }

    override fun onPause() {
        unregisterReceiver(dateChanges)
        super.onPause()
    }

    private fun bindViews() {
        visitsScreen = findViewById(R.id.visitsScreen)
        formScreen = findViewById(R.id.formScreen)
        visitsContainer = findViewById(R.id.visitsContainer)
        shopNameInput = findViewById(R.id.shopNameInput)
        outcomeInput = findViewById(R.id.outcomeInput)
        noteInput = findViewById(R.id.noteInput)
        formError = findViewById(R.id.formError)
    }

    private fun bindForm() {
        outcomeInput.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Successful", "Needs follow-up", "No sale"),
        )
        findViewById<Button>(R.id.addVisitButton).setOnClickListener { showForm() }
        findViewById<Button>(R.id.cancelVisitButton).setOnClickListener { showVisits() }
        findViewById<Button>(R.id.saveVisitButton).setOnClickListener { saveVisit() }
    }

    /** Keeps the draft visible if validation or local persistence fails. */
    private fun saveVisit() {
        val shopName = shopNameInput.text.toString().trim()
        if (shopName.isEmpty()) {
            formError.text = "Enter a shop name"
            formError.visibility = View.VISIBLE
            return
        }
        val save = findViewById<Button>(R.id.saveVisitButton)
        val cancel = findViewById<Button>(R.id.cancelVisitButton)
        save.isEnabled = false
        cancel.isEnabled = false
        lifecycleScope.launch {
            try {
                viewModel.logVisit(shopName, outcomeInput.selectedItem.toString(), noteInput.text.toString())
                showVisits()
            } catch (error: SQLiteException) {
                formError.text = "Couldn't save this visit. Check available storage and try again."
                formError.visibility = View.VISIBLE
            } finally {
                save.isEnabled = true
                cancel.isEnabled = true
            }
        }
    }

    private fun renderVisits(visits: List<Visit>) {
        visitsContainer.removeAllViews()
        if (visits.isEmpty()) {
            visitsContainer.addView(TextView(this).apply {
                text = "No visits logged today"
                textSize = 16f
                setTextColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant))
            })
            return
        }
        visits.forEach { visit ->
            val card = TextView(this).apply {
                text = "${visit.shopName}\n${visit.outcome} · ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(visit.createdAt))}" +
                    "\nSync: ${visit.syncStatus.name.lowercase().replace('_', ' ')}" +
                    if (visit.note.isBlank()) "" else "\n${visit.note}"
                textSize = 16f
                setTextColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface))
                setPadding(16, 16, 16, 16)
                setBackgroundColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceVariant))
            }
            visitsContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = 12
            })
            if (visit.syncStatus == SyncStatus.FAILED) {
                visitsContainer.addView(Button(this).apply {
                    text = "Retry sync"
                    contentDescription = "Retry sync for ${visit.shopName}"
                    setOnClickListener { lifecycleScope.launch { viewModel.retryVisit(visit.id) } }
                })
            }
        }
    }

    private fun showForm() {
        formBack.isEnabled = true
        visitsScreen.visibility = View.GONE
        formScreen.visibility = View.VISIBLE
    }

    private fun showVisits() {
        formBack.isEnabled = false
        shopNameInput.text.clear()
        noteInput.text.clear()
        outcomeInput.setSelection(0)
        formError.visibility = View.GONE
        formScreen.visibility = View.GONE
        visitsScreen.visibility = View.VISIBLE
    }
}

/** Supplies the shared visit store and background scheduler to the activity-scoped ViewModel. */
private class VisitViewModelFactory(
    private val repository: PersistentVisitRepository,
    private val syncScheduler: SyncScheduler,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return VisitViewModel(repository, syncScheduler) as T
    }
}
