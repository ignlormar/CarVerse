package com.ignacio.carverse.sevicesModule.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import com.ignacio.carverse.R
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ignacio.carverse.api.Gasolinera
import com.ignacio.carverse.databinding.ItemServiceBinding
import com.ignacio.carverse.sevicesModule.listener.OnClickListener

class GasolineraAdapter(private val listener: OnClickListener): ListAdapter<Gasolinera, RecyclerView.ViewHolder>(GasolineraDiffCallback()) {
    private lateinit var mContext: Context

    private var distanciasKm: Map<String, Double> = emptyMap()

    fun setDistanciasKm(map: Map<String, Double>) {
        distanciasKm = map
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val binding = ItemServiceBinding.bind(view)

        fun setListener(gasolinera: Gasolinera){
            binding.root.setOnClickListener {
                listener.OnClickGasolinera(gasolinera.idEess, gasolinera.rotulo)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        mContext = parent.context

        val view = LayoutInflater.from(mContext).inflate(R.layout.item_service, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val gasolinera = getItem(position)

        with(holder as ViewHolder) {
            binding.tvTituloCard.text = gasolinera.rotulo
            binding.tvDieselPrecio.text = gasolinera.precioGasoleoA
            binding.tvGasolinaPrecio.text = gasolinera.precioGasolina95E5

            val km = gasolinera.idEess?.let { distanciasKm[it] }
            binding.tvDistaciaCard.text = if (km != null) "%.1f Km".format(km) else "--"
            setListener(gasolinera)
        }
    }

    class GasolineraDiffCallback: DiffUtil.ItemCallback<Gasolinera>() {
        override fun areItemsTheSame(oldItem: Gasolinera, newItem: Gasolinera): Boolean {
            return oldItem.idEess == newItem.idEess
        }

        override fun areContentsTheSame(oldItem: Gasolinera, newItem: Gasolinera): Boolean {
            return oldItem == newItem
        }
    }
}