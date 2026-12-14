package com.custom.odialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.custom.odialer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: CallLogRepository
    private lateinit var callLogAdapter: CallLogAdapter
    private lateinit var contactAdapter: ContactAdapter

    private var allContacts: List<ContactEntry> = emptyList()
    private val dialedBuilder = StringBuilder()

    private val requiredPermissions = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.RECORD_AUDIO
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshData()
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateDefaultDialerBanner()
        refreshData()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = CallLogRepository(this)

        setupRecyclerViews()
        setupBottomNavigation()
        setupDialpad()
        setupHeaderActions()

        // Handle incoming tel: intents
        intent?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart?.let { num ->
            dialedBuilder.clear().append(num)
            binding.tvDialedNumber.text = dialedBuilder.toString()
            binding.bottomNav.selectedItemId = R.id.nav_dialpad
        }

        requestDefaultDialerRole()
        requestMissingPermissions()
    }

    override fun onResume() {
        super.onResume()
        updateDefaultDialerBanner()
        refreshData()
    }

    private fun setupHeaderActions() {
        binding.btnMiuiGuide.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("MIUI / HyperOS Setup Checklist")
                .setMessage(
                    "To ensure incoming calls pop up reliably on Xiaomi/Redmi phones, open App Info and enable:\n\n" +
                        "1. Autostart → ON\n" +
                        "2. Other Permissions → Show on Lock screen (Allow)\n" +
                        "3. Other Permissions → Display pop-up windows in background (Allow)\n" +
                        "4. Battery Saver → No restrictions"
                )
                .setPositiveButton("Open App Info") { _, _ ->
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", packageName, null)
                    }
                    startActivity(intent)
                }
                .setNegativeButton("Close", null)
                .show()
        }

        binding.bannerDefaultDialer.setOnClickListener {
            requestDefaultDialerRole()
        }
    }

    private fun setupRecyclerViews() {
        callLogAdapter = CallLogAdapter(
            onCallClick = { entry -> placeCall(entry.number) },
            onDeleteClick = { entry -> confirmSingleDelete(entry) }
        )
        binding.rvCallLogs.layoutManager = LinearLayoutManager(this)
        binding.rvCallLogs.adapter = callLogAdapter

        contactAdapter = ContactAdapter { contact -> placeCall(contact.number) }
        binding.rvContacts.layoutManager = LinearLayoutManager(this)
        binding.rvContacts.adapter = contactAdapter

        binding.etSearchContacts.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                val filtered = if (q.isEmpty()) allContacts else allContacts.filter {
                    it.name.lowercase().contains(q) || it.number.contains(q)
                }
                contactAdapter.submitList(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_recents -> {
                    binding.sectionRecents.visibility = View.VISIBLE
                    binding.sectionContacts.visibility = View.GONE
                    binding.sectionDialpad.visibility = View.GONE
                    binding.tvTitle.text = "Recents"
                    refreshData()
                    true
                }
                R.id.nav_contacts -> {
                    binding.sectionRecents.visibility = View.GONE
                    binding.sectionContacts.visibility = View.VISIBLE
                    binding.sectionDialpad.visibility = View.GONE
                    binding.tvTitle.text = "Contacts"
                    true
                }
                R.id.nav_dialpad -> {
                    binding.sectionRecents.visibility = View.GONE
                    binding.sectionContacts.visibility = View.GONE
                    binding.sectionDialpad.visibility = View.VISIBLE
                    binding.tvTitle.text = "Dialpad"
                    true
                }
                else -> false
            }
        }
        binding.bottomNav.selectedItemId = R.id.nav_recents
    }

    private fun setupDialpad() {
        val digitButtons = mapOf(
            binding.key1 to "1",
            binding.key2 to "2",
            binding.key3 to "3",
            binding.key4 to "4",
            binding.key5 to "5",
            binding.key6 to "6",
            binding.key7 to "7",
            binding.key8 to "8",
            binding.key9 to "9",
            binding.keyStar to "*",
            binding.key0 to "0",
            binding.keyHash to "#"
        )

        digitButtons.forEach { (button, digit) ->
            button.setOnClickListener {
                dialedBuilder.append(digit)
                binding.tvDialedNumber.text = dialedBuilder.toString()
            }
        }

        binding.key0.setOnLongClickListener {
            dialedBuilder.append("+")
            binding.tvDialedNumber.text = dialedBuilder.toString()
            true
        }

        binding.btnBackspace.setOnClickListener {
            if (dialedBuilder.isNotEmpty()) {
                dialedBuilder.deleteCharAt(dialedBuilder.length - 1)
                binding.tvDialedNumber.text = dialedBuilder.toString()
            }
        }

        binding.btnBackspace.setOnLongClickListener {
            dialedBuilder.clear()
            binding.tvDialedNumber.text = ""
            true
        }

        binding.btnDialCall.setOnClickListener {
            val number = dialedBuilder.toString().trim()
            if (number.isNotEmpty()) {
                placeCall(number)
            } else {
                Toast.makeText(this, "Enter a phone number", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmSingleDelete(entry: CallLogEntry) {
        val label = entry.cachedName?.takeIf { it.isNotBlank() } ?: entry.number
        AlertDialog.Builder(this)
            .setTitle("Delete Single Call Entry?")
            .setMessage("Remove only this single call record for $label? Other calls with this contact will remain untouched.")
            .setPositiveButton("Delete") { _, _ ->
                if (repository.deleteSingleCallEntry(entry.id)) {
                    Toast.makeText(this, "Entry deleted", Toast.LENGTH_SHORT).show()
                    refreshData()
                } else {
                    Toast.makeText(this, "Could not delete entry (grant Call Log permission)", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun placeCall(phoneNumber: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            requestMissingPermissions()
            return
        }
        val uri = Uri.fromParts("tel", phoneNumber, null)
        val telecomManager = getSystemService(TelecomManager::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && telecomManager != null) {
                telecomManager.placeCall(uri, Bundle())
            } else {
                startActivity(Intent(Intent.ACTION_CALL, uri))
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to place call: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshData() {
        val logs = repository.getIndividualCallLogs()
        callLogAdapter.submitList(logs)
        binding.tvEmptyRecents.visibility = if (logs.isEmpty()) View.VISIBLE else View.GONE

        allContacts = repository.getContacts()
        contactAdapter.submitList(allContacts)
    }

    private fun requestMissingPermissions() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun requestDefaultDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
            ) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
            }
        } else {
            val telecomManager = getSystemService(TelecomManager::class.java)
            if (telecomManager != null && telecomManager.defaultDialerPackage != packageName) {
                val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                    putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                }
                roleLauncher.launch(intent)
            }
        }
    }

    private fun updateDefaultDialerBanner() {
        val isDefault = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            getSystemService(TelecomManager::class.java)?.defaultDialerPackage == packageName
        }
        binding.bannerDefaultDialer.visibility = if (isDefault) View.GONE else View.VISIBLE
    }
}
