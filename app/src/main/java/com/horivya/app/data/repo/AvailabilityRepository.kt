package com.horivya.app.data.repo

import com.horivya.app.data.db.AvailabilityBlockEntity
import com.horivya.app.data.db.AvailabilityDao
import com.horivya.app.data.db.AvailabilityPreferencesEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class AvailabilityRepository(private val dao: AvailabilityDao) {
    fun observeBlocks(): Flow<List<AvailabilityBlockEntity>> = dao.observeBlocks()
    suspend fun blocksFor(date: LocalDate): List<AvailabilityBlockEntity> = dao.blocksFor(date.dayOfWeek.value, date)
    suspend fun allBlocks() = dao.allBlocks()
    suspend fun add(block: AvailabilityBlockEntity) = dao.insert(block)
    suspend fun addAll(blocks: List<AvailabilityBlockEntity>) = dao.insertBlocks(blocks.distinct())
    suspend fun update(block: AvailabilityBlockEntity) = dao.update(block)
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun clear() = dao.clearBlocks()
    suspend fun preferences() = dao.preferences() ?: AvailabilityPreferencesEntity()
    suspend fun savePreferences(value: AvailabilityPreferencesEntity) = dao.savePreferences(value)
}
