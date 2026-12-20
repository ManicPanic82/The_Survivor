package com.manicpanic82.survivor.data.resources

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.PackRepositoryPort
import com.manicpanic82.survivor.domain.resources.PackInstallRecord
import com.manicpanic82.survivor.domain.resources.PackState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [PackRepositoryPort] for JVM tests (keeps every recorded signature status). */
internal class FakePackRepo : PackRepositoryPort {
    val records = MutableStateFlow<List<PackInstallRecord>>(emptyList())
    override fun packState(packId: String, version: String): Flow<PackInstallRecord?> =
        records.map { list -> list.lastOrNull { it.packId == packId && it.version == version } }
    override suspend fun record(record: PackInstallRecord): AppResult<Unit> {
        records.value = records.value.filterNot { it.packId == record.packId && it.version == record.version } + record
        return AppResult.Success(Unit)
    }
    override suspend fun active(packId: String): PackInstallRecord? =
        records.value.lastOrNull { it.packId == packId && it.state == PackState.ACTIVE }
    override suspend fun all(): List<PackInstallRecord> = records.value
}
