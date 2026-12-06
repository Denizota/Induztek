package cl.duoc.induztek.ui.screen

import androidx.compose.runtime.Composable
import cl.duoc.induztek.data.remote.Sincronia

@Composable
fun versionSincronia(): Long = Sincronia.version

@Composable
fun errorSincronia(): String? = Sincronia.ultimoError

@Composable
fun estadoSincronia(): Boolean = Sincronia.enLinea

@Composable
fun sincronizandoSincronia(): Boolean = Sincronia.sincronizando