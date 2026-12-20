package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FindReplace
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FileRepository
import com.example.data.NexFileItem
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.launch

@Composable
fun CodeEditorScreen(
    item: NexFileItem,
    repository: FileRepository,
    onBack: () -> Unit,
    onPreviewHtml: (NexFileItem) -> Unit,
    onMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()

    var text by remember { mutableStateOf("") }
    var isLoaded by remember { mutableStateOf(false) }
    var isDirty by remember { mutableStateOf(false) }
    var wordWrap by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(13.5f) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    LaunchedEffect(item.path) {
        val loaded = repository.readTextFile(item)
        text = loaded
        isLoaded = true
    }

    val isHtml = item.extension.lowercase() in setOf("html", "htm")
    val syntaxTransformation = remember { SyntaxHighlightTransformation() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1019))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Toolbar
        Surface(
            color = Color(0xFF0F1B28),
            border = BorderStroke(0.5.dp, Color(0xFF1F384D))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name + if (isDirty) " •" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${text.lines().size} lines • ${item.extension.uppercase().ifBlank { "TXT" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(text)
                            text = undoStack.removeAt(undoStack.lastIndex)
                            isDirty = true
                        }
                    },
                    enabled = undoStack.isNotEmpty()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.cd_undo), tint = if (undoStack.isNotEmpty()) Color.White else Color.Gray)
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(text)
                            text = redoStack.removeAt(redoStack.lastIndex)
                            isDirty = true
                        }
                    },
                    enabled = redoStack.isNotEmpty()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = stringResource(R.string.cd_redo), tint = if (redoStack.isNotEmpty()) Color.White else Color.Gray)
                }
                IconButton(onClick = { showFindBar = !showFindBar }) {
                    Icon(Icons.Outlined.FindReplace, contentDescription = "Find and replace", tint = if (showFindBar) NeonCyan else Color.White)
                }
                if (isHtml) {
                    IconButton(onClick = {
                        scope.launch {
                            repository.writeTextFile(item, text)
                            isDirty = false
                            onPreviewHtml(item)
                        }
                    }) {
                        Icon(Icons.Outlined.Language, contentDescription = stringResource(R.string.cd_preview_html), tint = CyberEmerald)
                    }
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            val ok = repository.writeTextFile(item, text)
                            if (ok) {
                                isDirty = false
                                onMessage("Saved ${item.name}")
                            } else {
                                onMessage("Unable to save file")
                            }
                        }
                    },
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = stringResource(R.string.cd_save), tint = NeonCyan)
                }
            }
        }

        // Find & Replace Bar
        AnimatedVisibility(visible = showFindBar) {
            Surface(color = Color(0xFF102030)) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text("Find…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showFindBar = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close find bar", tint = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("Replace with…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (findQuery.isNotEmpty() && text.contains(findQuery)) {
                                    undoStack.add(text)
                                    text = text.replace(findQuery, replaceQuery)
                                    isDirty = true
                                    onMessage("Replaced all occurrences")
                                }
                            }
                        ) {
                            Text("Replace All")
                        }
                    }
                }
            }
        }

        // Main Editor with Line Numbers
        val vScroll = rememberScrollState()
        val hScroll = rememberScrollState()
        val lineCount = remember(text) { text.lines().size.coerceAtLeast(1) }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(vScroll)
                .padding(vertical = 8.dp)
        ) {
            // Gutter line numbers
            Column(
                modifier = Modifier
                    .background(Color(0xFF0D1520))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.End
            ) {
                for (i in 1..lineCount) {
                    Text(
                        text = i.toString(),
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.48f).sp,
                            color = Color(0xFF4F6B82)
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (wordWrap) Modifier else Modifier.horizontalScroll(hScroll))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                if (isLoaded) {
                    BasicTextField(
                        value = text,
                        onValueChange = { next ->
                            if (next != text) {
                                if (undoStack.size > 40) undoStack.removeAt(0)
                                undoStack.add(text)
                                redoStack.clear()
                                text = next
                                isDirty = true
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.48f).sp,
                            color = Color(0xFFEAF4FF)
                        ),
                        cursorBrush = SolidColor(NeonCyan),
                        visualTransformation = syntaxTransformation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("code_editor_input")
                    )
                }
            }
        }

        // Bottom Editor Status & Utility Bar
        Surface(color = Color(0xFF0F1B28)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { wordWrap = !wordWrap }) {
                    Icon(Icons.Outlined.WrapText, contentDescription = "Toggle word wrap", tint = if (wordWrap) NeonCyan else Color(0xFF8AA4B8))
                }
                IconButton(onClick = { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }) {
                    Text("A−", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
                Icon(Icons.Outlined.FormatSize, contentDescription = null, tint = Color(0xFF8AA4B8))
                IconButton(onClick = { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(22f) }) {
                    Text("A+", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "${text.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8AA4B8)
                )
            }
        }
    }
}

private class SyntaxHighlightTransformation : VisualTransformation {
    private val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when",
        "for", "while", "import", "package", "public", "private", "protected", "static",
        "void", "final", "const", "let", "function", "async", "await", "true", "false", "null",
        "def", "from", "try", "catch", "finally", "override", "data", "sealed", "enum"
    )
    private val tokenRegex = Regex("""(//[^\n]*|/\*[\s\S]*?\*/|"[^"]*"|'[^']*'|</?[a-zA-Z][a-zA-Z0-9-]*|\b[a-zA-Z_][a-zA-Z0-9_]*\b|\b\d+(\.\d+)?\b)""")

    override fun filter(text: AnnotatedString): TransformedText {
        val highlighted = buildAnnotatedString {
            append(text.text)
            tokenRegex.findAll(text.text).forEach { match ->
                val token = match.value
                val style = when {
                    token.startsWith("//") || token.startsWith("/*") -> SpanStyle(color = Color(0xFF607B91))
                    token.startsWith("\"") || token.startsWith("'") -> SpanStyle(color = Color(0xFF39FF14))
                    token.startsWith("<") -> SpanStyle(color = Color(0xFF00F5D4), fontWeight = FontWeight.Medium)
                    token in keywords -> SpanStyle(color = Color(0xFFB388FF), fontWeight = FontWeight.SemiBold)
                    token.firstOrNull()?.isDigit() == true -> SpanStyle(color = Color(0xFFFFB74D))
                    else -> null
                }
                if (style != null) {
                    addStyle(style, match.range.first, match.range.last + 1)
                }
            }
        }
        return TransformedText(highlighted, OffsetMapping.Identity)
    }
}
