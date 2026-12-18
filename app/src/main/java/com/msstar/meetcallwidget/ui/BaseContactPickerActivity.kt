package com.msstar.meetcallwidget.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.CallType
import com.msstar.meetcallwidget.data.ContactItem
import com.msstar.meetcallwidget.data.ContactsRepository
import com.msstar.meetcallwidget.data.WidgetConfig
import com.msstar.meetcallwidget.databinding.ActivityContactPickerBinding
import com.msstar.meetcallwidget.meet.MeetCallLauncher
import kotlinx.coroutines.launch

abstract class BaseContactPickerActivity : AppCompatActivity() {

    protected lateinit var binding: ActivityContactPickerBinding
    private lateinit var adapter: ContactAdapter

    private var allContacts: List<ContactItem> = emptyList()
    protected var selectedDefaultCallType: CallType = CallType.VIDEO
    private var filterMeetOnly: Boolean = false
    private var currentQuery: String = ""
    private var permissionRequestedOnce: Boolean = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showContactsContent()
            loadContacts()
        } else {
            showPermissionState()
        }
    }

    @get:StringRes
    protected abstract val screenTitleRes: Int

    @get:StringRes
    protected abstract val screenSubtitleRes: Int

    @get:StringRes
    protected abstract val confirmButtonRes: Int

    protected abstract fun onWidgetConfigConfirmed(config: WidgetConfig)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvTitle.setText(screenTitleRes)
        binding.tvSubtitle.setText(screenSubtitleRes)

        adapter = ContactAdapter { contact ->
            ContactBottomSheet.show(
                context = this,
                contact = contact,
                initialCallType = selectedDefaultCallType,
                confirmButtonTextRes = confirmButtonRes,
                onConfirm = ::onWidgetConfigConfirmed
            )
        }

        binding.rvContacts.layoutManager = LinearLayoutManager(this)
        binding.rvContacts.adapter = adapter

        binding.toggleCallType.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                selectedDefaultCallType = if (checkedId == R.id.btn_type_audio) {
                    CallType.AUDIO
                } else {
                    CallType.VIDEO
                }
            }
        }

        binding.etSearch.doAfterTextChanged { editable ->
            currentQuery = editable?.toString().orEmpty().trim()
            applyFilter()
        }

        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            filterMeetOnly = checkedIds.contains(R.id.chip_meet_only)
            applyFilter()
        }

        binding.btnGrantPermission.setOnClickListener {
            if (permissionRequestedOnce && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
                openAppSettings()
            } else {
                permissionRequestedOnce = true
                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateMeetInstalledBanner()
        checkPermissionAndLoad()
    }

    protected fun setInitialCallType(callType: CallType) {
        selectedDefaultCallType = callType
        binding.toggleCallType.check(
            if (callType == CallType.AUDIO) R.id.btn_type_audio else R.id.btn_type_video
        )
    }

    private fun updateMeetInstalledBanner() {
        val installed = MeetCallLauncher.isGoogleMeetInstalled(this)
        binding.cardMeetWarning.visibility = if (installed) View.GONE else View.VISIBLE
    }

    private fun checkPermissionAndLoad() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            showContactsContent()
            if (allContacts.isEmpty()) {
                loadContacts()
            }
        } else {
            showPermissionState()
            if (!permissionRequestedOnce) {
                permissionRequestedOnce = true
                permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }
    }

    private fun showPermissionState() {
        binding.layoutPermission.visibility = View.VISIBLE
        binding.rvContacts.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE
        binding.progressLoading.visibility = View.GONE

        val permanentlyDenied = permissionRequestedOnce &&
            !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)
        binding.btnGrantPermission.setText(
            if (permanentlyDenied) R.string.permission_settings_button else R.string.permission_grant_button
        )
    }

    private fun showContactsContent() {
        binding.layoutPermission.visibility = View.GONE
        binding.rvContacts.visibility = View.VISIBLE
    }

    private fun loadContacts() {
        binding.progressLoading.visibility = View.VISIBLE
        binding.tvEmpty.visibility = View.GONE

        lifecycleScope.launch {
            allContacts = ContactsRepository.loadContacts(this@BaseContactPickerActivity)
            binding.progressLoading.visibility = View.GONE
            applyFilter()
        }
    }

    private fun applyFilter() {
        val queryLower = currentQuery.lowercase()
        val filtered = allContacts.filter { contact ->
            if (filterMeetOnly && !contact.hasMeetData) return@filter false
            if (queryLower.isEmpty()) return@filter true

            contact.displayName.lowercase().contains(queryLower) ||
                contact.phoneNumbers.any { it.number.lowercase().contains(queryLower) }
        }
        adapter.submitList(filtered)
        binding.tvEmpty.visibility = if (filtered.isEmpty() && binding.progressLoading.visibility != View.VISIBLE) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }
}
