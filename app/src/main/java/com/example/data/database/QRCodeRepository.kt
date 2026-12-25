package com.example.data.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class QRCodeRepository(
    private val qrCodeDao: QRCodeDao,
    private val qrTemplateDao: QRTemplateDao? = null
) {

    val allQRCodes: Flow<List<QRCodeEntity>> = qrCodeDao.getAllQRCodes()
    val allTemplates: Flow<List<QRTemplateEntity>>? = qrTemplateDao?.getAllTemplates()

    fun getFilteredCodes(isScanned: Boolean): Flow<List<QRCodeEntity>> {
        return qrCodeDao.getQRCodesFiltered(isScanned)
    }

    fun searchCodes(query: String): Flow<List<QRCodeEntity>> {
        return qrCodeDao.searchQRCodes(query)
    }

    suspend fun getAllCodesOnce(): List<QRCodeEntity> = withContext(Dispatchers.IO) {
        qrCodeDao.getAllQRCodesOnce()
    }

    suspend fun findLatestByContent(content: String, isScanned: Boolean): QRCodeEntity? = withContext(Dispatchers.IO) {
        qrCodeDao.findLatestByContent(content, isScanned)
    }

    suspend fun findAnyByContent(content: String): QRCodeEntity? = withContext(Dispatchers.IO) {
        qrCodeDao.findAnyByContent(content)
    }

    suspend fun insert(qrCode: QRCodeEntity): Long = withContext(Dispatchers.IO) {
        qrCodeDao.insertQRCode(qrCode)
    }

    suspend fun insertAll(qrCodes: List<QRCodeEntity>) = withContext(Dispatchers.IO) {
        qrCodeDao.insertAll(qrCodes)
    }

    suspend fun update(qrCode: QRCodeEntity) = withContext(Dispatchers.IO) {
        qrCodeDao.updateQRCode(qrCode)
    }

    suspend fun delete(qrCode: QRCodeEntity) = withContext(Dispatchers.IO) {
        qrCodeDao.deleteQRCode(qrCode)
    }

    suspend fun deleteByIds(ids: List<Int>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) qrCodeDao.deleteByIds(ids)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        qrCodeDao.clearAll()
    }

    suspend fun getCodeById(id: Int): QRCodeEntity? = withContext(Dispatchers.IO) {
        qrCodeDao.getQRCodeById(id)
    }

    suspend fun getAllTemplatesOnce(): List<QRTemplateEntity> = withContext(Dispatchers.IO) {
        qrTemplateDao?.getAllTemplatesOnce().orEmpty()
    }

    suspend fun insertTemplate(template: QRTemplateEntity): Long = withContext(Dispatchers.IO) {
        qrTemplateDao?.insertTemplate(template) ?: -1L
    }

    suspend fun insertAllTemplates(templates: List<QRTemplateEntity>) = withContext(Dispatchers.IO) {
        if (templates.isNotEmpty()) qrTemplateDao?.insertAllTemplates(templates)
    }

    suspend fun deleteTemplate(template: QRTemplateEntity) = withContext(Dispatchers.IO) {
        qrTemplateDao?.deleteTemplate(template)
    }
}
