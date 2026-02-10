package com.example.todolist

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: TaskAdapter
    private val taskList = mutableListOf<Task>()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val textUserName = findViewById<TextView>(R.id.textUserName)
        val buttonAdd = findViewById<ImageButton>(R.id.buttonAdd)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)

        val uid = auth.currentUser?.uid ?: return

        adapter = TaskAdapter(taskList) { task ->
            db.collection("tasks")
                .document(uid)
                .collection("userTasks")
                .document(task.id)
                .delete()
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        if (uid == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        // Fetch username
        db.collection("users").document(uid).get()
            .addOnSuccessListener {
                val name = it.getString("name") ?: "User"
                textUserName.text = "Welcome $name"
            }

        // Add task using dialog (matches new UI)
        buttonAdd.setOnClickListener {

            val editText = EditText(this)

            AlertDialog.Builder(this)
                .setTitle("Add Task")
                .setView(editText)
                .setPositiveButton("Add") { _, _ ->

                    val task = editText.text.toString()

                    if (task.isNotEmpty()) {
                        db.collection("tasks")
                            .document(uid)
                            .collection("userTasks")
                            .add(hashMapOf("task" to task))
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Realtime listener
        db.collection("tasks")
            .document(uid)
            .collection("userTasks")
            .addSnapshotListener { value, _ ->

                taskList.clear()

                value?.documents?.forEach { doc ->
                    val text = doc.getString("task")
                    if (text != null) {
                        taskList.add(Task(doc.id, text))
                    }
                }

                adapter.notifyDataSetChanged()
            }

    }
}
