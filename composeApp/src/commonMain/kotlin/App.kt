@file:OptIn(ExperimentalFoundationApi::class)

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun App(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier
) {
    MaterialTheme {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.background
        ) {
            LinedTextEditor(
                textFieldState = textFieldState,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
