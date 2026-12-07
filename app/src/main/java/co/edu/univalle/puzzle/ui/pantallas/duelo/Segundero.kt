package co.edu.univalle.puzzle.ui.pantallas.duelo

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Un pulso por segundo para las cuentas regresivas de los duelos. Las pruebas usan uno propio. */
fun cadaSegundo(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(1_000)
    }
}
