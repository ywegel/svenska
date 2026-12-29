package de.ywegel.svenska.ui.common

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// AI generated test for rememberColumnScaffoldInsets
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Config.TARGET_SDK])
class ColumnScaffoldInsetsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the content moves up when the top bar shrinks`() {
        // Given
        var topBarHeight by mutableStateOf(112.dp)
        composeRule.setContent {
            Scaffold(topBar = { Spacer(Modifier.height(topBarHeight)) }) { scaffoldPadding ->
                Box(Modifier.padding(rememberColumnScaffoldInsets(scaffoldPadding, topPadding = 8.dp))) {
                    Text("Content")
                }
            }
        }
        composeRule.onNodeWithText("Content").assertTopPositionInRootIsEqualTo(120.dp)

        // When
        topBarHeight = 64.dp

        // Then
        composeRule.onNodeWithText("Content").assertTopPositionInRootIsEqualTo(72.dp)
    }
}
