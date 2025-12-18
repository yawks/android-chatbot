package fr.matrix.notifier.ui.main

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import fr.matrix.notifier.databinding.ActivityMainBinding
import fr.matrix.notifier.MatrixSessionManager
import fr.matrix.notifier.ui.adapter.ContactAdapter
import fr.matrix.notifier.ui.adapter.ContactRequestAdapter
import org.matrix.android.sdk.api.session.room.model.Membership
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import fr.matrix.notifier.R
import fr.matrix.notifier.service.MatrixNotifierService
import fr.matrix.notifier.ui.settings.SettingsActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var contactAdapter: ContactAdapter
    private lateinit var contactRequestAdapter: ContactRequestAdapter

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions.all { it.value }) {
                startMatrixNotifierService()
            } else {
                // Handle the case where the user denies the permissions
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.contactsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.requestsRecyclerView.layoutManager = LinearLayoutManager(this)

        setupAdapters()

        binding.settingsButton.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        binding.testButton.setOnClickListener {
            sendMessage("This is a test message.")
        }

        binding.notificationSettingsButton.setOnClickListener {
            openNotificationSettings()
        }

        checkPermissionsAndStartService()
    }

    private fun setupAdapters() {
        contactAdapter = ContactAdapter { user ->
            lifecycleScope.launch {
                val session = MatrixSessionManager.getSession()
                if (session != null) {
                    val roomId = session.roomService().getExistingDirectRoomWithUser(user.userId)
                    if (roomId != null) {
                        try {
                            session.roomService().leaveRoom(roomId)
                            Toast.makeText(this@MainActivity, R.string.contact_deleted, Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(this@MainActivity, R.string.contact_delete_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        binding.contactsRecyclerView.adapter = contactAdapter

        contactRequestAdapter = ContactRequestAdapter(
            { roomSummary ->
                lifecycleScope.launch {
                    val session = MatrixSessionManager.getSession()
                    if (session != null) {
                        try {
                            session.roomService().joinRoom(roomSummary.roomId)
                            Toast.makeText(this@MainActivity, R.string.request_accepted, Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(this@MainActivity, R.string.request_accept_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            { roomSummary ->
                lifecycleScope.launch {
                    val session = MatrixSessionManager.getSession()
                    if (session != null) {
                        try {
                            session.roomService().leaveRoom(roomSummary.roomId)
                            Toast.makeText(this@MainActivity, R.string.request_rejected, Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(this@MainActivity, R.string.request_reject_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
        binding.requestsRecyclerView.adapter = contactRequestAdapter
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        startActivity(intent)
    }

    private fun checkPermissionsAndStartService() {
        val requiredPermissions = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS
        )
        if (requiredPermissions.all {
                ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
            }) {
            startMatrixNotifierService()
        } else {
            requestPermissionLauncher.launch(requiredPermissions)
        }
    }

    private fun startMatrixNotifierService() {
        val intent = Intent(this, MatrixNotifierService::class.java)
        startService(intent)
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    override fun onPause() {
        super.onPause()
        MatrixSessionManager.scheduleStopSync()
    }

    private fun loadData() {
        lifecycleScope.launch {
            val session = MatrixSessionManager.getSession()
            if (session != null) {
                session.userService().getUsersLive().observe(this@MainActivity) { users ->
                    contactAdapter.setContacts(users)
                }
                session.roomService().getRoomSummariesLive(query = {
                    it.where.isDirect.isTrue.and.membership.isInvite
                }).observe(this@MainActivity) { requests ->
                    contactRequestAdapter.setRequests(requests)
                }
            }
        }
    }

    private fun sendMessage(message: String) {
        lifecycleScope.launch {
            val session = MatrixSessionManager.getSession()
            if (session != null) {
                val rooms = session.roomService().getRooms()
                var success = true
                for (room in rooms) {
                    if (room.isDirect) {
                        try {
                            room.sendService().sendTextMessage(message)
                        } catch (e: Exception) {
                            success = false
                        }
                    }
                }
                MatrixSessionManager.scheduleStopSync()
                val toastMessage = if (success) R.string.test_message_success else R.string.test_message_failure
                Toast.makeText(this@MainActivity, toastMessage, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@MainActivity, R.string.test_message_failure, Toast.LENGTH_SHORT).show()
            }
        }
    }
}