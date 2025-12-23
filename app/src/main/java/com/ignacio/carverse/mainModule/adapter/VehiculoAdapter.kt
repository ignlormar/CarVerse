package com.ignacio.carverse.mainModule.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.ignacio.carverse.R
import com.ignacio.carverse.api.Vehiculo
import com.ignacio.carverse.databinding.ItemMainBinding
import com.ignacio.carverse.mainModule.listener.OnClickListener

class VehiculoAdapter(private val listener: OnClickListener): ListAdapter<Vehiculo, RecyclerView.ViewHolder>(VehiculoDiffCallback()) {
    private lateinit var mContext: Context

    inner class ViewHolder(view: View): RecyclerView.ViewHolder(view){
        val binding = ItemMainBinding.bind(view)

        fun setListener(vehiculo: Vehiculo){
            binding.root.setOnClickListener{
                listener.OnClickVehiculo(vehiculo.id, vehiculo.matricula)
            }
        }
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        mContext = parent.context

        val view = LayoutInflater.from(mContext).inflate(R.layout.item_main, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val vehiculo = getItem(position)

        with(holder as ViewHolder){
            binding.tvTituloCard.text = vehiculo.matricula
            binding.tvSubtituloCard.text = vehiculo.marca + " " + vehiculo.modelo
            Glide.with(mContext)
                .load(vehiculo.foto)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop()
                .into(binding.imgCard)
            setListener(vehiculo)
        }
    }

    class VehiculoDiffCallback: DiffUtil.ItemCallback<Vehiculo>(){
        override fun areItemsTheSame(oldItem: Vehiculo, newItem: Vehiculo): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Vehiculo, newItem: Vehiculo): Boolean {
            return oldItem == newItem
        }
    }
}