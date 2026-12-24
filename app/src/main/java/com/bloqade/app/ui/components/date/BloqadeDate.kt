package com.bloqade.app.ui.components.date

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.bloqade.app.ui.theme.BloqadeType
import com.bloqade.app.ui.theme.bloqadeColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val stacked = DateTimeFormatter.ofPattern("EEEE\ndd\nMMM", Locale.ENGLISH)
private val spoken = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)

internal fun dateLines(date: LocalDate) = date.format(stacked).uppercase(Locale.ENGLISH)

@Composable
fun BloqadeDate(date: LocalDate, modifier: Modifier = Modifier) {
    Text(dateLines(date), modifier.clearAndSetSemantics { contentDescription = date.format(spoken) },
        color = bloqadeColors.text, textAlign = TextAlign.Left,
        style = BloqadeType.date.copy(textDirection = TextDirection.Ltr), softWrap = false)
}
