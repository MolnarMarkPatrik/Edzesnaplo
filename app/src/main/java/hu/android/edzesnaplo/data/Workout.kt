package hu.android.edzesnaplo.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true)
    var id: Long? = null,
    var name: String,
    var weight: Int,
    var reps: Int,
    var category: Int, // 0: Felsőtest, 1: Láb, 2: Kardió
    var completed: Boolean
) : Serializable