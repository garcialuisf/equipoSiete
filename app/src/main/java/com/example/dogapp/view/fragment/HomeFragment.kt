package com.example.dogapp.view.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentHomeBinding
import com.example.dogapp.view.adapter.CitaAdapter
import com.example.dogapp.viewmodel.CitaViewModel
import com.example.dogapp.viewmodel.CitaViewModel.EstadoLista
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private val citaViewModel: CitaViewModel by viewModels()

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DataBindingUtil.inflate(inflater, R.layout.fragment_home, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarSalidaAlEscritorio()
        configurarListaCitas()
        configurarBotonNuevaCita()
        citaViewModel.cargarCitas()
    }

    private fun configurarBotonNuevaCita() {
        binding.fabNuevaCita.setOnClickListener {
            val navController = findNavController()
            if (navController.currentDestination?.id == R.id.homeFragment) {
                navController.navigate(R.id.action_homeFragment_to_nuevaCitaFragment)
            }
        }
    }

    private fun configurarListaCitas() {
        binding.rvCitas.layoutManager = LinearLayoutManager(requireContext())
        val adapter = CitaAdapter(::abrirDetalleCita)
        binding.rvCitas.adapter = adapter
        citaViewModel.listaCitas.observe(viewLifecycleOwner) { citas ->
            adapter.submitList(citas.orEmpty())
        }
        binding.reintentarCitas.setOnClickListener { citaViewModel.cargarCitas() }
        citaViewModel.estadoLista.observe(viewLifecycleOwner) { estado ->
            binding.rvCitas.isVisible = estado == EstadoLista.LISTA
            binding.progresoCitas.isVisible = estado == EstadoLista.CARGANDO
            binding.estadoCitas.isVisible = estado == EstadoLista.VACIA || estado == EstadoLista.ERROR
            binding.reintentarCitas.isVisible = estado == EstadoLista.ERROR
            if (estado == EstadoLista.VACIA || estado == EstadoLista.ERROR) {
                binding.estadoCitas.setText(
                    if (estado == EstadoLista.VACIA) R.string.home_citas_vacias
                    else R.string.home_citas_error,
                )
            }
        }
    }

    private fun abrirDetalleCita(citaId: String) {
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.homeFragment) {
            val argumentos = Bundle().apply { putString("citaId", citaId) }
            navController.navigate(R.id.action_homeFragment_to_detalleCitaFragment, argumentos)
        }
    }

    private fun configurarSalidaAlEscritorio() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    requireActivity().moveTaskToBack(true)
                }
            }
        )
    }

    override fun onDestroyView() {
        binding.rvCitas.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
