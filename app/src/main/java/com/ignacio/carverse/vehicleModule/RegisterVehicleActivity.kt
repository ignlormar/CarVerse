package com.ignacio.carverse.vehicleModule

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.firebase.auth.FirebaseAuth
import com.ignacio.carverse.R
import com.ignacio.carverse.databinding.ActivityRegisterVehicleBinding
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Calendar
import java.util.TimeZone
import kotlin.coroutines.resumeWithException
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.google.firebase.storage.FirebaseStorage
import com.ignacio.carverse.api.Vehiculo
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.mainApi.VehiculoService
import com.ignacio.carverse.mainModule.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import kotlin.coroutines.resume

class RegisterVehicleActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VEHICLE_ID = "vehicleId"
    }

    private lateinit var mBinding: ActivityRegisterVehicleBinding

    private var selectedImageUri: Uri? = null
    private var fotoUrlActual: String? = null

    private var fechaItvStr: String? = null

    private val pickImageOld = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            Glide.with(this).load(uri).into(mBinding.ivFotoVehiculo)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityRegisterVehicleBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        val vehiculoId = intent.getIntExtra(EXTRA_VEHICLE_ID, -1).takeIf { it != -1 }
        val isEditMode = vehiculoId != null

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupFoto()
        setupFechaItvPicker()
        setupCombustibleSelect()

        mBinding.btnRegistrarVehiculo.text = if (isEditMode) {
            "Guardar cambios"
        } else {
            "Registrar vehículo"
        }

        mBinding.tvTitle.text = if (isEditMode) {
            "Editar vehículo"
        } else {
            "Registrar vehículo"
        }

        mBinding.btnVolver.setOnClickListener {
            finish()
        }

        if (isEditMode) {
            cargarVehiculo(vehiculoId!!)
        }

        mBinding.btnRegistrarVehiculo.setOnClickListener {

            onGuardarClick(isEditMode, vehiculoId)
        }
    }
    private fun cargarVehiculo(vehiculoId: Int) {
        val service = buildVehiculoService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val v: Vehiculo = service.getVehiculosById(vehiculoId)

                withContext(Dispatchers.Main) {
                    fotoUrlActual = v.foto
                    selectedImageUri = null

                    Glide.with(this@RegisterVehicleActivity)
                        .load(v.foto)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .into(mBinding.ivFotoVehiculo)

                    mBinding.etMarca.setText(v.marca)
                    mBinding.etModelo.setText(v.modelo)
                    mBinding.etMatricula.setText(v.matricula)
                    mBinding.etAnioMatriculacion.setText(v.anioMatriculacion.toString())
                    mBinding.etCombustible.setText(v.combustible, false)
                    mBinding.etKm.setText(v.km.toString())
                    mBinding.etProximoMantenimiento.setText(v.proximoMantenimiento.toString())

                    val itv = v.fechaItv.take(10)
                    fechaItvStr = "$itv 00:00:00"
                    mBinding.etFechaItv.setText(fechaItvStr)

                    mBinding.etDispositivoId.setText(v.dispositivo.id.toString())
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterVehicleActivity,
                        "Error cargando vehículo",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun onGuardarClick(isEditMode: Boolean, vehiculoId: Int?){
        val marca = mBinding.etMarca.text.toString().trim()
        val modelo = mBinding.etModelo.text.toString().trim()
        val matricula = mBinding.etMatricula.text.toString().trim()
        val anio_matriculacionStr = mBinding.etAnioMatriculacion.text.toString()
        val combustible = mBinding.etCombustible.text.toString().trim()
        val kmStr = mBinding.etKm.text.toString()
        val proximoMantenimientoStr = mBinding.etProximoMantenimiento.text.toString()
        val fechaItv = fechaItvStr
        val dispositivoStr = mBinding.etDispositivoId.text.toString()

        if (marca.isEmpty() || modelo.isEmpty() || matricula.isEmpty()) {
            Toast.makeText(
                this,
                "Marca, modelo y matrícula son obligatorios",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val anio_matriculacion = anio_matriculacionStr.toIntOrNull()

        if (anio_matriculacion == null){
            Toast.makeText(
                this,
                "Año de matriculación inválido.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val km = kmStr.toIntOrNull()

        if (km == null){
            Toast.makeText(
                this,
                "Kilometraje inválido.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val proximoMantenimiento = proximoMantenimientoStr.toIntOrNull()

        if (proximoMantenimiento == null ){
            Toast.makeText(
                this,
                "Kilometraje hasta el siguiente mantenimiento inválido.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val dispositivo = dispositivoStr.toIntOrNull()

        if (dispositivo == null){
            Toast.makeText(
                this,
                "Identificador de dispositivo inválido.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val userId = getSharedPreferences("login_prefs", MODE_PRIVATE).getInt("user_id", -1)
        if (userId == -1) {
            Toast.makeText(this, "Usuario no válido", Toast.LENGTH_SHORT).show()
            return
        }

        val fotoUri = selectedImageUri

        if (!isEditMode && fotoUri == null) {
            Toast.makeText(
                this,
                "Selecciona una foto",
                Toast.LENGTH_SHORT)
                .show()
            return
        }

        if (fotoUri != null) {
            fotoFirebase(
                fotoUri = fotoUri,
                userId = userId,
                onSuccess = { fotoUrl ->
                    if (isEditMode) {
                        actualizarVehiculo(
                            vehiculoId = vehiculoId!!,
                            fotoUrl = fotoUrl,
                            marca = marca,
                            modelo = modelo,
                            matricula = matricula,
                            anio_matriculacion = anio_matriculacion,
                            combustible = combustible,
                            km = km,
                            proximoMantenimiento = proximoMantenimiento,
                            fechaItv = fechaItv,
                        )
                    } else {
                        registroVehiculo(
                            userId, fotoUrl, marca, modelo, matricula, anio_matriculacion,
                            combustible, km, proximoMantenimiento, fechaItv, dispositivo
                        )
                    }
                },
                onError = {e ->
                    Toast.makeText(this, "Error subiendo foto", Toast.LENGTH_SHORT).show()
                }
            )
            return
        }

        val fotoUrl = fotoUrlActual
        if (isEditMode) {
            if (fotoUrl.isNullOrBlank()) {
                Toast.makeText(this, "No hay foto actual (algo falló al cargar)", Toast.LENGTH_SHORT).show()
                return
            }

            actualizarVehiculo(
                vehiculoId = vehiculoId!!,
                fotoUrl = fotoUrl,
                marca = marca,
                modelo = modelo,
                matricula = matricula,
                anio_matriculacion = anio_matriculacion,
                combustible = combustible,
                km = km,
                proximoMantenimiento = proximoMantenimiento,
                fechaItv = fechaItv)
        }
    }

    private fun registroVehiculo(
        userId: Int, fotoUrl: String, marca: String, modelo: String,
        matricula: String, anio_matriculacion: Int, combustible: String,
        km: Int, proximoMantenimiento: Int, fechaItv: String?, dispositivo: Int
    ){
        val service = buildVehiculoService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.registerVehiculo(userId, fotoUrl, marca, modelo, matricula,
                    anio_matriculacion, combustible, km, proximoMantenimiento, fechaItv,
                    dispositivo)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@RegisterVehicleActivity,
                        "Vehículo registrado con exito",
                        Toast.LENGTH_SHORT
                    ).show()
                    startActivity(Intent(this@RegisterVehicleActivity, MainActivity::class.java))
                    finish()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    e.printStackTrace()
                    Toast.makeText(
                        this@RegisterVehicleActivity,
                        "Error al crear el vehiculo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun actualizarVehiculo(vehiculoId: Int, fotoUrl: String, marca: String, modelo: String,
                                   matricula: String, anio_matriculacion: Int, combustible: String,
                                   km: Int, proximoMantenimiento: Int, fechaItv: String?, ) {

        val service = buildVehiculoService()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.updateVehiculo(id = vehiculoId, foto = fotoUrl, marca = marca,
                    modelo = modelo, matricula = matricula, anioMatriculacion = anio_matriculacion,
                    combustible = combustible, km = km, proximoMantenimiento = proximoMantenimiento,
                    fechaItv = fechaItv)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterVehicleActivity,
                        "Vehículo actualizado",
                        Toast.LENGTH_SHORT).show()
                    finish()
                }
            } catch (e: retrofit2.HttpException) {
                val err = e.response()
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RegisterVehicleActivity,
                        "HTTP ${e.code()} -> $err",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun setupFoto() {
        mBinding.btnGaleria.setOnClickListener {
            pickImageOld.launch("image/*")
        }
    }

    private fun setupFechaItvPicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Selecciona fecha ITV")
            .build()

        fun openPicker() {
            picker.show(supportFragmentManager, "itvDatePicker")
        }

        mBinding.etFechaItv.setOnClickListener { openPicker() }
        mBinding.tilFechaItv.setEndIconOnClickListener { openPicker() }

        picker.addOnPositiveButtonClickListener { utcMillis ->
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.timeInMillis = utcMillis

            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)

            fechaItvStr = String.format("%04d-%02d-%02d 00:00:00", y, m, d)
            mBinding.etFechaItv.setText(fechaItvStr)
        }
    }

    private fun setupCombustibleSelect() {
        val combustibles = listOf("Gasolina", "Diésel", "GLP", "GNC", "Híbrido", "Eléctrico", "Otro")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, combustibles)
        try {
            mBinding.etCombustible.setAdapter(adapter)
        } catch (_: Exception) {
        }
    }

    private suspend fun anonAuth(){
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser != null) return

        suspendCancellableCoroutine<Unit> { cont ->
            auth.signInAnonymously()
                .addOnSuccessListener { cont.resume(Unit) }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
    }

    private suspend fun postPhotoGetUrl(uri: Uri, userId: Int): String {
        val ref = FirebaseStorage.getInstance()
            .reference
            .child("vehiculos/user_$userId/${System.currentTimeMillis()}.jpg")

        return suspendCancellableCoroutine { cont ->
            ref.putFile(uri)
                .continueWithTask { task ->
                    if (!task.isSuccessful) throw task.exception ?: RuntimeException("Subida fallida")
                    ref.downloadUrl
                }
                .addOnSuccessListener { downloadUri ->
                    cont.resume(downloadUri.toString())
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }
    }

    private fun fotoFirebase(fotoUri: Uri, userId: Int, onSuccess: (fotoUrl: String) -> Unit,
        onError: (Throwable) -> Unit) {
        lifecycleScope.launch {
            try {
                anonAuth()

                val url = withContext(Dispatchers.IO) {
                    postPhotoGetUrl(fotoUri, userId)
                }

                onSuccess(url)
            } catch (e: Throwable) {
                onError(e)
            }
        }
    }

    private fun buildVehiculoService(): VehiculoService {
        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        return retrofit.create(VehiculoService::class.java)
    }

}