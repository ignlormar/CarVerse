package com.ignacio.carverse.registerModule

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.ignacio.carverse.R
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.mainApi.UsuarioService
import com.ignacio.carverse.databinding.ActivityRegisterBinding
import com.ignacio.carverse.loginModule.LoginActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class RegisterActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_USER_ID = "userId"
    }

    private lateinit var mBinding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        val userId = intent.getIntExtra(EXTRA_USER_ID, -1).takeIf {
            it != -1
        }
        val isEditMode = userId != null

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        mBinding.tvRegistro.text = if (isEditMode) "Editar perfil" else getString(R.string.texto_registro)
        mBinding.registerBtn.text = if (isEditMode) "Guardar cambios" else getString(R.string.register_button)

        if (isEditMode) {
            cargarUsuario(userId!!)
        }

        mBinding.registerBtn.setOnClickListener{
            val nombre = mBinding.etName.text.toString().trim()
            val email = mBinding.etEmail.text.toString().trim()
            val pass = mBinding.etPassword.text.toString().trim()
            val phone = mBinding.etPhone.text.toString().trim()

            if (nombre.isBlank() || email.isBlank() || phone.isBlank()) {
                Toast.makeText(this, "Todos los datos son obligatorios", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (isEditMode){
                actualizarUsuario(
                    userId = userId,
                    nombre = nombre,
                    email = email,
                    pass = pass,
                    phone = phone
                )
            } else {
                if (pass.isBlank()) {
                    Toast.makeText(this,
                        "La contraseña es obligatoria",
                        Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                registerUser(nombre, email, pass, phone)
            }

        }

        mBinding.btnVolver.setOnClickListener {
            finish()
        }
    }

    private fun buildUsuarioService(): UsuarioService {
        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(UsuarioService::class.java)
    }

    private fun cargarUsuario(userId: Int) {
        val service = buildUsuarioService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val u = service.getUsersById(userId)
                withContext(Dispatchers.Main) {
                    mBinding.etName.setText(u.nombre)
                    mBinding.etEmail.setText(u.email)
                    mBinding.etPhone.setText(u.telefono)
                    mBinding.etPassword.setText("")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterActivity, "Error cargando usuario", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun actualizarUsuario(userId: Int, nombre: String, email: String, pass: String, phone: String){
        val service = buildUsuarioService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.updateUser(
                    userId = userId,
                    nombre = nombre,
                    email = email,
                    password = pass.takeIf { it.isNotBlank() },
                    telefono = phone)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterActivity,
                        "Perfil actualizado",
                        Toast.LENGTH_SHORT).show()

                    finish()
                }
            }catch (e: Exception){
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterActivity,
                        "Error al actualizar el perfil",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun registerUser(nombre: String, email: String, pass: String, phone: String){
        val service = buildUsuarioService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.registerUser(nombre, email, pass, phone)
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Usuario registrado con exito",
                        Toast.LENGTH_SHORT
                    ).show()
                    startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                    finish()
                }
            }catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    e.printStackTrace()
                    Toast.makeText(
                        this@RegisterActivity,
                        "Error al crear el usuario",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}