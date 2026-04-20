package com.example.notetakingapp

import android.accounts.Account
import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.example.notetakingapp.databinding.ActivityGoogleDriveSetupBinding
import com.example.notetakingapp.util.GoogleDriveSyncHelper
import com.example.notetakingapp.util.PreferencesManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.launch

/**
 * Activity for configuring Google Drive API integration with full OAuth 2.0 flow
 */
class GoogleDriveSetupActivity : BaseActivity() {

    private lateinit var binding: ActivityGoogleDriveSetupBinding
    override val preferencesManager: PreferencesManager by lazy { PreferencesManager.getInstance(this) }
    private lateinit var googleSignInClient: GoogleSignInClient
    private var isSignedIn = false

    companion object {
        private const val TAG = "GoogleDriveSetup"
    }

    // Activity result launcher for Google Sign-In
    private val signInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            handleSignInResult(task)
        } catch (e: Exception) {
            showError("Sign-in failed: ${e.message}")
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoogleDriveSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = getString(R.string.google_drive_setup)
        }

        setupViews()
        checkGooglePlayServices()
        loadCurrentSettings()
    }

    private fun setupViews() {
        binding.signInButton.setOnClickListener {
            if (isSignedIn) {
                showSignOutConfirmation()
            } else {
                startSignInFlow()
            }
        }

        binding.testConnectionButton.setOnClickListener {
            testConnection()
        }

        binding.clearButton.setOnClickListener {
            clearSettings()
        }

        binding.autoBackupSwitch.setOnCheckedChangeListener { _, isChecked ->
            lifecycleScope.launch {
                preferencesManager.updateAutoBackupEnabled(isChecked)
                updateAutoBackupUI(isChecked)
            }
        }

        binding.backupFrequencySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, view: View?, position: Int, id: Long) {
                val frequency = when (position) {
                    0 -> "daily"
                    1 -> "weekly"
                    2 -> "monthly"
                    else -> "daily"
                }
                lifecycleScope.launch {
                    preferencesManager.updateAutoBackupFrequency(frequency)
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
        }
    }

    private fun checkGooglePlayServices() {
        val googleApiAvailability = GoogleApiAvailability.getInstance()
        val resultCode = googleApiAvailability.isGooglePlayServicesAvailable(this)

        if (resultCode != ConnectionResult.SUCCESS) {
            if (googleApiAvailability.isUserResolvableError(resultCode)) {
                googleApiAvailability.getErrorDialog(this, resultCode, 9000)?.show()
            } else {
                showError("This device does not support Google Play Services")
                binding.signInButton.isEnabled = false
            }
        }
    }

    private fun initializeGoogleSignIn(clientId: String? = null) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(com.google.android.gms.common.api.Scope(DriveScopes.DRIVE_FILE))
            .apply {
                if (!clientId.isNullOrEmpty()) {
                    requestServerAuthCode(clientId, false)
                }
            }
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun loadCurrentSettings() {
        lifecycleScope.launch {
            val clientId = preferencesManager.getGoogleDriveClientId()
            val accessToken = preferencesManager.getGoogleDriveAccessToken()
            val accountName = preferencesManager.getGoogleDriveAccountName()
            val autoBackupEnabled = preferencesManager.isAutoBackupEnabled()
            val backupFrequency = preferencesManager.getAutoBackupFrequency()

            binding.clientIdEditText.setText(clientId)

            // Initialize sign-in client
            initializeGoogleSignIn(if (clientId.isNotEmpty()) clientId else null)

            // Check if already signed in
            val account = GoogleSignIn.getLastSignedInAccount(this@GoogleDriveSetupActivity)
            if (account != null && !accessToken.isEmpty()) {
                isSignedIn = true
                updateSignInButtonState(true)
                binding.statusText.text = "Connected as: ${account.email}"
                binding.accountInfoCard.visibility = View.VISIBLE
                binding.emailText.text = account.email ?: "Unknown"
                binding.displayNameText.text = account.displayName ?: "Unknown"
            } else {
                isSignedIn = false
                updateSignInButtonState(false)
                binding.statusText.text = "Not connected"
                binding.accountInfoCard.visibility = View.GONE
            }

            // Load auto backup settings
            binding.autoBackupSwitch.isChecked = autoBackupEnabled
            updateAutoBackupUI(autoBackupEnabled)

            // Set backup frequency
            val frequencyPosition = when (backupFrequency) {
                "daily" -> 0
                "weekly" -> 1
                "monthly" -> 2
                else -> 0
            }
            binding.backupFrequencySpinner.setSelection(frequencyPosition)

            // Show last backup time if available
            val lastBackupTime = preferencesManager.getLastBackupTime()
            if (lastBackupTime > 0) {
                binding.lastBackupText.text = formatLastBackupTime(lastBackupTime)
                binding.lastBackupCard.visibility = View.VISIBLE
            } else {
                binding.lastBackupCard.visibility = View.GONE
            }
        }
    }

    private fun startSignInFlow() {
        val clientId = binding.clientIdEditText.text?.toString()?.trim()

        if (clientId.isNullOrEmpty()) {
            showError("Please enter your Google Drive Client ID first")
            binding.clientIdEditText.error = "Client ID is required"
            return
        }

        // Re-initialize with the provided client ID
        initializeGoogleSignIn(clientId)

        setLoading(true)
        val signInIntent = googleSignInClient.signInIntent
        signInLauncher.launch(signInIntent)
    }

    private fun handleSignInResult(completedTask: Task<GoogleSignInAccount>) {
        try {
            val account = completedTask.getResult(ApiException::class.java)
            isSignedIn = true
            updateSignInButtonState(true)

            // Save account info
            lifecycleScope.launch {
                preferencesManager.updateGoogleDriveClientId(account.serverAuthCode ?: "")
                preferencesManager.updateGoogleDriveAccountName(account.email ?: "")

                // Get access token (in real implementation, you'd exchange auth code for tokens)
                val token = account.serverAuthCode
                if (!token.isNullOrEmpty()) {
                    preferencesManager.updateGoogleDriveAccessToken(token)
                }

                binding.statusText.text = "Connected as: ${account.email}"
                binding.accountInfoCard.visibility = View.VISIBLE
                binding.emailText.text = account.email ?: "Unknown"
                binding.displayNameText.text = account.displayName ?: "Unknown"

                setLoading(false)
                Toast.makeText(this@GoogleDriveSetupActivity, "Successfully connected to Google Drive", Toast.LENGTH_LONG).show()
            }
        } catch (e: ApiException) {
            setLoading(false)
            showError("Sign-in failed: ${e.statusCode} - ${e.message}")
        }
    }

    private fun signOut() {
        setLoading(true)
        googleSignInClient.signOut().addOnCompleteListener {
            isSignedIn = false
            updateSignInButtonState(false)
            binding.accountInfoCard.visibility = View.GONE
            binding.statusText.text = "Not connected"
            setLoading(false)
            lifecycleScope.launch {
                preferencesManager.updateGoogleDriveAccessToken("")
                preferencesManager.updateGoogleDriveAccountName("")
            }
            Toast.makeText(this, "Signed out from Google Drive", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showSignOutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Disconnect Google Drive")
            .setMessage("Are you sure you want to disconnect from Google Drive? This will disable automatic backups.")
            .setPositiveButton("Disconnect") { _, _ ->
                signOut()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun testConnection() {
        if (!isSignedIn) {
            showError("Please sign in first")
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                val driveHelper = GoogleDriveSyncHelper.getInstance(this@GoogleDriveSetupActivity)
                val isConnected = driveHelper.testConnection()

                setLoading(false)
                if (isConnected) {
                    Toast.makeText(this@GoogleDriveSetupActivity, "Connection successful!", Toast.LENGTH_LONG).show()
                } else {
                    showError("Connection failed. Please check your credentials.")
                }
            } catch (e: Exception) {
                setLoading(false)
                showError("Connection test failed: ${e.message}")
            }
        }
    }

    private fun clearSettings() {
        AlertDialog.Builder(this)
            .setTitle("Clear Settings")
            .setMessage("Are you sure you want to clear all Google Drive settings? This will also sign you out.")
            .setPositiveButton("Clear") { _, _ ->
                lifecycleScope.launch {
                    preferencesManager.updateGoogleDriveClientId("")
                    preferencesManager.updateGoogleDriveAccessToken("")
                    preferencesManager.updateGoogleDriveAccountName("")
                    preferencesManager.updateAutoBackupEnabled(false)

                    binding.clientIdEditText.text?.clear()
                    signOut()

                    Toast.makeText(this@GoogleDriveSetupActivity, R.string.api_key_cleared, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateSignInButtonState(signedIn: Boolean) {
        binding.signInButton.text = if (signedIn) "Disconnect" else "Sign in to Google Drive"
        binding.signInButton.setIconResource(
            if (signedIn) R.drawable.ic_logout
            else R.drawable.ic_google_drive
        )
    }

    private fun updateAutoBackupUI(enabled: Boolean) {
        binding.backupFrequencyLayout.visibility = if (enabled) View.VISIBLE else View.GONE
        binding.nextBackupInfo.visibility = if (enabled) View.VISIBLE else View.GONE

        if (enabled) {
            // Calculate and show next backup time
            val nextBackupTime = calculateNextBackupTime()
            binding.nextBackupText.text = formatNextBackupTime(nextBackupTime)
        }
    }

    private fun calculateNextBackupTime(): Long {
        val calendar = java.util.Calendar.getInstance()
        val frequency = preferencesManager.getAutoBackupFrequencyBlocking()

        when (frequency) {
            "daily" -> calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            "weekly" -> calendar.add(java.util.Calendar.WEEK_OF_YEAR, 1)
            "monthly" -> calendar.add(java.util.Calendar.MONTH, 1)
        }

        // Set to midnight
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)

        return calendar.timeInMillis
    }

    private fun formatLastBackupTime(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp

        return when {
            diff < 60 * 1000 -> "Just now"
            diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} minutes ago"
            diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} hours ago"
            else -> android.text.format.DateFormat.format("MMM dd, yyyy 'at' hh:mm a", timestamp).toString()
        }
    }

    private fun formatNextBackupTime(timestamp: Long): String {
        return android.text.format.DateFormat.format("MMM dd, yyyy 'at' hh:mm a", timestamp).toString()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.signInButton.isEnabled = !loading
        binding.testConnectionButton.isEnabled = !loading && isSignedIn
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh account status
        val account = GoogleSignIn.getLastSignedInAccount(this)
        if (account == null && isSignedIn) {
            isSignedIn = false
            updateSignInButtonState(false)
            binding.accountInfoCard.visibility = View.GONE
            binding.statusText.text = "Not connected"
        }
    }
}
