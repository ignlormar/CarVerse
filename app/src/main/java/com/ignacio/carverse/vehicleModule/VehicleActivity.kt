package com.ignacio.carverse.vehicleModule

import android.app.DatePickerDialog
import android.content.Intent
import android.icu.util.Calendar
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Vehiculo
import com.ignacio.carverse.api.common.mainApi.Constants
import com.ignacio.carverse.api.service.flespi.FlespiRetrofit
import com.ignacio.carverse.api.service.mainApi.VehiculoService
import com.ignacio.carverse.databinding.ActivityVehicleBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class VehicleActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var mBinding: ActivityVehicleBinding
    private var gMap: GoogleMap? = null
    private var marker: Marker? = null

    private var lastLat: Double? = null
    private var lastLon: Double? = null

    private var vehiculoId: Int? = null
    private var vehiculoActual: Vehiculo? = null

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val service by lazy { retrofit.create(VehiculoService::class.java) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mBinding = ActivityVehicleBinding.inflate(layoutInflater)
        setContentView(mBinding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        mBinding.mapView.onCreate(savedInstanceState)
        mBinding.mapView.getMapAsync(this)


        vehiculoId = intent.getIntExtra(RegisterVehicleActivity.EXTRA_VEHICLE_ID, -1)
            .takeIf { it != -1 }

        setupMenu(vehiculoId)
        mBinding.btnVolver.setOnClickListener {
            finish()
        }
        mBinding.btnMantenimientoDone.setOnClickListener {
            confirmarMantenimiento()
        }
        mBinding.btnItvPasada.setOnClickListener {
            mostrarDateItv()
        }

        drawVehicle()
    }

    override fun onMapReady(map: GoogleMap) {
        gMap = map
        map.uiSettings.setAllGesturesEnabled(false)

        gMap?.setOnMapClickListener {
            val lat = lastLat
            val lon = lastLon
            if (lat != null && lon != null) {
                abrirNavegacion(lat, lon)
            }
        }
    }

    private fun setupMenu(vehiculoId: Int?) {
        mBinding.btnMenuVehicle.setOnClickListener { anchor ->
            val popup = PopupMenu(this, anchor)
            popup.menuInflater.inflate(R.menu.menu_vehicle, popup.menu)

            try {
                val field = PopupMenu::class.java.getDeclaredField("mPopup")
                field.isAccessible = true
                val menuPopupHelper = field.get(popup)
                menuPopupHelper.javaClass
                    .getDeclaredMethod("setForceShowIcon", Boolean::class.javaPrimitiveType)
                    .invoke(menuPopupHelper, true)
            } catch (_: Exception){

            }

            popup.setOnMenuItemClickListener { item: MenuItem ->
                when (item.itemId) {
                    R.id.action_edit_vehicle -> {
                        if (vehiculoId == null) {
                            Toast.makeText(this,
                                "No se ha podido obtener el vehículo",
                                Toast.LENGTH_SHORT).show()
                            return@setOnMenuItemClickListener true
                        }

                        val intent = Intent(this, RegisterVehicleActivity::class.java).apply {
                            putExtra(RegisterVehicleActivity.EXTRA_VEHICLE_ID, vehiculoId)
                        }
                        startActivity(intent)
                        true
                    }

                    R.id.action_delete_vehicle -> {
                        if (vehiculoId == null) {
                            Toast.makeText(this,
                                "No se ha podido obtener el vehiculo",
                                Toast.LENGTH_SHORT).show()
                            return@setOnMenuItemClickListener  true
                        }

                        AlertDialog.Builder(this)
                            .setTitle("Eliminar vehículo")
                            .setMessage("¿Seguro que quieres eliminar este vehículo? " +
                                    "Esta acción no se puede deshacer")
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Eliminar") { _, _ ->
                                deleteVehiculo(vehiculoId)
                            }.show()

                        true
                    }

                    else -> false
                }
            }

            popup.show()
        }
    }

    private fun drawVehicle() {
        val id = vehiculoId
        if (id == null) {
            Toast.makeText(this,
                "No se ha podido obtener el vehículo",
                Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val vehicle = service.getVehiculosById(id)
                vehiculoActual = vehicle
                withContext(Dispatchers.Main) {
                    drawUi(vehicle)
                }

                val flespiId = vehicle?.dispositivo?.flespiId
                if (flespiId != null) {
                    drawPosition(flespiId)
                }
            } catch(e: Exception) {
                (e as? HttpException)?.let {  }
            }
        }
    }

    private fun drawUi(vehiculo: Vehiculo) {
        mBinding.tvTitle.text = vehiculo.matricula
        mBinding.tvMarca.text = vehiculo.marca
        mBinding.tvModelo.text = vehiculo.modelo
        mBinding.tvAnio.text = vehiculo.anioMatriculacion.toString()
        mBinding.tvCombustible.text = vehiculo.combustible
        mBinding.tvKm.text = vehiculo.km.toString() + " Km"
        mBinding.tvMantenimiento.text = vehiculo.proximoMantenimiento.toString() + " Km"
        mBinding.tvItv.text = vehiculo.fechaItv.take(10)

    }

    private suspend fun drawPosition(flespiId: Int) {
        val flespiService = FlespiRetrofit.build().create(
            com.ignacio.carverse.api.service.flespi.FlespiService::class.java
        )

        try {
            val resp = flespiService.getPosicionVehiculo(flespiId)
            val first = resp.result.firstOrNull() ?: return
            val lat = first.telemetry.latitude.value
            val lon = first.telemetry.longitude.value

            withContext(Dispatchers.Main) {
                updateMap(lat, lon)
            }
        } catch (e: Exception) {
        }
    }

    private fun updateMap(lat: Double, lon: Double) {
        val map = gMap ?: return
        val pos = LatLng(lat, lon)

        lastLat = lat
        lastLon = lon

        map.setOnMapLoadedCallback {
            marker?.remove()

            marker = map.addMarker(
                MarkerOptions()
                    .position(pos)
                    .title("Vehículo")
                    .visible(true)
            )

            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(pos, 16f)
            )
        }
    }

    private fun abrirNavegacion(lat: Double, lon: Double) {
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

        if (intentsDisponibles.isEmpty()) {
            val fallback = Intent(
                Intent.ACTION_VIEW,
                "https://www.google.com/maps/search/?api=1&query=$lat,$lon".toUri()
            )
            startActivity(fallback)
            return
        }

        val chooser = Intent.createChooser(intentsDisponibles.removeAt(0), "Abrir con…")
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentsDisponibles.toTypedArray())
        startActivity(chooser)
    }

    private fun deleteVehiculo(vehiculoId: Int) {
        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(VehiculoService::class.java)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.deleteVehiculo(vehiculoId)

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "Vehículo eliminado",
                        Toast.LENGTH_SHORT).show()

                    setResult(RESULT_OK)
                    finish()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "Error al eliminar el vehículo",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun confirmarMantenimiento() {
        AlertDialog.Builder(this)
            .setTitle("Mantenimiento realizado")
            .setMessage("Se reiniciará el contador del próximo mantenimiento a 10.000 km.")
            .setPositiveButton("Confirmar") { _, _ ->
                actualizarMantenimiento()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun actualizarMantenimiento() {
        val id = vehiculoId ?: return

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.updateVehiculo(id = id, proximoMantenimiento = 10000)
                val updated = service.getVehiculosById(id)
                vehiculoActual = updated

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "Mantenimiento actualizado.",
                        Toast.LENGTH_SHORT).show()
                    drawUi(updated)
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "Error al actualizar el mantenimiento.",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun mostrarDateItv() {
        val id = vehiculoId ?: return
        val cal = Calendar.getInstance()

        DatePickerDialog(
            this,
            {_, year, month, day ->
                val fecha = String.format("%04d-%02d-%02d 00:00:00", year, month + 1, day)
                actualizarItv(id, fecha)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun actualizarItv(id: Int, fecha: String) {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                service.updateVehiculo(id = id, fechaItv = fecha)

                val updated = service.getVehiculosById(id)
                vehiculoActual = updated

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "ITV actualizada.",
                        Toast.LENGTH_SHORT).show()
                    drawUi(updated)
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleActivity,
                        "Error al actualizar ITV.",
                        Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume();
        mBinding.mapView.onResume()
    }

    override fun onPause() {
        mBinding.mapView.onPause();
        super.onPause()
    }

    override fun onDestroy() {
        mBinding.mapView.onDestroy();
        super.onDestroy()
    }
    override fun onLowMemory() {
        super.onLowMemory();
        mBinding.mapView.onLowMemory()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mBinding.mapView.onSaveInstanceState(outState)
    }

}