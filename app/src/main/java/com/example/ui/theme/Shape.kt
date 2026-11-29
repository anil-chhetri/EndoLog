package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// UX-UI-GUIDE §2.3: 16dp large cards, 12dp small cards/buttons, 999dp chips.
val EndoLogShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
  )

val EndoLogChipShape = RoundedCornerShape(999.dp)
val EndoLogButtonShape = RoundedCornerShape(12.dp)
