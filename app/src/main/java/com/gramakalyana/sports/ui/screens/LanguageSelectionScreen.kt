package com.gramakalyana.sports.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramakalyana.sports.ui.theme.GramaKalyanaSportsTheme

data class LanguageOption(
    val code: String,
    val nativeName: String,
    val englishName: String? = null
) {
    val displayText: String
        get() = if (englishName != null) "$nativeName ($englishName)" else nativeName
}

val availableLanguages = listOf(
    LanguageOption(code = "en", nativeName = "English"),
    LanguageOption(code = "kn", nativeName = "ಕನ್ನಡ", englishName = "Kannada"),
    LanguageOption(code = "tcy", nativeName = "ತುಳು", englishName = "Tulu"),
    LanguageOption(code = "hi", nativeName = "हिन्दी", englishName = "Hindi"),
    LanguageOption(code = "ml", nativeName = "മലയാളം", englishName = "Malayalam"),
    LanguageOption(code = "ta", nativeName = "தமிழ்", englishName = "Tamil"),
    LanguageOption(code = "te", nativeName = "తెలుగు", englishName = "Telugu"),
    LanguageOption(code = "mr", nativeName = "मराठी", englishName = "Marathi")
)

private val BackgroundOrangePrimary = Color(0xFFF57C00)
private val BackgroundOrangeDark = Color(0xFFE65100)
private val SubtitleNavy = Color(0xFF1E2749)
private val CardTextColor = Color(0xFF232B5D)

@Composable
fun LanguageSelectionScreen(
    onLanguageSelected: (LanguageOption) -> Unit
) {
    var selectedLanguageCode by remember { mutableStateOf("en") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BackgroundOrangePrimary,
                        BackgroundOrangeDark
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "Choose Your Language",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "ನಿಮ್ಮ ಭಾಷೆಯನ್ನು ಆರಿಸಿ",
                color = SubtitleNavy,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(40.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(availableLanguages) { language ->
                    LanguageCard(
                        language = language,
                        isSelected = selectedLanguageCode == language.code,
                        onClick = {
                            selectedLanguageCode = language.code
                            onLanguageSelected(language)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageCard(
    language: LanguageOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = if (isSelected) BorderStroke(2.dp, SubtitleNavy.copy(alpha = 0.6f)) else null,
        elevation = CardDefaults.cardElevation(
            defaultElevation = 6.dp,
            pressedElevation = 2.dp
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = language.displayText,
                color = CardTextColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    }
}

@Preview(
    name = "Language Selection Screen",
    showBackground = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
fun LanguageSelectionScreenPreview() {
    GramaKalyanaSportsTheme {
        LanguageSelectionScreen(onLanguageSelected = {})
    }
}
