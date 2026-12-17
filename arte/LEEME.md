# Arte de Mascotica: qué imágenes hacen falta

Son **25 imágenes**: 4 mascotas × 6 estados + 1 lápida.
Todas **PNG, cuadradas, 512 × 512 píxeles**, nombradas exactamente como abajo (minúsculas, sin tildes).

## Estilo (igual en las 25, para que se vean de la misma familia)

Ilustración plana estilo caricatura, contorno oscuro grueso y parejo, colores planos con muy poco
sombreado, personaje de frente y centrado, ocupa cerca del 85 % del cuadro, **fondo blanco liso**
(#FFFFFF), sin texto, sin marco y sin sombra en el piso. El contorno del personaje tiene que ser
cerrado (sin huecos) para poder quitar el fondo blanco sin dañar los ojos ni los brillos.

## Los personajes

| Mascota | Cómo es |
|---|---|
| perezoso | Perezoso de tres dedos colgado de una rama que cruza la parte de arriba. Pelaje café (#9C7A55), cara color crema (#EBDCC2) con antifaz café oscuro alrededor de los ojos. |
| zopilote | Zopilote parado en una rama. Cuerpo negro, cabeza gris arrugada sin plumas, pico color crema. |
| gata | Gata naranja (#D9862F) con hocico crema, orejas con el interior rosado, bigotes. |
| rana | Rana verde brillante (#3E9E2C), ojos grandes saltones con párpados verdes, panza crema. |

## Los 6 estados (se repiten para cada mascota)

| Estado | Cómo se ve |
|---|---|
| feliz | Ojos cerrados en arco hacia arriba (^ ^), sonrisa grande. |
| hambre | Ojos más grandes y abiertos, boca abierta redonda, mirada de pedir comida. |
| aburrido | Párpados caídos tapando la mitad del ojo, boca en línea recta, cara de fastidio. |
| sucio | Manchas de barro por el cuerpo y rayitas de mal olor. **Rana: «reseca»**, piel seca y agrietada, color más apagado. |
| dormido | Ojos cerrados en arco hacia abajo, boquita redonda, tres «Z» flotando. |
| grave | Ojos en X, boca ondulada, una lágrima azul, se ve enferma. |

## La lista (nombre del archivo)

```
perezoso_feliz.png    perezoso_hambre.png    perezoso_aburrido.png    perezoso_sucio.png    perezoso_dormido.png    perezoso_grave.png
zopilote_feliz.png    zopilote_hambre.png    zopilote_aburrido.png    zopilote_sucio.png    zopilote_dormido.png    zopilote_grave.png
gata_feliz.png        gata_hambre.png        gata_aburrido.png        gata_sucio.png        gata_dormido.png        gata_grave.png
rana_feliz.png        rana_hambre.png        rana_aburrido.png        rana_sucio.png        rana_dormido.png        rana_grave.png
lapida.png
```

**lapida.png**: lápida gris con una cruz grabada, sobre un poco de pasto verde, con dos flores
(una amarilla y una rosada). Sin mascota.

## Cómo pedírselas a Gemini

1. Una conversación por mascota. Pida primero la imagen **feliz**; cuando le guste, siga en la misma
   conversación con: «Ahora el mismo personaje, mismo estilo y mismo tamaño, pero con estado hambre…».
2. Pida siempre: «imagen cuadrada 1:1, fondo blanco liso, contorno oscuro grueso, estilo caricatura plana».
3. Guarde cada imagen con el nombre exacto de la lista.

## Cómo entregármelas

En GitHub, en esta carpeta (`arte/`): **Add file → Upload files**, arrastre los PNG y confirme.
Yo les quito el fondo blanco, las achico al tamaño justo y las conecto a la app y al widget.
Se pueden mandar de a pocas: lo que falte sigue usando el dibujo viejo.
