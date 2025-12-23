package com.ignacio.carverse.loginModule

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.ignacio.carverse.mainModule.MainActivity
import com.ignacio.carverse.R
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.mainApi.UsuarioService
import com.ignacio.carverse.databinding.ActivityLoginBinding
import com.ignacio.carverse.registerModule.RegisterActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class LoginActivity : AppCompatActivity() {

    private lateinit var mBinding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        val prefs = getSharedPreferences("login_prefs", MODE_PRIVATE)
        val remember = prefs.getBoolean("remember", false)
        val userId = prefs.getInt("user_id", -1)

        mBinding.cbRecordar.isChecked = prefs.getBoolean("remember", false)

        if (remember && userId != -1) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        Glide.with(this)
            .load(getString(R.string.loginBgImg))
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .centerCrop()
            .into(mBinding.loginBg)

        mBinding.loginBtn.setOnClickListener{
            val email = mBinding.etEmail.text.toString()
            val pass = mBinding.etPassword.text.toString()

            if (email.isNotBlank() && pass.isNotBlank()){
                login(email, pass)
            } else {
                Toast.makeText(
                    this,
                    "Hay campos vacíos",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        mBinding.registerBtn.setOnClickListener{
            startActivity(Intent(this@LoginActivity, RegisterActivity::class.java))
        }
    }

    private fun login(email: String, pass: String){
        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val usuarioService = retrofit.create(UsuarioService::class.java)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val userList = usuarioService.getUsers()
                val user = userList.find {
                    it.email == email && it.password == pass
                }
                withContext(Dispatchers.Main){
                    if (user != null) {
                        val sharedPref = getSharedPreferences("login_prefs", MODE_PRIVATE)
                        val recordar = mBinding.cbRecordar.isChecked

                        sharedPref.edit()
                            .putInt("user_id", user.id)
                            .putString("email", user.email)
                            .putBoolean("remember", recordar)
                            .apply()

                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Email o contraseña incorrectos",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                (e as? HttpException)?.let {

                }
            }
        }
    }
}