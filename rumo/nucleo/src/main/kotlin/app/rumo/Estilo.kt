package app.rumo

/** Desenho do mapa, com cores que mudam com a altura real do Sol. Mapas: OpenFreeMap, dados do OpenStreetMap. */
object Estilo {
    private class P(val fundo: String, val verde: String, val agua: String, val rua: String, val avenida: String, val via: String, val trilho: String, val predio: String, val letra: String, val borda: String)
    private val DIA = P("#f3ede2", "#cfe3c0", "#a9d3ea", "#ffffff", "#ffe3b0", "#ffc27a", "#b8a9c9", "#e2d6c6", "#4a4458", "#ffffff")
    private val TARDE = P("#3a2b46", "#3f4a4a", "#5b4a7d", "#5c4763", "#9c6171", "#e98f6b", "#8f7fb8", "#54405e", "#ffe7d6", "#2c2036")
    private val NOITE = P("#0d1224", "#12282c", "#132a52", "#1f2944", "#33436e", "#e0a458", "#6f7fd0", "#1b2440", "#dbe4ff", "#0a0e1c")
    fun momento(alturaSol: Double) = if (alturaSol > 8) 0 else if (alturaSol > -8) 1 else 2
    fun json(momento: Int, predios: Boolean, azimuteSol: Double, alturaSol: Double): String { val p = listOf(DIA, TARDE, NOITE)[momento]
        fun linha(id: String, classes: String, cor: String, a: Double, b: Double, extra: String = "") = """{"id":"$id","type":"line","source":"m","source-layer":"transportation","minzoom":11,"filter":["in",["get","class"],["literal",[$classes]]],"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$cor"$extra,"line-width":["interpolate",["exponential",1.5],["zoom"],11,$a,18,$b]}}"""
        val letras = """"text-color":"${p.letra}","text-halo-color":"${p.borda}","text-halo-width":1.4"""
        val l = ArrayList<String>()
        l += """{"id":"fundo","type":"background","paint":{"background-color":"${p.fundo}"}}"""
        l += """{"id":"verde","type":"fill","source":"m","source-layer":"landcover","filter":["in",["get","class"],["literal",["grass","wood"]]],"paint":{"fill-color":"${p.verde}","fill-opacity":0.8}}"""
        l += """{"id":"agua","type":"fill","source":"m","source-layer":"water","paint":{"fill-color":"${p.agua}"}}"""
        l += """{"id":"rio","type":"line","source":"m","source-layer":"waterway","paint":{"line-color":"${p.agua}","line-width":2}}"""
        l += linha("caminho", "\"path\"", p.rua, .3, 3.0, ""","line-opacity":0.7""")
        l += linha("trilho", "\"rail\",\"transit\"", p.trilho, .8, 4.0, ""","line-dasharray":[2,1.2]""")
        l += linha("rua", "\"minor\",\"service\",\"tertiary\"", p.rua, .5, 16.0)
        l += linha("avenida", "\"primary\",\"secondary\"", p.avenida, 1.2, 22.0)
        l += linha("via", "\"motorway\",\"trunk\"", p.via, 1.8, 24.0)
        l += """{"id":"raios","type":"line","source":"raios","layout":{"line-cap":"round"},"paint":{"line-color":["get","cor"],"line-width":3,"line-opacity":0.75,"line-dasharray":[0.2,2]}}"""
        if (predios) l += """{"id":"predios","type":"fill-extrusion","source":"m","source-layer":"building","minzoom":14,"paint":{"fill-extrusion-color":"${p.predio}","fill-extrusion-height":["coalesce",["get","render_height"],6],"fill-extrusion-base":["coalesce",["get","render_min_height"],0],"fill-extrusion-opacity":0.55}}"""
        l += """{"id":"trajeto","type":"line","source":"trajeto","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"#7fd8c4","line-width":4,"line-opacity":0.8}}"""
        l += """{"id":"rota-b","type":"line","source":"rota","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"${p.borda}","line-width":10,"line-opacity":0.6}}"""
        l += """{"id":"rota","type":"line","source":"rota","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"#ff9d5c","line-width":6}}"""
        l += """{"id":"nome-rua","type":"symbol","source":"m","source-layer":"transportation_name","minzoom":14,"layout":{"symbol-placement":"line","text-field":["get","name"],"text-font":["Noto Sans Regular"],"text-size":12},"paint":{$letras}}"""
        l += """{"id":"bairro","type":"symbol","source":"m","source-layer":"place","maxzoom":15,"layout":{"text-field":["get","name"],"text-font":["Noto Sans Bold"],"text-size":["interpolate",["linear"],["zoom"],10,12,15,16]},"paint":{$letras}}"""
        l += """{"id":"brilho","type":"circle","source":"lugares","paint":{"circle-color":["get","cor"],"circle-radius":15,"circle-blur":0.9,"circle-opacity":0.55}}"""
        l += """{"id":"lugares","type":"circle","source":"lugares","paint":{"circle-color":["get","cor"],"circle-radius":["interpolate",["linear"],["zoom"],12,4,17,9],"circle-stroke-color":"${p.borda}","circle-stroke-width":2}}"""
        l += """{"id":"nome-lugar","type":"symbol","source":"lugares","minzoom":14.5,"layout":{"text-field":["get","nome"],"text-font":["Noto Sans Bold"],"text-size":12,"text-offset":[0,1.1],"text-anchor":"top","text-max-width":9,"text-optional":true},"paint":{$letras}}"""
        l += """{"id":"eu-luz","type":"circle","source":"eu","paint":{"circle-color":["get","cor"],"circle-radius":26,"circle-blur":1,"circle-opacity":0.7}}"""
        l += """{"id":"eu","type":"circle","source":"eu","paint":{"circle-color":["get","cor"],"circle-radius":8,"circle-stroke-color":"#ffffff","circle-stroke-width":3}}"""
        fun vazio(n: String) = """"$n":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}}"""
        return """{"version":8,"name":"Rumo","light":{"anchor":"map","color":"${if (momento == 1) "#ffc9a0" else "#ffffff"}","intensity":0.45,"position":[1.4,${azimuteSol.toInt()},${(90 - alturaSol).coerceIn(15.0, 80.0).toInt()}]},"glyphs":"https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf","sources":{"m":{"type":"vector","url":"https://tiles.openfreemap.org/planet"},${listOf("raios", "trajeto", "rota", "lugares", "eu").joinToString(",", transform = ::vazio)}},"layers":[${l.joinToString(",")}]}""" }
}
