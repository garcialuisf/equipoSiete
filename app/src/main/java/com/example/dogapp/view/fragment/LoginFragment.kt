package com.example.dogapp.view.fragment

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentLoginBinding
import com.example.dogapp.viewmodel.AuthViewModel
import com.example.dogapp.viewmodel.AuthViewModel.EstadoLogin
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginFragment : Fragment() {

    private val authViewModel: AuthViewModel by viewModels()

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DataBindingUtil.inflate(inflater, R.layout.fragment_login, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ocultarActionBar()
        binding.btnLogin.setOnClickListener {
            authViewModel.iniciarSesion(
                binding.etLoginEmail.text.toString(),
                binding.etLoginPassword.text.toString(),
            )
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        observarCamposLogin()
    }

    private fun observarCamposLogin() = with(binding) {
        val tipografiaDeshabilitada = btnLogin.typeface
        val tipografiaHabilitada = Typeface.create(tipografiaDeshabilitada, Typeface.BOLD)

        fun actualizarBotones() {
            val camposDiligenciados =
                !etLoginEmail.text.isNullOrBlank() && !etLoginPassword.text.isNullOrBlank()
            val habilitados = camposDiligenciados &&
                authViewModel.estadoLogin.value != EstadoLogin.EN_CURSO
            btnLogin.isEnabled = habilitados
            btnRegister.isEnabled = habilitados
            btnLogin.typeface = if (habilitados) tipografiaHabilitada else tipografiaDeshabilitada
        }

        etLoginEmail.doAfterTextChanged { actualizarBotones() }
        etLoginPassword.doAfterTextChanged { actualizarBotones() }
        authViewModel.estadoLogin.observe(viewLifecycleOwner) { estado ->
            actualizarBotones()
            when (estado) {
                EstadoLogin.EXITOSO -> navegarAHome()
                EstadoLogin.ERROR -> {
                    if (authViewModel.consumirResultado() == EstadoLogin.ERROR) {
                        Toast.makeText(requireContext(), R.string.login_incorrecto, Toast.LENGTH_SHORT)
                            .show()
                    }
                }
                else -> Unit
            }
        }
        actualizarBotones()
    }

    private fun ocultarActionBar() {
        (activity as? AppCompatActivity)?.supportActionBar?.hide()
    }

    private fun navegarAHome() {
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.loginFragment) return

        if (authViewModel.consumirResultado() == EstadoLogin.EXITOSO) {
            navController.navigate(R.id.action_loginFragment_to_homeFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
