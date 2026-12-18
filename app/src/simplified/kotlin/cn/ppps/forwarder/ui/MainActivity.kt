package cn.ppps.forwarder.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import cn.ppps.forwarder.R
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)

        bottomNav.setOnItemSelectedListener { item ->
            val (fragment, title) = when (item.itemId) {
                R.id.tab_channels -> ChannelsFragment() to R.string.tab_channels
                R.id.tab_logs -> LogsFragment() to R.string.tab_logs
                R.id.tab_settings -> SettingsFragment() to R.string.tab_settings
                else -> RulesFragment() to R.string.tab_rules
            }
            toolbar.setTitle(title)
            showFragment(fragment)
            true
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.tab_rules
        } else {
            toolbar.setTitle(
                when (bottomNav.selectedItemId) {
                    R.id.tab_channels -> R.string.tab_channels
                    R.id.tab_logs -> R.string.tab_logs
                    R.id.tab_settings -> R.string.tab_settings
                    else -> R.string.tab_rules
                }
            )
        }

        val missing = PermissionHelper.requiredPermissions().any {
            ActivityCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            ActivityCompat.requestPermissions(this, PermissionHelper.requiredPermissions(), 10)
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }
}