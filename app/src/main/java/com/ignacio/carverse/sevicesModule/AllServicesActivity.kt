package com.ignacio.carverse.sevicesModule

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Gasolinera
import com.ignacio.carverse.api.service.miteco.GasolineraService
import com.ignacio.carverse.databinding.ActivityAllServicesBinding
import com.ignacio.carverse.mainModule.MainActivity
import com.ignacio.carverse.sevicesModule.adapter.GasolineraAdapter
import com.ignacio.carverse.sevicesModule.listener.OnClickListener
import com.ignacio.carverse.vehicleModule.RegisterVehicleActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.core.net.toUri
import com.ignacio.carverse.profileModule.ProfileActivity

class AllServicesActivity : AppCompatActivity(), OnClickListener {
    private lateinit var mBinding: ActivityAllServicesBinding
    private lateinit var gasolineraAdapter: GasolineraAdapter
    private lateinit var gasolineraLinearLayoutManager: LinearLayoutManager

    private val repo by lazy {
        val retrofit = com.ignacio.carverse.api.common.miteco.MitecoClient.retrofit(this)
        val service = retrofit.create(GasolineraService::class.java)
        com.ignacio.carverse.repository.GasolineraRepository(service)
    }

    private var listaGasolineras: List<Gasolinera> = emptyList()

    private var ignoreNextSelection = false

    private var miLat: Double? = null
    private var miLon: Double? = null
    private var distanciasKm: Map<String, Double> = emptyMap()
    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            granted ->
            val ok = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (ok && tienePermisoLocalizacion()) {
                obtenerUbicacionYOrdenar()
            } else {
                Toast.makeText(
                    this@AllServicesActivity,
                    "No hay permisos de ubicación",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityAllServicesBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setUpRecyclerViewServicio()
        setUpBuscador()

        mBinding.fab.setOnClickListener {
            val intent = Intent(this@AllServicesActivity, RegisterVehicleActivity::class.java)
            startActivity(intent)
        }

        mBinding.bottomBarMain.selectedItemId = R.id.action_services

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

                R.id.action_services -> true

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

        pedirUbicacionSiHaceFalta()
    }

    override fun onResume() {
        super.onResume()
        ignoreNextSelection = true
        mBinding.bottomBarMain.selectedItemId = R.id.action_services
    }

    private fun setUpRecyclerViewServicio(){
        gasolineraAdapter = GasolineraAdapter(this)
        gasolineraLinearLayoutManager = LinearLayoutManager(
            this,
            LinearLayoutManager.VERTICAL,
            false
        )

        mBinding.rcvMain.apply {
            setHasFixedSize(true)
            layoutManager = gasolineraLinearLayoutManager
            adapter = gasolineraAdapter
        }

        getGasolineras()
    }

    private fun getGasolineras() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = repo.getGasolineras(forceRefresh = false)
                val lista = response.listaEESSPrecio

                withContext(Dispatchers.Main) {
                    listaGasolineras = lista
                    recalcularDistancias(mBinding.searchEditText.text?.toString().orEmpty())
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@AllServicesActivity,
                        "Error al cargar los servicios",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun setUpBuscador(){
        mBinding.searchEditText.addTextChangedListener{ text ->
            val query = text?.toString().orEmpty()
            recalcularDistancias(query)
        }
    }

    private fun filtrarPorRotulo(lista: List<Gasolinera>, query: String): List<Gasolinera> {
        val q = normaliza(query)
        return if (q.isEmpty()) {
            lista.toList()
        } else {
            return lista.filter { v ->
                normaliza(v.rotulo).contains(q)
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
            .replace("/", "")
            .replace(",", "")
            .replace("(", "")
            .replace(")", "")
    }

    private fun goTo(target: Class<*>) {
        val intent = Intent(this, target).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    private fun tienePermisoLocalizacion(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun pedirUbicacionSiHaceFalta() {
        if (tienePermisoLocalizacion()) {
            obtenerUbicacionYOrdenar()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }


    @SuppressLint("MissingPermission")
    private fun obtenerUbicacionYOrdenar() {
        val fused = LocationServices.getFusedLocationProviderClient(this)

        fused.lastLocation.addOnSuccessListener { current ->
            if (current != null) {
                fused.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    null
                ).addOnSuccessListener { current ->
                    if (current != null) {
                        miLat = current.latitude
                        miLon = current.longitude
                        recalcularDistancias(mBinding.searchEditText.text?.toString().orEmpty())
                    }
                }
            }

            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { current ->
                    if (current != null) {
                        miLat = current.latitude
                        miLon = current.longitude
                        recalcularDistancias(mBinding.searchEditText.text?.toString().orEmpty())
                    } else {
                        Toast.makeText(this, "Ubicación null (emulador)", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }

    private fun parseCoord(s: String?): Double? {
        if (s.isNullOrBlank()) return null
        return s.trim().replace(",", ".").toDoubleOrNull()
    }

    private fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt( 1 - a))
        return r * c
    }

    private fun recalcularDistancias(query: String) {
        val latMe = miLat
        val lonMe = miLon

        if (latMe == null || lonMe == null) {
            val filtradas = filtrarPorRotulo(listaGasolineras, query).take(50)
            gasolineraAdapter.submitList(filtradas)
            return
        }

        distanciasKm = listaGasolineras
            .mapNotNull { g ->
                val id = g.idEess ?: return@mapNotNull null
                val lat = parseCoord(g.latitud) ?: return@mapNotNull null
                val lon = parseCoord(g.longitud) ?: return@mapNotNull null
                id to distanciaKm(latMe, lonMe, lat, lon)
            }.toMap()

        gasolineraAdapter.setDistanciasKm(distanciasKm)

        val filtrada = filtrarPorRotulo(listaGasolineras, query)
        val ordenada = filtrada.sortedBy { g ->
            val id = g.idEess
            if (id != null && distanciasKm.containsKey(id)) distanciasKm[id] else Double.MAX_VALUE
        }
        val top50 = ordenada.take(50)

        gasolineraAdapter.submitList(top50)
    }

    override fun OnClickGasolinera(id: String?, nombre: String?) {
        val g = listaGasolineras.firstOrNull() { it.idEess?.trim() == id?.trim() }
        if (g == null){
            Toast.makeText(
                this,
                "Gasolinera no encontrada",
                Toast.LENGTH_SHORT).show()
            return
        }

        val lat = parseCoord(g.latitud)
        val lon = parseCoord(g.longitud)

        if (lat == null || lon == null) {
            Toast.makeText(
                this,
                "Gasolinera no disponible",
                Toast.LENGTH_SHORT).show()
            return
        }

        abrirNavegacion(lat, lon, g.rotulo)
    }

    private fun abrirNavegacion(lat: Double, lon: Double, label: String?) {
        val mapsIntent = Intent(Intent.ACTION_VIEW).apply {
            data = "google.navigation:q=$lat,$lon".toUri()
            setPackage("com.google.android.apps.maps")
        }

        val wazeIntent = Intent(Intent.ACTION_VIEW).apply {
            data = "waze://?ll=$lat,$lon&navigate=yes".toUri()
            setPackage("com.waze")
        }

        val intentsDisponibles = mutableListOf<Intent>()
        if (mapsIntent.resolveActivity(packageManager) != null) intentsDisponibles.add(mapsIntent)
        if (wazeIntent.resolveActivity(packageManager) != null) intentsDisponibles.add(wazeIntent)

        if(intentsDisponibles.isEmpty()) {
            val fallback = Intent(Intent.ACTION_VIEW,
                "https://www.google.com/maps/search/?api=1&query=$lat,$lon".toUri()
            )
            startActivity(fallback)
            return
        }

        val chooser = Intent.createChooser(intentsDisponibles.removeAt(0),
            getString(R.string.chooser_text))
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentsDisponibles.toTypedArray())
        startActivity(chooser)
    }
}