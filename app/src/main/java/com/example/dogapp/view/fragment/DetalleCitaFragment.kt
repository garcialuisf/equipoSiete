package com.example.dogapp.view.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentDetalleCitaBinding
import com.example.dogapp.viewmodel.CitaViewModel
import com.example.dogapp.viewmodel.CitaViewModel.EstadoDetalle
import com.example.dogapp.viewmodel.CitaViewModel.EstadoEliminacion
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DetalleCitaFragment : Fragment() {

    private val citaViewModel: CitaViewModel by viewModels()

    private var _binding: FragmentDetalleCitaBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DataBindingUtil.inflate(inflater, R.layout.fragment_detalle_cita, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.toolbar.volver.setOnClickListener { volverAHome() }

        val citaId = arguments?.getString("citaId").orEmpty()
        citaViewModel.citaSeleccionada.observe(viewLifecycleOwner) { cita ->
            val citaActual = cita?.takeIf { it.id == citaId }
            binding.cita = citaActual
            actualizarBotonEliminar()
            mostrarImagenMascota(citaActual?.imagenUrl)
        }
        citaViewModel.estadoDetalle.observe(viewLifecycleOwner) { estado ->
            binding.toolbar.titulo = when (estado) {
                EstadoDetalle.CARGANDO -> getString(R.string.detalle_cita_cargando)
                EstadoDetalle.NO_DISPONIBLE -> getString(R.string.detalle_cita_no_disponible)
                EstadoDetalle.ERROR -> getString(R.string.detalle_cita_carga_error)
                EstadoDetalle.LISTA -> binding.cita?.nombreMascota
                    ?: getString(R.string.detalle_cita_no_disponible)
            }
        }
        binding.fabEditarCita.setOnClickListener { abrirEditarCita(citaId) }
        configurarEliminacion(citaId)
        if (citaViewModel.estadoEliminacion.value == EstadoEliminacion.INICIAL) {
            citaViewModel.cargarCita(citaId)
        }
    }

    private fun configurarEliminacion(citaId: String) {
        binding.fabEliminarCita.setOnClickListener {
            val cita = binding.cita?.takeIf { it.id == citaId } ?: return@setOnClickListener
            if (findNavController().currentDestination?.id != R.id.detalleCitaFragment) {
                return@setOnClickListener
            }
            citaViewModel.eliminarCita(cita.id)
        }
        citaViewModel.estadoEliminacion.observe(viewLifecycleOwner) { estado ->
            val accionesHabilitadas = estado == EstadoEliminacion.INICIAL
            actualizarBotonEliminar()
            binding.fabEditarCita.isEnabled = accionesHabilitadas
            when (estado) {
                EstadoEliminacion.ELIMINADA -> {
                    citaViewModel.consumirResultadoEliminacion()
                    volverAHome()
                }
                EstadoEliminacion.NO_DISPONIBLE ->
                    mostrarErrorEliminacion(R.string.detalle_cita_eliminar_no_disponible)
                EstadoEliminacion.ERROR ->
                    mostrarErrorEliminacion(R.string.detalle_cita_eliminar_error)
                else -> Unit
            }
        }
    }

    private fun actualizarBotonEliminar() {
        binding.fabEliminarCita.isEnabled = binding.cita != null &&
            citaViewModel.estadoEliminacion.value == EstadoEliminacion.INICIAL
    }

    private fun abrirEditarCita(citaId: String) {
        if (citaViewModel.estadoEliminacion.value != EstadoEliminacion.INICIAL) return
        val cita = citaViewModel.citaSeleccionada.value?.takeIf { it.id == citaId } ?: return
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.detalleCitaFragment) return

        val argumentos = Bundle().apply { putString("citaId", cita.id) }
        navController.navigate(R.id.action_detalleCitaFragment_to_editarCitaFragment, argumentos)
    }

    private fun mostrarErrorEliminacion(mensaje: Int) {
        citaViewModel.consumirResultadoEliminacion()
        Toast.makeText(requireContext(), mensaje, Toast.LENGTH_SHORT).show()
    }

    private fun mostrarImagenMascota(imagenUrl: String?) {
        val imagenMascota = binding.ivDetalleMascota
        binding.cardImagenMascota.isVisible = imagenUrl != null

        if (imagenUrl == null) {
            Glide.with(this).clear(imagenMascota)
            return
        }

        Glide.with(this)
            .load(imagenUrl.takeIf { it.isNotBlank() })
            .fitCenter()
            .placeholder(R.drawable.ic_cita_mascota_placeholder)
            .fallback(R.drawable.ic_cita_mascota_placeholder)
            .error(R.drawable.ic_cita_mascota_placeholder)
            .into(imagenMascota)
    }

    private fun volverAHome() {
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.detalleCitaFragment) return

        if (!navController.popBackStack(R.id.homeFragment, false)) {
            navController.navigate(R.id.action_detalleCitaFragment_to_homeFragment)
        }
    }

    override fun onDestroyView() {
        Glide.with(this).clear(binding.ivDetalleMascota)
        super.onDestroyView()
        _binding = null
    }
}
