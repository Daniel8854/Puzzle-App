package co.edu.univalle.puzzle.datos.catalogo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lectura de la respuesta de Pixabay: lo que llega de internet se valida antes de mostrarse. */
class FuentePixabayTest {

    private val respuesta = """
        {"total": 2, "hits": [
          {"id": 195893, "pageURL": "https://pixabay.com/photos/flower-195893/", "tags": "flor, rosa, jardín",
           "previewURL": "https://cdn.pixabay.com/photo/p_150.jpg", "webformatURL": "https://pixabay.com/get/w_640.jpg",
           "largeImageURL": "https://pixabay.com/get/l_1280.jpg", "user": "Ana"},
          {"id": 7, "tags": "", "webformatURL": "https://pixabay.com/get/w.jpg", "largeImageURL": "https://malo.example.com/x.jpg", "user": "Intruso"}
        ]}
    """.trimIndent()

    @Test
    fun `convierte los resultados en imagenes en la nube`() {
        val lista = FuentePixabay.leerRespuesta(respuesta)
        assertEquals(1, lista.size)
        val img = lista.single()
        assertEquals("pixabay:195893", img.id)
        assertEquals("Flor", img.titulo)
        assertEquals("Ana", img.autor)
        assertEquals(Ubicacion.EN_LA_NUBE, img.ubicacion)
        assertEquals("https://pixabay.com/get/l_1280.jpg", img.ruta)
        assertEquals("https://pixabay.com/get/w_640.jpg", img.vista)
        assertTrue(esImagenEnLinea(img.id))
    }

    @Test
    fun `descarta las direcciones que no son de Pixabay`() {
        assertTrue(FuentePixabay.leerRespuesta(respuesta).none { it.autor == "Intruso" })
        assertFalse(FuentePixabay.esDireccionDePixabay("https://pixabay.com.malo.com/x.jpg"))
        assertFalse(FuentePixabay.esDireccionDePixabay("http://pixabay.com/x.jpg"))
        assertTrue(FuentePixabay.esDireccionDePixabay("https://cdn.pixabay.com/photo/x.jpg"))
    }

    @Test
    fun `una respuesta vacia o sin hits da lista vacia`() {
        assertEquals(emptyList<ImagenCatalogo>(), FuentePixabay.leerRespuesta("""{"total":0,"hits":[]}"""))
        assertEquals(emptyList<ImagenCatalogo>(), FuentePixabay.leerRespuesta("{}"))
    }

    @Test
    fun `sin clave no esta disponible`() {
        assertFalse(FuentePixabay("").disponible)
        assertTrue(FuentePixabay("abc").disponible)
    }
}
