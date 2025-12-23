package com.ignacio.carverse.profileModule

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Usuario
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.mainApi.UsuarioService
import com.ignacio.carverse.databinding.ActivityProfileBinding
import com.ignacio.carverse.loginModule.LoginActivity
import com.ignacio.carverse.mainModule.MainActivity
import com.ignacio.carverse.registerModule.RegisterActivity
import com.ignacio.carverse.sevicesModule.AllServicesActivity
import com.ignacio.carverse.vehicleModule.RegisterVehicleActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ProfileActivity : AppCompatActivity() {
    private lateinit var mBinding: ActivityProfileBinding
    private var userId: Int = -1

    private var ignoreNextSelection = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        userId = getSharedPreferences("login_prefs", MODE_PRIVATE).getInt("user_id", -1)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        mBinding.btnEditarPerfil.setOnClickListener {
            if (userId == -1) return@setOnClickListener

            val i = Intent(this, RegisterActivity::class.java).apply {
                putExtra(RegisterActivity.EXTRA_USER_ID, userId)
            }
            startActivity(i)
        }

        mBinding.btnCerrarSesion.setOnClickListener {

            MaterialAlertDialogBuilder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Seguro que quieres cerrar sesión?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Salir") {
                    _, _ -> cerrarSesion()
                }.show()
        }

        drawProfile()

        mBinding.fab.setOnClickListener {
            val intent = Intent(this@ProfileActivity, RegisterVehicleActivity::class.java)
            startActivity(intent)
        }

        mBinding.bottomBarMain.selectedItemId = R.id.action_perfil

        mBinding.bottomBarMain.setOnItemSelectedListener { item ->
            if (ignoreNextSelection) {
                ignoreNextSelection = false
                return@setOnItemSelectedListener true
            }
            when (item.itemId) {
                R.id.action_home -> {
                    goTo(MainActivity::class.java)
                    true
                }

                R.id.action_services -> {
                    goTo(AllServicesActivity::class.java)
                    true
                }

                R.id.action_perfil -> true

                R.id.action_ajustes -> {
                    Toast.makeText(this,
                        "Futura Implementación",
                        Toast.LENGTH_SHORT).show()
                    false
                }

                else -> false
            }
        }
    }

    private fun drawProfile() {

        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(UsuarioService::class.java)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val usuario = service.getUsersById(userId)

                withContext(Dispatchers.Main) {
                    drawUi(usuario)
                }
            } catch (e: Exception){

            }
        }
    }

    private fun drawUi(usuario: Usuario) {
        mBinding.tvNombre.text = usuario.nombre
        mBinding.tvEmail.text = usuario.email
        mBinding.tvTelefono.text = usuario.telefono
        mBinding.tvFecha.text = usuario.fechaRegistro.take(10)
    }

    private fun goTo(target: Class<*>) {
        val intent = Intent(this, target).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun cerrarSesion() {
        getSharedPreferences("login_prefs", MODE_PRIVATE)
            .edit()
            .clear()
            .apply()

        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

}