package com.ellisjfrank.keynavforall.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.ellisjfrank.keynavforall.ui.commonui.ListScreen
import com.ellisjfrank.keynavforall.ui.commonui.ListText
import kotlinx.serialization.Serializable

@Serializable
data object HomeScreen: NavKey

@Composable
fun Home() {
    ListScreen("Key Nav 4 All") {
        ListText("Service enabled: no")
    }
}