package com.meditrack.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.meditrack.data.ApiClient
import com.meditrack.data.LoginReq
import com.meditrack.data.RegisterReq
import com.meditrack.data.Session
import com.meditrack.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch
import retrofit2.HttpException

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding
    private var registerMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Session.token != null) { openMain(); return }
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.toggle.setOnClickListener { registerMode = !registerMode; render() }
        b.submit.setOnClickListener { submit() }
        render()
    }

    private fun render() {
        b.nameLayout.visibility = if (registerMode) View.VISIBLE else View.GONE
        b.submit.text = if (registerMode) "Create account" else "Log in"
        b.toggle.text = if (registerMode) "Have an account? Log in" else "No account? Register"
    }

    private fun submit() {
        val email = b.email.text.toString().trim()
        val pass = b.password.text.toString()
        val name = b.name.text.toString().trim()
        if (email.isEmpty() || pass.isEmpty() || (registerMode && name.isEmpty())) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show(); return
        }
        lifecycleScope.launch {
            b.submit.isEnabled = false
            try {
                val res = if (registerMode) ApiClient.api.register(RegisterReq(email, pass, name))
                          else ApiClient.api.login(LoginReq(email, pass))
                Session.token = res.token
                Session.name = res.fullName
                openMain()
            } catch (e: HttpException) {
                Toast.makeText(this@LoginActivity, when (e.code()) {
                    409 -> "Email already registered"
                    401 -> "Wrong email or password"
                    400 -> "Check your email and use a 6+ character password"
                    else -> "Server error ${e.code()}"
                }, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, e.message ?: "Network error", Toast.LENGTH_LONG).show()
            } finally { b.submit.isEnabled = true }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
