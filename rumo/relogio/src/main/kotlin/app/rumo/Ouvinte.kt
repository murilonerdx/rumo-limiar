package app.rumo

import com.google.android.gms.wearable.*

/** Recebe a configuração e o ponto do celular, mesmo com o app fechado. */
class Ouvinte : WearableListenerService() { override fun onDataChanged(e: DataEventBuffer) { e.filter { it.type == DataEvent.TYPE_CHANGED }.forEach { x -> DataMapItem.fromDataItem(x.dataItem).dataMap.getString("t")?.let { Loja(this).recebe(x.dataItem.uri.path ?: "", it, true) } }; Despertador.marca(this) } }
