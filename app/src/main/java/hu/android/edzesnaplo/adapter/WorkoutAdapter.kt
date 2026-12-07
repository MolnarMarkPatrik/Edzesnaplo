package hu.android.edzesnaplo.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import hu.android.edzesnaplo.data.Workout
import hu.android.edzesnaplo.databinding.ItemWorkoutBinding

class WorkoutAdapter(
    private val onEditClick: (Workout) -> Unit,
    private val onDeleteClick: (Workout) -> Unit,
    private val onCheckedChange: (Workout, Boolean) -> Unit
) : RecyclerView.Adapter<WorkoutAdapter.WorkoutViewHolder>() {

    private var workouts: List<Workout> = emptyList()

    inner class WorkoutViewHolder(val binding: ItemWorkoutBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkoutViewHolder {
        val binding = ItemWorkoutBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return WorkoutViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WorkoutViewHolder, position: Int) {
        val workout = workouts[position]
        with(holder.binding) {
            tvName.text = workout.name
            tvDetails.text = "${workout.weight} kg • ${workout.reps} ismétlés"

            // Kategória szöveg és szín beállítása
            when (workout.category) {
                0 -> {
                    tvCategory.text = "Felsőtest"
                    tvCategory.setBackgroundColor(Color.parseColor("#E3F2FD"))
                    tvCategory.setTextColor(Color.parseColor("#1565C0"))
                }
                1 -> {
                    tvCategory.text = "Láb"
                    tvCategory.setBackgroundColor(Color.parseColor("#E8F5E9"))
                    tvCategory.setTextColor(Color.parseColor("#2E7D32"))
                }
                else -> {
                    tvCategory.text = "Kardió"
                    tvCategory.setBackgroundColor(Color.parseColor("#FFF3E0"))
                    tvCategory.setTextColor(Color.parseColor("#EF6C00"))
                }
            }

            // Pipa beállítása (először töröljük a régi figyelőt, hogy görgetéskor ne fusson le feleslegesen)
            cbCompleted.setOnCheckedChangeListener(null)
            cbCompleted.isChecked = workout.completed
            cbCompleted.setOnCheckedChangeListener { _, isChecked ->
                onCheckedChange(workout, isChecked)
            }

            btnEdit.setOnClickListener { onEditClick(workout) }
            btnDelete.setOnClickListener { onDeleteClick(workout) }
        }
    }

    override fun getItemCount(): Int = workouts.size

    fun submitList(newWorkouts: List<Workout>) {
        workouts = newWorkouts
        notifyDataSetChanged()
    }
}