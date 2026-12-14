package com.ellisjfrank.keynavforall.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import com.ellisjfrank.keynavforall.commonui.ListScreen
import com.ellisjfrank.keynavforall.commonui.ListText
import kotlinx.serialization.Serializable

@Serializable
data object HomeScreen: NavKey

@Composable
fun Home() {
    ListScreen("Key Nav 4 All") {
        ListText("Service enabled: no")
    }
}