package com.garua.mascotatica.game

/**
 * Todas las frases del juego, fijas y sin internet.
 * Marcadores: {n} dueño, {c} comida de la especie, {o} o/a, {p} pasos de hoy,
 * {x} lo que escribió el dueño, {f} nombre de la mascota.
 */
object Frases {

    private class PorEstado(
        val feliz: List<String>,
        val hambre: List<String>,
        val aburrido: List<String>,
        val sucio: List<String>,
        val dormido: List<String>,
    )

    class Reacciones(
        val comida: String,
        val felicidad: String,
        val limpieza: String,
        val dormir: String,
        val fuera: String,
    )

    private val porEspecie: Map<EspecieId, PorEstado> = mapOf(
        EspecieId.PEREZOSO to PorEstado(
            feliz = listOf(
                "Pura vida, estoy chiva", "Tuanis el día, {n}", "Qué rica la sombrita",
                "Aquí colgado, sin prisa", "Todo tranqui en mi rama", "Qué vacilón la vida",
            ),
            hambre = listOf(
                "Diay, ¿y mi gallito?", "Tengo un hambre que no veo", "Me comería un casado entero",
                "¿Qué hay pa’ comer, {n}?", "Se me pegan las tripas",
            ),
            aburrido = listOf(
                "Qué aburrición, mae", "Diay {n}, ¿y si salimos?", "Más aburrido que un domingo",
                "Nada que hacer en esta rama", "Qué torta de día",
            ),
            sucio = listOf(
                "Huelo a perro mojado", "Tengo más barro que un potrero", "Ocupo un bañito, {n}",
                "Upe, ¿y el jabón?", "Ni los zancudos se me arriman",
            ),
            dormido = listOf(
                "Zzz… cinco minutitos más", "Zzz… soñando con gallo pinto", "Estoy jeteado, no moleste",
                "Zzz… qué rico el sueñito", "Zzz… pura vida…",
            ),
        ),
        EspecieId.ZOPILOTE to PorEstado(
            feliz = listOf(
                "Pura vida desde el techo", "Qué chiva el solazo", "Aquí vigilando el barrio",
                "Volando alto, {n}", "Tuanis la vista desde aquí",
            ),
            hambre = listOf(
                "Diay, ¿y el pollito?", "Huelo algo rico allá abajo", "Tengo un hambre de zopilote",
                "¿No sobró nada del almuerzo?", "Un huesito, aunque sea",
            ),
            aburrido = listOf(
                "Qué aburrición dar vueltas", "Ni un pollito a la vista", "Diay {n}, ¿vamos a volar?",
                "Este techo ya me aburrió", "Qué torta de día",
            ),
            sucio = listOf(
                "Hasta yo huelo feo, {n}", "Ocupo un charquito", "Tengo las plumas tiesas",
                "Mucho barro hasta pa’ mí", "Upe, ¿y el charco?",
            ),
            dormido = listOf(
                "Zzz… soñando con frito", "Zzz… en mi palito", "Estoy jeteado, no moleste",
                "Zzz… mañana sigo", "Zzz… qué rico el sereno",
            ),
        ),
        EspecieId.GATA to PorEstado(
            feliz = listOf(
                "Prrr, pura vida", "Qué chiva la ventanita", "Aquí, toda chineada",
                "Tuanis el solcito, {n}", "Miau, todo bien",
            ),
            hambre = listOf(
                "Diay, ¿y mi atún?", "Miau, el plato está vacío", "Me comería un pescadito",
                "¿Qué hay pa’ comer, {n}?", "Tengo un hambre feísima",
            ),
            aburrido = listOf(
                "Qué aburrición, mae", "Tráigame la bolita de lana", "Voy a botar algo de la mesa",
                "Diay {n}, juegue conmigo", "Ya me cansé de la caja",
            ),
            sucio = listOf(
                "Tengo el pelo hecho un nido", "Upe, ¿y el cepillo?", "Tengo motas por todo lado",
                "Ocupo una peinadita", "Qué despeinada, {n}",
            ),
            dormido = listOf(
                "Zzz… siestita sagrada", "Zzz… no me despierte", "Estoy jeteada, no moleste",
                "Zzz… soñando con atún", "Zzz… cinco minutitos más",
            ),
        ),
        EspecieId.RANA to PorEstado(
            feliz = listOf(
                "Croac, pura vida", "Qué chiva la lluvia", "Aquí, en mi hojita",
                "Tuanis la noche, {n}", "Croac, todo bien",
            ),
            hambre = listOf(
                "Diay, ¿y mis moscas?", "Un zancudito, porfa", "Tengo la panza vacía",
                "Croac, qué hambre", "Ni una mosca por aquí",
            ),
            aburrido = listOf(
                "Qué aburrición, mae", "Diay {n}, ¿brincamos?", "Esta hoja ya me aburrió",
                "Croac… nada que hacer", "Qué torta de noche",
            ),
            sucio = listOf(
                "Me estoy secando, {n}", "Ocupo agüita", "Tengo la piel tostada",
                "Upe, ¿y la lluvia?", "Qué calor tan feo",
            ),
            dormido = listOf(
                "Zzz… de día se duerme", "Zzz… en mi hojita", "Estoy jeteada, no moleste",
                "Zzz… soñando con moscas", "Zzz… croac…",
            ),
        ),
    )

    private val reaccionesEspecie: Map<EspecieId, Reacciones> = mapOf(
        EspecieId.PEREZOSO to Reacciones(
            "¡Qué rico ese gallito, {n}!", "¡Qué chiva el paseo!", "Ahora sí, todo chineado",
            "Buenas noches, {n}", "Diay, todavía no tengo sueño",
        ),
        EspecieId.ZOPILOTE to Reacciones(
            "¡Qué rico ese pollito, {n}!", "¡Qué chiva volar alto!", "¡Qué fresco el charco!",
            "Buenas noches, {n}", "Diay, todavía hay sol",
        ),
        EspecieId.GATA to Reacciones(
            "¡Qué rico ese atún, {n}!", "¡Qué chiva la bolita!", "Ahora sí, toda chineada",
            "A mi siestita, prrr", "La siesta es de 1 a 5, {n}",
        ),
        EspecieId.RANA to Reacciones(
            "¡Qué ricas las moscas, {n}!", "¡Qué chiva brincar!", "Ahh, qué rica el agüita",
            "Buenos días, me voy a dormir", "Diay, yo duermo de día",
        ),
    )

    fun reacciones(id: EspecieId): Reacciones = reaccionesEspecie.getValue(id)

    fun normal(id: EspecieId, estado: Estado): List<String> {
        val e = porEspecie.getValue(id)
        return when (estado) {
            Estado.FELIZ -> e.feliz
            Estado.HAMBRE -> e.hambre
            Estado.ABURRIDO -> e.aburrido
            Estado.SUCIO -> e.sucio
            Estado.DORMIDO -> e.dormido
            Estado.GRAVE -> e.hambre
        }
    }

    // ---- Quejas groseras (todas las especies) ----

    val quejaHambre40 = listOf(
        "{n}, ¿me va a dar {c} o qué? Tengo hambre, carajo",
        "Qué hambre más hijueputa, {n}",
        "Tengo las tripas pegadas, jueputa",
        "{n}, me muero de hambre y usted ni bola",
        "Diay {n}, ¿y la comida o qué mierda?",
    )
    val quejaHambre20 = listOf(
        "{n}, comemierda, ¡deme {c} ya!",
        "Jueputa {n}, ¿quiere que me muera de hambre?",
        "Qué dueño más inútil, ni comida me da",
        "{n}, si no me da {c}, me largo, carajo",
        "Me muero de hambre y usted bien tranquilo, {n}",
    )
    val quejaFelicidad40 = listOf(
        "Qué aburrición tan hijueputa, {n}",
        "{n}, sáqueme a pasear, carajo",
        "Diay {n}, ¿y el paseo o qué mierda?",
        "Esta vida es una mierda sin paseos",
        "Me aburro como un mueble, jueputa",
    )
    val quejaFelicidad20 = listOf(
        "{n}, inútil, ¡juegue conmigo!",
        "Me voy a morir de aburrición, comemierda",
        "Jueputa {n}, ni un paseo en todo el día",
        "Usted es el peor dueño del mundo, {n}",
        "Me tiene aquí como un trapo viejo, carajo",
    )
    val quejaLimpieza40 = listOf(
        "Huelo a mierda, {n}",
        "{n}, ocupo agua, que apesto",
        "Tengo más mugre que un caño, jueputa",
        "Diay {n}, ¿y el agua o qué?",
        "Apesto a perro muerto, {n}",
    )
    val quejaLimpieza20 = listOf(
        "{n}, comemierda, ¡ocupo agua ya!",
        "Huelo a mierda de chancho por su culpa, {n}",
        "Jueputa {n}, ni las moscas me aguantan",
        "Qué asco de vida, carajo, ¡agua!",
        "{n}, qué cochinada, ¿me va a dejar así?",
    )
    val muriendose = listOf(
        "{n}, me estoy muriendo, ¡ayúdeme, jueputa!",
        "Me voy a morir si no me atiende, {n}",
        "¿Me va a dejar morir así, comemierda?",
        "Auxilio, {n}… ya casi no puedo",
    )

    fun queja(b: Barra, fuerte: Boolean): List<String> = when (b) {
        Barra.HAMBRE -> if (fuerte) quejaHambre20 else quejaHambre40
        Barra.FELICIDAD -> if (fuerte) quejaFelicidad20 else quejaFelicidad40
        Barra.LIMPIEZA -> if (fuerte) quejaLimpieza20 else quejaLimpieza40
    }

    // ---- Darle de más ----

    val deMasComida = listOf(
        "¡Ya, {n}! Me va a reventar, jueputa",
        "¿Quiere que explote o qué, comemierda?",
        "No me cabe nada más, carajo",
    )
    val deMasFelicidad = listOf(
        "Ya me tiene cansad{o}, {n}, déjeme en paz",
        "¡Suficiente, jueputa, ya no más!",
        "Me va a matar de tanto ajetreo, carajo",
    )
    val deMasLimpieza = listOf(
        "¡Ya estoy limpi{o}, {n}! Me va a gastar",
        "Otra vez y me ahogo, jueputa",
        "¿Qué le pasa? ¡Ya estoy limpi{o}, carajo!",
    )

    fun deMas(b: Barra): List<String> = when (b) {
        Barra.HAMBRE -> deMasComida
        Barra.FELICIDAD -> deMasFelicidad
        Barra.LIMPIEZA -> deMasLimpieza
    }

    // ---- Pasos ----

    val pasosPocos = listOf(
        "{n}, apenas {p} pasos hoy, qué vergüenza",
        "{n}, jueputa, ¿va a caminar o se va a quedar echado?",
        "Usted camina menos que un perezoso, {n}",
        "{n}, mueva el culo, que yo también quiero salir",
        "Qué dueño más vago, {n}, solo {p} pasos",
    )
    val pasosMeta = listOf(
        "¡Qué chiva, {n}! Caminamos un montón",
        "{n}, {p} pasos, ¡qué máquina!",
    )

    // ---- Notas ----

    val notaNueva = listOf(
        "Anotado, {n}. Después no diga que se le olvidó",
        "¡Otra nota! Usted sí que tiene oficio, {n}",
        "Eso queda apuntado, mae",
    )
    val notaHecha = listOf(
        "¡Una menos, {n}! Qué máquina",
        "¡Eso! Tachado y listo, {n}",
        "Vea qué productivo, {n}",
    )
    val notasVacias = listOf(
        "Nada pendiente, {n}. Qué paz",
        "Sin notas. ¿Será que se le olvidó algo?",
    )
    val notasPendientes = listOf(
        "Tiene {k} pendiente(s), {n}. No se haga el loco",
        "{k} cosa(s) por hacer, {n}. Yo no las hago por usted",
    )

    // ---- Nombres y muerte ----

    const val PEDIR_DUENO = "Diay, ¿y usted cómo se llama?"
    val pedirNombreMascota = listOf(
        "Mucho gusto, {n}. ¿Y yo cómo me llamo?",
        "{n}, póngame un nombre, ¿sí?",
    )
    const val NOMBRE_NUEVO = "¡Me encanta, {n}! Ahora soy {f}"
    const val LIMITE_NOMBRE = "Ya me cambió el nombre 2 veces, {n}. Me quedo como {f}"
    const val NOMBRE_DE_MUERTO = "¡Ese nombre era de {f}, que en paz descanse! Póngame otro, {n}"
    const val MUERTE = "{f} se murió de abandono, {n}. Qué vergüenza"
    const val DESPERTAR = "¡Me despertó, jueputa! "
}
