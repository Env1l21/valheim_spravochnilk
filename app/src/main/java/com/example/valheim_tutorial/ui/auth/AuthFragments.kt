package com.example.valheim_tutorial.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.valheim_tutorial.R
import com.example.valheim_tutorial.data.Session
import com.example.valheim_tutorial.data.SessionStore
import com.example.valheim_tutorial.databinding.FragmentForgotPasswordBinding
import com.example.valheim_tutorial.databinding.FragmentLoginBinding
import com.example.valheim_tutorial.databinding.FragmentRegisterBinding
import kotlinx.coroutines.launch

/** Renders [AuthUiState] into the common error / progress views of an auth form. */
private fun Fragment.observeAuth(
    vm: AuthViewModel,
    error: TextView,
    progress: ProgressBar,
    onDone: (AuthUiState) -> Unit
) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.state.collect { s ->
                progress.visibility = if (s.loading) View.VISIBLE else View.GONE
                error.visibility = if (s.error != null) View.VISIBLE else View.GONE
                error.text = s.error
                if (s.done) {
                    vm.consumed()
                    onDone(s)
                }
            }
        }
    }
}

/** Leaves the auth flow for the main screen, removing auth screens from the back stack. */
private fun Fragment.openMain() {
    findNavController().navigate(
        R.id.mainFragment, null,
        NavOptions.Builder().setPopUpTo(R.id.loginFragment, true).build()
    )
}

/** Start screen: sign in, register, continue as guest or recover the password. */
class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val vm: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // Already signed in (or chose guest mode earlier): skip this screen.
        if (SessionStore.current(requireContext()) != Session.None) {
            openMain()
            return
        }
        binding.btnLogin.setOnClickListener {
            vm.login(binding.inputLogin.text.toString(), binding.inputPassword.text.toString())
        }
        binding.btnRegister.setOnClickListener { findNavController().navigate(R.id.action_login_to_register) }
        binding.btnForgot.setOnClickListener { findNavController().navigate(R.id.action_login_to_forgot) }
        binding.btnGuest.setOnClickListener { vm.continueAsGuest() }
        observeAuth(vm, binding.errorText, binding.progress) { openMain() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

/** New account: login, password twice and a recovery word. */
class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val vm: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnSubmit.setOnClickListener {
            vm.register(
                binding.inputLogin.text.toString().trim(),
                binding.inputPassword.text.toString(),
                binding.inputRepeat.text.toString(),
                binding.inputRecovery.text.toString()
            )
        }
        observeAuth(vm, binding.errorText, binding.progress) {
            Toast.makeText(requireContext(), R.string.auth_welcome, Toast.LENGTH_SHORT).show()
            openMain()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

/** Sets a new password after checking the recovery word. */
class ForgotPasswordFragment : Fragment() {
    private var _binding: FragmentForgotPasswordBinding? = null
    private val binding get() = _binding!!
    private val vm: AuthViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentForgotPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnSubmit.setOnClickListener {
            vm.resetPassword(
                binding.inputLogin.text.toString(),
                binding.inputRecovery.text.toString(),
                binding.inputPassword.text.toString(),
                binding.inputRepeat.text.toString()
            )
        }
        observeAuth(vm, binding.errorText, binding.progress) { s ->
            Toast.makeText(requireContext(), s.message, Toast.LENGTH_LONG).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
