package hu.android.edzesnaplo

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import hu.android.edzesnaplo.adapter.WorkoutAdapter
import hu.android.edzesnaplo.data.AppDatabase
import hu.android.edzesnaplo.data.Workout
import hu.android.edzesnaplo.databinding.ActivityMainBinding
import hu.android.edzesnaplo.databinding.DialogWorkoutBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: WorkoutAdapter
    private lateinit var db: AppDatabase

    private val categories = listOf("Felsőtest", "Láb", "Kardió")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabase.getInstance(this)

        setupRecyclerView()
        loadWorkouts()

        binding.fabAdd.setOnClickListener {
            showWorkoutDialog(null)
        }
    }

    private fun setupRecyclerView() {
        adapter = WorkoutAdapter(
            onEditClick = { workout ->
                showWorkoutDialog(workout)
            },
            onDeleteClick = { workout ->
                confirmDelete(workout)
            },
            onCheckedChange = { workout, isChecked ->
                workout.completed = isChecked
                updateWorkoutInDb(workout)
            }
        )

        binding.recyclerWorkouts.layoutManager = LinearLayoutManager(this)
        binding.recyclerWorkouts.adapter = adapter
    }

    private fun loadWorkouts() {
        lifecycleScope.launch(Dispatchers.IO) {
            val list = db.workoutDao().getAllWorkouts()
            withContext(Dispatchers.Main) {
                adapter.submitList(list)
            }
        }
    }

    private fun showWorkoutDialog(workoutToEdit: Workout?) {
        val dialogBinding = DialogWorkoutBinding.inflate(layoutInflater)

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )
        dialogBinding.spinnerCategory.adapter = spinnerAdapter

        val isEditing = workoutToEdit != null
        if (isEditing && workoutToEdit != null) {
            dialogBinding.spinnerCategory.setSelection(workoutToEdit.category)
            dialogBinding.etWorkoutName.setText(workoutToEdit.name)
            dialogBinding.etWeight.setText(workoutToEdit.weight.toString())
            dialogBinding.etReps.setText(workoutToEdit.reps.toString())
            dialogBinding.cbDialogCompleted.isChecked = workoutToEdit.completed
        }

        AlertDialog.Builder(this)
            .setTitle(if (isEditing) "Gyakorlat módosítása" else "Új gyakorlat felvitele")
            .setView(dialogBinding.root)
            .setPositiveButton("Mentés", null)
            .setNegativeButton("Mégse", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val name = dialogBinding.etWorkoutName.text.toString().trim()
                        val weightStr = dialogBinding.etWeight.text.toString().trim()
                        val repsStr = dialogBinding.etReps.text.toString().trim()

                        // 1. Név ellenőrzése
                        if (name.isEmpty()) {
                            dialogBinding.etWorkoutName.error = "Add meg a gyakorlat nevét!"
                            return@setOnClickListener
                        }

                        // 2. Súly ellenőrzése (szám-e és nem negatív-e)
                        val weight = weightStr.toIntOrNull()
                        if (weight == null || weight < 0) {
                            dialogBinding.etWeight.error = "Érvényes, nem negatív számot adj meg!"
                            return@setOnClickListener
                        }

                        // 3. Ismétlésszám ellenőrzése (pozitív egész szám-e)
                        val reps = repsStr.toIntOrNull()
                        if (reps == null || reps <= 0) {
                            dialogBinding.etReps.error = "Adj meg egy 0-nál nagyobb egész számot!"
                            return@setOnClickListener
                        }

                        val category = dialogBinding.spinnerCategory.selectedItemPosition
                        val completed = dialogBinding.cbDialogCompleted.isChecked

                        lifecycleScope.launch(Dispatchers.IO) {
                            // 4. Duplikáció-ellenőrzés (csak új felvitelnél, vagy ha megváltozott a név)
                            val isSameNameAsBefore = isEditing && workoutToEdit?.name.equals(name, ignoreCase = true)
                            if (!isSameNameAsBefore) {
                                val existingCount = db.workoutDao().countWorkoutsByName(name)
                                if (existingCount > 0) {
                                    withContext(Dispatchers.Main) {
                                        dialogBinding.etWorkoutName.error = "Ilyen nevű gyakorlat már szerepel a listában!"
                                    }
                                    return@launch
                                }
                            }

                            if (isEditing && workoutToEdit != null) {
                                workoutToEdit.name = name
                                workoutToEdit.weight = weight
                                workoutToEdit.reps = reps
                                workoutToEdit.category = category
                                workoutToEdit.completed = completed
                                db.workoutDao().updateWorkout(workoutToEdit)
                            } else {
                                val newWorkout = Workout(
                                    name = name,
                                    weight = weight,
                                    reps = reps,
                                    category = category,
                                    completed = completed
                                )
                                db.workoutDao().insertWorkout(newWorkout)
                            }

                            val updatedList = db.workoutDao().getAllWorkouts()
                            withContext(Dispatchers.Main) {
                                adapter.submitList(updatedList)
                                Toast.makeText(
                                    this@MainActivity,
                                    if (isEditing) "Sikeres módosítás!" else "Gyakorlat sikeresen rögzítve!",
                                    Toast.LENGTH_SHORT
                                ).show()
                                dismiss()
                            }
                        }
                    }
                }
                show()
            }
    }

    private fun updateWorkoutInDb(workout: Workout) {
        lifecycleScope.launch(Dispatchers.IO) {
            db.workoutDao().updateWorkout(workout)
            loadWorkouts()
        }
    }

    private fun confirmDelete(workout: Workout) {
        AlertDialog.Builder(this)
            .setTitle("Gyakorlat törlése")
            .setMessage("Biztosan törlöd ezt a gyakorlatot: ${workout.name}?")
            .setPositiveButton("Törlés") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    db.workoutDao().deleteWorkout(workout)
                    loadWorkouts()
                }
                Toast.makeText(this, "Törölve!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Mégse", null)
            .show()
    }
}