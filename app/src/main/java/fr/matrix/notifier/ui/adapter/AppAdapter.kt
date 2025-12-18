package fr.matrix.notifier.ui.adapter

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import fr.matrix.notifier.databinding.ItemAppBinding

class AppAdapter(private val packageManager: PackageManager, context: Context) :
    RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    private val apps = mutableListOf<ApplicationInfo>()
    private val selectedApps = mutableSetOf<String>()
    private val sharedPrefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)

    init {
        // Load selected apps from SharedPreferences
        selectedApps.addAll(sharedPrefs.getStringSet("selected_apps", emptySet()) ?: emptySet())
    }

    fun setApps(newApps: List<ApplicationInfo>) {
        apps.clear()
        apps.addAll(newApps)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AppViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        holder.bind(apps[position])
    }

    override fun getItemCount() = apps.size

    inner class AppViewHolder(private val binding: ItemAppBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(appInfo: ApplicationInfo) {
            binding.appName.text = packageManager.getApplicationLabel(appInfo)
            binding.appIcon.setImageDrawable(packageManager.getApplicationIcon(appInfo))
            binding.appCheckbox.isChecked = selectedApps.contains(appInfo.packageName)

            binding.appCheckbox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedApps.add(appInfo.packageName)
                } else {
                    selectedApps.remove(appInfo.packageName)
                }
                sharedPrefs.edit().putStringSet("selected_apps", selectedApps).apply()
            }
        }
    }
}