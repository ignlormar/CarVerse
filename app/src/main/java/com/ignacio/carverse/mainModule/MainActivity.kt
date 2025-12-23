package com.ignacio.carverse.mainModule

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.registerForActivityResult
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Vehiculo
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.mainApi.VehiculoService
import com.ignacio.carverse.databinding.ActivityMainBinding
import com.ignacio.carverse.mainModule.adapter.VehiculoAdapter
import com.ignacio.carverse.mainModule.listener.OnClickListener
import com.ignacio.carverse.profileModule.ProfileActivity
import com.ignacio.carverse.sevicesModule.AllServicesActivity
import com.ignacio.carverse.vehicleModule.RegisterVehicleActivity
import com.ignacio.carverse.vehicleModule.VehicleActivity
import com.ignacio.carverse.workers.ItvNotificationWorker
import com.ignacio.carverse.workers.MantenimientoSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.jvm.java

class MainActivity : AppCompatActivity(), OnClickListener {
    private lateinit var mBinding: ActivityMainBinding
    private lateinit var vehiculoAdapter: VehiculoAdapter
    private lateinit var vehiculoLinearLayoutManager: LinearLayoutManager

    private var listaVehiculos: List<Vehiculo> = emptyList()

    private var ignoreNextSelection = false

    private val vehicleDetailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        result -> if (result.resultCode == RESULT_OK) {
            getVehiculos()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(mBinding.root)
        pedirPermisos()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setTitle("CarVerse")

        setUpRecylerViewVehiculo()
        setUpBuscador()

        mBinding.fab.setOnClickListener {
            val intent = Intent(this@MainActivity, RegisterVehicleActivity::class.java)
            startActivity(intent)
        }

        mBinding.bottomBarMain.selectedItemId = R.id.action_home

        mBinding.bottomBarMain.setOnItemSelectedListener { item ->
            if (ignoreNextSelection) {
                ignoreNextSelection = false
                return@setOnItemSelectedListener true
            }
            when (item.itemId) {
                R.id.action_home -> true

                R.id.action_services -> {
                    goTo(AllServicesActivity::class.java)
                    true
                }

                R.id.action_perfil -> {
                    goTo(ProfileActivity::class.java)
                    true
                }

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

    override fun onResume() {
        super.onResume()
        ignoreNextSelection = true
        mBinding.bottomBarMain.selectedItemId = R.id.action_home
    }

    private fun setUpRecylerViewVehiculo() {
        vehiculoAdapter = VehiculoAdapter(this)
        vehiculoLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.VERTICAL,
            false
        )

        mBinding.rcvMain.apply {
            setHasFixedSize(true)
            layoutManager = vehiculoLinearLayoutManager
            adapter = vehiculoAdapter
        }

        getVehiculos()
    }

    private fun getVehiculos() {
        val userId = getSharedPreferences("login_prefs", MODE_PRIVATE).getInt("user_id", -1)

        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(VehiculoService::class.java)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val vehiculos = service.getVehiculosByUser(userId)
                withContext(Dispatchers.Main) {
                    listaVehiculos = vehiculos
                    sincronizarNotificacionesItv(listaVehiculos)
                    sincronizarMantenimiento(listaVehiculos)
                    vehiculoAdapter.submitList(vehiculos)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setUpBuscador(){
        mBinding.searchEditText.addTextChangedListener { text ->
            val query = text?.toString().orEmpty()

            vehiculoAdapter.submitList(filtrarPorMatricula(listaVehiculos, query))
        }
    }

    private fun filtrarPorMatricula(lista: List<Vehiculo>, query: String): List<Vehiculo> {
        val q = normaliza(query)
         return if (q.isEmpty()) {
             lista.toList()
         } else {
             return lista.filter { v ->
                 normaliza(v.matricula).contains(q)
             }.toList()
         }
    }

    private fun normaliza(s: String?): String {
        return s.orEmpty()
            .trim()
            .uppercase()
            .replace("\\s+".toRegex(), "")
            .replace("-", "")
            .replace(".", "")
            .replace("_", "")
    }

    private fun goTo(target: Class<*>) {
        val intent = Intent(this, target).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun pedirPermisos() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun sincronizarNotificacionesItv(vehiculos: List<Vehiculo>) {
        val diasAntes = 15L

        vehiculos.forEach { v ->
            val vehiculoId = v.id
            val fechaItvStr = v.fechaItv
            if (fechaItvStr == null) {
                WorkManager.getInstance(this)
                    .cancelUniqueWork("itv_notif_$vehiculoId")
                return@forEach
            }

            val fechaLocal = parseFechaItvToLocal(fechaItvStr) ?: run {
                WorkManager.getInstance(this).cancelUniqueWork("itv_notif_$vehiculoId")
                return@forEach
            }

            val avisoInstant = fechaLocal
                .minusDays(diasAntes)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()

            val delayMs = avisoInstant.toEpochMilli() - System.currentTimeMillis()

            if (delayMs <= 0) {
                WorkManager.getInstance(this).cancelUniqueWork("itv_notif_$vehiculoId")
                return@forEach
            }

            val data = workDataOf(
                "vehiculoId" to vehiculoId,
                "matricula" to (v.matricula ?: ""),
                "fechaItv" to fechaLocal.toString()
            )

            val request = OneTimeWorkRequestBuilder<ItvNotificationWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()

            WorkManager.getInstance(this).enqueueUniqueWork(
                "itv_notif_$vehiculoId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    private fun sincronizarMantenimiento(vehiculos: List<Vehiculo>) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        vehiculos.forEach { v ->
            val data = workDataOf(
                "vehiculoId" to v.id,
                "matricula" to v.matricula,
                "flespiId" to v.dispositivo.flespiId,
                "kmBaseVehiculo" to v.km,
                "proximoMantenimiento" to v.proximoMantenimiento
            )

            val req = PeriodicWorkRequestBuilder<MantenimientoSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setInputData(data)
                .build()

            WorkManager.getInstance(this). enqueueUniquePeriodicWork(
                "mnt_sync_${v.id}",
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }

    }

    private fun parseFechaItvToLocal(raw: String): LocalDate? {
        val s = raw.trim()
        val datePart = when {
            s.length >= 10 -> s.substring(0, 10)
            else -> return null
        }

        return runCatching {
            LocalDate.parse(datePart, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull()
    }

    override fun OnClickVehiculo(id: Int, matricula: String) {
        val intent = Intent(this@MainActivity, VehicleActivity::class.java).apply {
            putExtra("vehicleId", id)
        }
        vehicleDetailLauncher.launch(intent)
    }
}