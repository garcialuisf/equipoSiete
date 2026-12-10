package com.example.dogapp.view.fragment

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.dogapp.R
import com.example.dogapp.databinding.FragmentLoginBinding
import com.example.dogapp.viewmodel.AuthViewModel
import com.example.dogapp.viewmodel.AuthViewModel.EstadoAuth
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
        binding.btnRegister.setOnClickListener {
            authViewModel.registrarUsuario(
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
                authViewModel.estadoAuth.value != EstadoAuth.EN_CURSO
            btnLogin.isEnabled = habilitados
            btnRegister.isEnabled = habilitados
            btnLogin.typeface = if (habilitados) tipografiaHabilitada else tipografiaDeshabilitada
        }

        etLoginEmail.doAfterTextChanged { actualizarBotones() }
        etLoginPassword.doAfterTextChanged { actualizarBotones() }
        authViewModel.estadoAuth.observe(viewLifecycleOwner) { estado ->
            actualizarBotones()
            when (estado) {
                EstadoAuth.LOGIN_EXITOSO, EstadoAuth.REGISTRO_EXITOSO -> navegarAHome()
                EstadoAuth.ERROR_LOGIN -> mostrarError(R.string.login_incorrecto)
                EstadoAuth.ERROR_REGISTRO -> mostrarError(R.string.login_error_registro)
                else -> Unit
            }
        }
        actualizarBotones()
    }

    private fun mostrarError(@StringRes mensaje: Int) {
        if (authViewModel.consumirResultado() != null) {
            Toast.makeText(requireContext(), mensaje, Toast.LENGTH_SHORT).show()
        }
    }

    private fun ocultarActionBar() {
        (activity as? AppCompatActivity)?.supportActionBar?.hide()
    }

    private fun navegarAHome() {
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.loginFragment) return

        when (authViewModel.consumirResultado()) {
            EstadoAuth.LOGIN_EXITOSO, EstadoAuth.REGISTRO_EXITOSO ->
                navController.navigate(R.id.action_loginFragment_to_homeFragment)
            else -> Unit
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
