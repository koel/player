package phanan.koel.app.ui.components

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.sp

/** Server HTML as selectable text with a little extra line spacing, like the iOS app's. */
@Composable
fun HtmlText(html: String, modifier: Modifier = Modifier) {
    val text = remember(html) { AnnotatedString.fromHtml(html) }
    val style = MaterialTheme.typography.bodyLarge
    SelectionContainer(modifier) {
        Text(text, style = style.copy(lineHeight = (style.fontSize.value * 1.2f + 4f).sp))
    }
}
