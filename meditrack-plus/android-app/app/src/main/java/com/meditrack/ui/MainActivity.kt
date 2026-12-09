package com.meditrack.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.meditrack.R
import com.meditrack.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)

        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        b.bottomNav.setOnItemSelectedListener { item ->
            show(when (item.itemId) {
                R.id.nav_appts -> AppointmentsFragment()
                R.id.nav_health -> HealthFragment()
                else -> MedicationsFragment()
            })
            supportActionBar?.title = item.title
            true
        }
        if (savedInstanceState == null) b.bottomNav.selectedItemId = R.id.nav_meds
    }

    private fun show(f: Fragment) =
        supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu); return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) { logout(); return true }
        return super.onOptionsItemSelected(item)
    }
}
