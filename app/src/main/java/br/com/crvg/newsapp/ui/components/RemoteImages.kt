package br.com.crvg.newsapp.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import br.com.crvg.newsapp.data.repository.RemoteImageRepository

/** Nulo em testes e prévias: os componentes mostram a versão sem internet. */
val LocalRemoteImages = staticCompositionLocalOf<RemoteImageRepository?> { null }
