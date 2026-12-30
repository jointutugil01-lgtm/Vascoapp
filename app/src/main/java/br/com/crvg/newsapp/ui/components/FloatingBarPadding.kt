package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val BottomBarHeight = 56.dp

@Composable
fun floatingBarBottomPadding(): Dp =
    BottomBarHeight + 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun screenContentPadding(): PaddingValues = PaddingValues(
    start = 16.dp, top = 16.dp, end = 16.dp, bottom = floatingBarBottomPadding()
)
