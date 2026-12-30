package br.com.crvg.newsapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import br.com.crvg.newsapp.data.repository.RemoteImageRepository

/** Nulo em testes e prévias: os componentes mostram a versão sem internet. */
val LocalRemoteImages = staticCompositionLocalOf<RemoteImageRepository?> { null }

/** Mostra o endereço já conhecido e, em seguida, o atualizado. Uma falha mantém o anterior. */
@Composable
fun rememberRemoteImage(
    id: String,
    cached: RemoteImageRepository.() -> String?,
    load: suspend RemoteImageRepository.() -> String?
): String? {
    val images = LocalRemoteImages.current
    var url by remember(images, id) { mutableStateOf(images?.cached()) }
    LaunchedEffect(images, id) { images?.load()?.let { url = it } }
    return url
}
