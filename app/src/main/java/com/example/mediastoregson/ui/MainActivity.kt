package com.example.mediastoregson.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mediastoregson.R
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.activity.result.contract.ActivityResultContracts

import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var userViewModel: UserViewModel
    private lateinit var userAdapter: UserAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inisialisasi Repository dan ViewModel
        val repository = UserRepository(applicationContext)
        val factory = UserViewModelFactory(repository)

        userViewModel = ViewModelProvider(
            this,
            factory
        )[UserViewModel::class.java]

        // Inisialisasi Adapter
        userAdapter = UserAdapter(
            onEdit = { user ->
                editUser(user)
            },
            onDelete = { user ->
                deleteUser(user)
            }
        )

        // Konfigurasi RecyclerView
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = userAdapter
        }

        // Mengamati perubahan data
        userViewModel.users.observe(this) { users ->
            userAdapter.submitList(users.toList())
        }

        // Tombol Tambah / Update
        binding.btnAdd.setOnClickListener {
            saveUser()
        }

        // Export JSON
        val exportLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            uri?.let {
                userViewModel.exportToUri(it)

                Toast.makeText(
                    this,
                    "Data berhasil diekspor",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch("users.json")
        }

        // Import JSON
        val importLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            uri?.let {
                userViewModel.importFromUri(it)

                Toast.makeText(
                    this,
                    "Data berhasil diimpor",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "*/*"))
        }

        // Memuat data
        userViewModel.loadUsers()
    }

    private fun saveUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val idText = binding.etId.text.toString().trim()

        if (name.isEmpty()) {
            binding.etName.error = "Nama tidak boleh kosong"
            binding.etName.requestFocus()
            return
        }

        if (email.isEmpty()) {
            binding.etEmail.error = "Email tidak boleh kosong"
            binding.etEmail.requestFocus()
            return
        }

        val id = if (idText.isNotEmpty()) {
            idText
        } else {
            val nextId = (userViewModel.users.value
                ?.mapNotNull { it.id.toIntOrNull() }
                ?.maxOrNull() ?: 0) + 1

            nextId.toString()
        }

        val user = User(
            id = id,
            name = name,
            email = email
        )

        userViewModel.addOrUpdate(user)

        clearForm()

        Toast.makeText(
            this,
            "Data berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun editUser(user: User) {
        binding.etId.setText(user.id.toString())
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)

        binding.btnAdd.text = "Update"
    }

    private fun deleteUser(user: User) {
        userViewModel.deleteUser(user)

        if (binding.etId.text.toString() == user.id.toString()) {
            clearForm()
        }

        Toast.makeText(
            this,
            "Data berhasil dihapus",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun clearForm() {
        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()

        binding.btnAdd.text = getString(R.string.add)
    }
}