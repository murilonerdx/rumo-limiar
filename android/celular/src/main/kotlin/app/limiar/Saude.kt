package app.limiar

import android.annotation.TargetApi
import android.content.Context
import android.content.pm.PackageManager
import android.health.connect.*
import android.health.connect.datatypes.SleepSessionRecord
import android.os.Build
import android.os.OutcomeReceiver
import org.json.JSONArray
import java.time.Instant

/** Lê do Conexão Saúde as fases que o Samsung Health gravou. Android 14 ou mais novo. */
object Saude {
    const val PERMISSAO = "android.permission.health.READ_SLEEP"
    val existe get() = Build.VERSION.SDK_INT >= 34
    fun liberado(c: Context) = existe && c.checkSelfPermission(PERMISSAO) == PackageManager.PERMISSION_GRANTED

    @TargetApi(34)
    fun ler(c: Context, de: Long, ate: Long, pronto: (JSONArray?, String?) -> Unit) {
        runCatching {
            val m = c.getSystemService(HealthConnectManager::class.java) ?: return pronto(null, tr("O Conexão Saúde não está disponível neste celular.", "Health Connect is not available on this phone."))
            val q = ReadRecordsRequestUsingFilters.Builder(SleepSessionRecord::class.java)
                .setTimeRangeFilter(TimeInstantRangeFilter.Builder().setStartTime(Instant.ofEpochMilli(de)).setEndTime(Instant.ofEpochMilli(ate)).build()).build()
            m.readRecords(q, c.mainExecutor, object : OutcomeReceiver<ReadRecordsResponse<SleepSessionRecord>, HealthConnectException> {
                override fun onResult(r: ReadRecordsResponse<SleepSessionRecord>) {
                    val s = r.records.filter { it.stages.isNotEmpty() }.maxByOrNull { it.endTime.toEpochMilli() - it.startTime.toEpochMilli() } ?: return pronto(null, tr("O Samsung Health ainda não enviou esta noite. Abra o Samsung Health, sincronize e tente de novo.", "Samsung Health has not shared this night yet. Open Samsung Health, sync and try again."))
                    val a = JSONArray(); s.stages.forEach { e -> fase(e.type)?.let { f -> a.put(JSONArray().put(e.startTime.toEpochMilli()).put(e.endTime.toEpochMilli()).put(f.ordinal)) } }
                    pronto(a, null)
                }
                override fun onError(e: HealthConnectException) = pronto(null, tr("Não consegui ler o Samsung Health. Confira a permissão de sono no Conexão Saúde.", "I could not read Samsung Health. Check the sleep permission in Health Connect."))
            })
        }.onFailure { pronto(null, tr("Não consegui abrir o Conexão Saúde.", "I could not open Health Connect.")) }
    }
    private fun fase(t: Int): Fase? = when (t) { 1, 3, 7 -> Fase.ACORDADO; 2, 4 -> Fase.LEVE; 5 -> Fase.PROFUNDO; 6 -> Fase.REM; else -> null }
}
