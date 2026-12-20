package de.ywegel.svenska.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import de.ywegel.svenska.ui.theme.Spacings

/**
 * A fixed ModalBottomSheet, that the user can't dismiss by himself. It has no draghandle and must be closed
 * programmatically
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FixedModalBottomSheet(
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        containerColor = containerColor,
        onDismissRequest = { /* Modal should not be hideable */ },
        dragHandle = null,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false), // Modal should not be hideable
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = {
                // Modal should not be hideable
                it != SheetValue.Hidden
            },
        ),
    ) {
        Column(
            Modifier
                .padding(top = Spacings.xl, bottom = Spacings.s)
                .navigationBarsPadding(),
        ) {
            content()
        }
    }
}
