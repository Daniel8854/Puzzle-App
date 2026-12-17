package co.edu.univalle.puzzle.dominio.duelo

/** Cómo van mis duelos terminados contra un amigo concreto (perfil del amigo). */
data class CaraACara(val ganados: Int = 0, val empates: Int = 0, val perdidos: Int = 0) {
    val total: Int get() = ganados + empates + perdidos

    companion object {
        /** Cuenta solo los duelos finalizados entre [yo] y [amigo] que tienen resultado. */
        fun entre(duelos: List<Duelo>, yo: String, amigo: String): CaraACara {
            var g = 0
            var e = 0
            var p = 0
            duelos.filter {
                it.estado == EstadoDuelo.FINALIZADO &&
                    ((it.retador == yo && it.retado == amigo) || (it.retador == amigo && it.retado == yo))
            }.forEach {
                when (it.ganador) {
                    yo -> g++
                    amigo -> p++
                    ReglasDuelo.EMPATE -> e++
                }
            }
            return CaraACara(g, e, p)
        }
    }
}
