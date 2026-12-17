package com.garua.mascotatica

import android.app.Application
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.garua.mascotatica.data.Guardado
import com.garua.mascotatica.game.ActividadesDia
import com.garua.mascotatica.game.EspecieId
import com.garua.mascotatica.game.Mascota
import com.garua.mascotatica.game.Nota
import com.garua.mascotatica.game.Partida
import com.garua.mascotatica.widget.AccionesWidget
import com.garua.mascotatica.widget.WidgetMascotica
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Prueba el widget "como si lo tocaran": se dibuja, se toca un botón, se ejecuta lo que el botón
 * manda y se comprueba que cambió la partida y que el widget se repintó.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class WidgetTest {
    private lateinit var app: Application
    private var actual: View? = null

    @Before
    fun preparar() {
        app = ApplicationProvider.getApplicationContext()
    }

    private fun mascota(hambre: Double = 30.0) = Mascota.nueva(EspecieId.PEREZOSO, System.currentTimeMillis())
        .copy(nombre = "Pelusa", hambre = hambre)

    private fun guardar(p: Partida) = runBlocking { Guardado(app).guardar(p) }
    private fun leer() = runBlocking { Guardado(app).leer() }
    /** Dibuja el widget con la partida guardada, como lo haría Android en un widget de 4×3. */
    private fun pintar() {
        actual = WidgetMascotica.construir(app, leer(), System.currentTimeMillis(), 250, 250)
            .apply(app, android.widget.FrameLayout(app))
    }
    private fun vista(): View = actual!!

    /** Toca un botón del widget y ejecuta lo que ese toque manda hacer. Devuelve la acción. */
    private fun tocar(idBoton: Int): String {
        shadowOf(app).clearBroadcastIntents()
        val boton = vista().findViewById<View>(idBoton)
        assertNotNull("no existe el botón", boton)
        boton.performClick()
        val intent: Intent = shadowOf(app).broadcastIntents.lastOrNull()
            ?: error("El botón no mandó ninguna acción")
        val accion = intent.getStringExtra(WidgetMascotica.EXTRA_ACCION)!!
        runBlocking { AccionesWidget.ejecutar(app, accion, intent.getStringExtra(WidgetMascotica.EXTRA_VALOR)) }
        pintar()
        return accion
    }

    private fun texto(idVista: Int) = vista().findViewById<TextView>(idVista).text.toString()

    @Test fun alimentarSubeLaBarraYElWidgetMuestraElCambio() {
        guardar(Partida(dueno = "Ana", mascota = mascota(30.0)))
        pintar()
        assertEquals("🍛", texto(R.id.b_hambre))
        assertEquals("cuidar", tocar(R.id.b_hambre))
        val m = leer().mascota!!
        assertTrue("el hambre debía subir, pero es ${m.hambre}", m.hambre >= 60.0)
        assertTrue("debía mostrar el cambio", texto(R.id.cambio).contains("+"))
        assertEquals(View.VISIBLE, vista().findViewById<View>(R.id.cambio).visibility)
    }

    @Test fun lasTresBarrasYElBotonDeDarFuncionan() {
        guardar(Partida(dueno = "Ana", mascota = mascota(30.0).copy(felicidad = 20.0, limpieza = 20.0)))
        pintar()
        tocar(R.id.b_felicidad)
        assertTrue(leer().mascota!!.felicidad >= 50.0)
        tocar(R.id.b_limpieza)
        assertTrue(leer().mascota!!.limpieza >= 50.0)
    }

    @Test fun unaActividadAbsurdaSeCuentaYSeMuestra() {
        guardar(Partida(dueno = "Ana", mascota = mascota(50.0)))
        pintar()
        assertEquals("actividad", tocar(R.id.b_act1))
        val p = leer()
        assertEquals(1, p.actividades.cuenta)
        assertTrue(texto(R.id.actividades).contains("1"))
    }

    @Test fun lasNotasSeMuestranSeMarcanYSePuedeVolver() {
        guardar(
            Partida(
                dueno = "Ana", mascota = mascota(),
                notas = listOf(Nota(1, "Comprar pan"), Nota(2, "Llamar a mamá")),
            ).let { it.copy(ajustes = it.ajustes.copy(widgetEnNotas = true)) },
        )
        pintar()
        val lista = vista().findViewById<ViewGroup>(R.id.lista)
        assertEquals(2, lista.childCount)
        // Tocar la primera nota la marca como hecha
        shadowOf(app).clearBroadcastIntents()
        lista.getChildAt(0).performClick()
        val intent = shadowOf(app).broadcastIntents.last()
        runBlocking {
            AccionesWidget.ejecutar(
                app, intent.getStringExtra(WidgetMascotica.EXTRA_ACCION)!!,
                intent.getStringExtra(WidgetMascotica.EXTRA_VALOR),
            )
        }
        pintar()
        assertTrue(leer().notas.first { it.id == 1L }.hechaMs != 0L)
        // «← Mascota» vuelve a la mascota
        assertEquals("pestana", tocar(R.id.b_volver))
        assertTrue(!leer().ajustes.widgetEnNotas)
        assertNotNull(vista().findViewById<View>(R.id.b_hambre))
    }

    @Test fun elBotonDeNotasDeLaMascotaAbreLasNotas() {
        guardar(Partida(dueno = "Ana", mascota = mascota()))
        pintar()
        assertEquals("pestana", tocar(R.id.b_notas))
        assertTrue(leer().ajustes.widgetEnNotas)
        assertNotNull(vista().findViewById<View>(R.id.b_volver))
    }

    @Test fun elegirMascotaDesdeElWidget() {
        guardar(Partida())
        pintar()
        assertEquals("elegir", tocar(R.id.sel1))
        assertNotNull(leer().mascota)
        assertNotNull(vista().findViewById<View>(R.id.b_hambre))
    }

    @Test fun laMascotaMuertaPermiteElegirOtra() {
        guardar(Partida(dueno = "Ana", mascota = mascota().copy(muerta = true, murioMs = System.currentTimeMillis()), ultimaMuerta = EspecieId.PEREZOSO))
        pintar()
        assertEquals("otra", tocar(R.id.b_otra))
        assertNull(leer().mascota)
    }

    @Test fun losBotonesDeVentanaAbrenLaVentanita() {
        guardar(Partida(dueno = "Ana", mascota = mascota()))
        pintar()
        for (boton in listOf(R.id.b_nombres, R.id.b_dar)) {
            vista().findViewById<View>(boton).performClick()
            val abierta = shadowOf(app).nextStartedActivity
            assertNotNull("el botón no abrió la ventana", abierta)
            assertEquals(VentanaActivity::class.java.name, abierta.component!!.className)
        }
    }

    @Test fun todosLosTamanosYEstadosSeDibujan() {
        val tamanos = listOf(110 to 110, 250 to 110, 250 to 130, 250 to 250, 320 to 300)
        val partidas = listOf(
            Partida(),
            Partida(dueno = "Ana", mascota = mascota()),
            Partida(dueno = "Ana", mascota = mascota().copy(hambre = 0.0, felicidad = 0.0, limpieza = 10.0)),
            Partida(dueno = "Ana", mascota = mascota().copy(muerta = true)),
            Partida(dueno = "Ana", mascota = mascota(), notas = List(12) { Nota(it.toLong(), "Nota $it") })
                .let { it.copy(ajustes = it.ajustes.copy(widgetEnNotas = true)) },
            Partida(dueno = "Ana", mascota = mascota(), actividades = ActividadesDia(0, 3, 9)),
        )
        for (p in partidas) for ((w, h) in tamanos) {
            val v = WidgetMascotica.construir(app, p, System.currentTimeMillis(), w, h)
            assertNotNull(v.apply(app, android.widget.FrameLayout(app)))
        }
    }

    @Test fun laPartidaGuardaElCambioYLasActividades() {
        val p = Partida(
            dueno = "Ana",
            mascota = mascota().copy(cambio = "🍛 +35"),
            actividades = ActividadesDia(5, 2, 7),
        )
        val leida = Guardado.deJson(Guardado.aJson(p))
        assertEquals("🍛 +35", leida.mascota!!.cambio)
        assertEquals(ActividadesDia(5, 2, 7), leida.actividades)
    }
}
