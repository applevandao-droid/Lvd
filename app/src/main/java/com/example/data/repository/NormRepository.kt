package com.example.data.repository

import android.util.Log
import com.example.data.db.NormDao
import com.example.data.model.NormEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class NormRepository(private val normDao: NormDao) {

    val allNorms: Flow<List<NormEntity>> = normDao.getAllNorms()

    fun getNormsByCategory(category: String): Flow<List<NormEntity>> =
        normDao.getNormsByCategory(category)

    fun searchNorms(query: String): Flow<List<NormEntity>> =
        normDao.searchNorms(query)

    suspend fun insertNorm(norm: NormEntity) = withContext(Dispatchers.IO) {
        normDao.insertNorm(norm)
    }

    suspend fun updateNorm(norm: NormEntity) = withContext(Dispatchers.IO) {
        normDao.updateNorm(norm)
    }

    suspend fun deleteNorm(norm: NormEntity) = withContext(Dispatchers.IO) {
        normDao.deleteNorm(norm)
    }

    suspend fun clearAllNorms() = withContext(Dispatchers.IO) {
        normDao.deleteAll()
    }

    // Function to download and parse Google Sheets CSV
    suspend fun syncFromGoogleSheet(sheetUrl: String): Int = withContext(Dispatchers.IO) {
        val client = OkHttpClient()
        val request = Request.Builder().url(sheetUrl).build()
        
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            throw Exception("Không thể kết nối đến Google Sheets (Mã lỗi: ${response.code})")
        }
        
        val bodyText = response.body?.string() ?: throw Exception("Bảng tính rỗng")
        val parsedNorms = parseGoogleSheetCsv(bodyText)
        
        if (parsedNorms.isNotEmpty()) {
            normDao.deleteAll()
            normDao.insertAll(parsedNorms)
        }
        
        return@withContext parsedNorms.size
    }

    // Helper to parse the CSV format supplied by Google Sheets
    private fun parseGoogleSheetCsv(csvText: String): List<NormEntity> {
        val lines = csvText.lines()
        val norms = mutableListOf<NormEntity>()
        
        var currentName = ""
        var currentGrade = ""
        var cement = 0.0
        var sand = 0.0
        var stone = 0.0
        var water = 0.0
        var currentNote = ""
        var inMaterialsSection = false
        
        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) continue
            
            val cols = parseCsvLine(trimmedLine)
            if (cols.isEmpty()) continue
            
            // Check if the row defines a mix type, like: A,"Bê tông đá 1x2, mác 250",,B20
            val isItemHeader = cols.size >= 2 && 
                (cols[1].contains("Bê tông", ignoreCase = true) || cols[1].contains("Vữa", ignoreCase = true)) &&
                !cols[1].contains("MÁC BÊ TÔNG", ignoreCase = true)
                
            if (isItemHeader) {
                // Save previous parsed norm
                if (currentName.isNotEmpty()) {
                    val category = if (currentName.contains("bê tông", ignoreCase = true)) "Bê tông" else "Vữa xây"
                    // If cement or sand was configured, add it
                    if (cement > 0 || sand > 0) {
                        norms.add(
                            NormEntity(
                                name = currentName,
                                category = category,
                                grade = currentGrade.ifEmpty { "Mắc định" },
                                cement = cement,
                                sand = sand,
                                stone = stone,
                                water = water.ifZero(if (category == "Bê tông") 185.0 else 220.0),
                                note = currentNote
                            )
                        )
                    }
                }
                
                // Clear state for next item block
                currentName = cols[1].trim()
                currentGrade = if (cols.size >= 4) cols[3].trim() else ""
                if (currentGrade.isEmpty() && cols.size >= 3) {
                    currentGrade = cols[2].trim()
                }
                cement = 0.0
                sand = 0.0
                stone = 0.0
                water = 0.0
                currentNote = ""
                inMaterialsSection = false
                continue
            }
            
            // Look for transition into materials rows: e.g. "STT,NỘI DUNG ,ĐƠN VỊ,KHỐI LƯỢNG"
            if (cols.any { it.contains("NỘI DUNG", ignoreCase = true) || it.contains("ĐƠN VỊ", ignoreCase = true) }) {
                inMaterialsSection = true
                continue
            }
            
            // Parse material row (usually starts with a numeric ID, or we have flags active)
            val indexFirstCol = cols[0].toIntOrNull()
            if (inMaterialsSection || indexFirstCol != null) {
                if (cols.size >= 3) {
                    val matName = cols[1].trim().lowercase()
                    val rawVal = cols.last().trim()
                        .replace("\"", "")
                        .replace(",", ".") // convert vietnamese formatting like 0,492 to 0.492
                    
                    val qty = rawVal.toDoubleOrNull() ?: 0.0
                    
                    when {
                        matName.contains("xi măng") || matName.contains("ximang") -> cement = qty
                        matName.contains("cát") || matName.contains("cat") -> sand = qty
                        matName.contains("đá") || matName.contains("da") -> stone = qty
                        matName.contains("nước") || matName.contains("nuoc") -> water = qty
                    }
                }
            }
            
            // Check for description note: e.g. "Ghi chú : ..."
            val hasNote = cols.any { it.contains("Ghi chú", ignoreCase = true) }
            if (hasNote) {
                val fullNoteCell = cols.find { it.contains("Ghi chú", ignoreCase = true) } ?: ""
                currentNote = fullNoteCell.trim()
                
                // Save current when note ends the block
                if (currentName.isNotEmpty() && (cement > 0 || sand > 0)) {
                    val category = if (currentName.contains("bê tông", ignoreCase = true)) "Bê tông" else "Vữa xây"
                    norms.add(
                        NormEntity(
                            name = currentName,
                            category = category,
                            grade = currentGrade.ifEmpty { "Mắc định" },
                            cement = cement,
                            sand = sand,
                            stone = stone,
                            water = water.ifZero(if (category == "Bê tông") 185.0 else 220.0),
                            note = currentNote
                        )
                    )
                    // Reset to avoid duplicate listing
                    currentName = ""
                }
            }
        }
        
        // Save the very last item in sheet
        if (currentName.isNotEmpty() && (cement > 0 || sand > 0)) {
            val category = if (currentName.contains("bê tông", ignoreCase = true)) "Bê tông" else "Vữa xây"
            norms.add(
                NormEntity(
                    name = currentName,
                    category = category,
                    grade = currentGrade.ifEmpty { "Mắc định" },
                    cement = cement,
                    sand = sand,
                    stone = stone,
                    water = water.ifZero(if (category == "Bê tông") 185.0 else 220.0),
                    note = currentNote
                )
            )
        }
        
        return norms
    }

    private fun Double.ifZero(fallback: Double): Double = if (this == 0.0) fallback else this

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var curVal = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (inQuotes) {
                if (ch == '\"') {
                    if (i + 1 < line.length && line[i + 1] == '\"') {
                        curVal.append('\"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    curVal.append(ch)
                }
            } else {
                if (ch == '\"') {
                    inQuotes = true
                } else if (ch == ',') {
                    result.add(curVal.toString())
                    curVal = StringBuilder()
                } else {
                    curVal.append(ch)
                }
            }
            i++
        }
        result.add(curVal.toString())
        return result
    }

    // Standard high-quality preloaded norms for civil constructors in Vietnam
    suspend fun loadDefaultNormsIfEmpty() = withContext(Dispatchers.IO) {
        normDao.insertAll(getDefaultNorms())
    }

    fun getDefaultNorms(): List<NormEntity> {
        return listOf(
            // Concrete ambers
            NormEntity(
                name = "Bê tông Đá 1x2, Mác 250 (Bản nhập từ Google Sheet của Bạn)",
                category = "Bê tông",
                grade = "B20 / M250",
                cement = 323.0,
                sand = 0.492,
                stone = 0.803,
                water = 185.0,
                note = "Độ sụt 10-12 cm (Nguồn Google Sheets của bạn)"
            ),
            NormEntity(
                name = "Bê tông Đá 1x2, Mác 150 (PC40)",
                category = "Bê tông",
                grade = "B12.5 / M150",
                cement = 288.5,
                sand = 0.495,
                stone = 0.842,
                water = 185.0,
                note = "Độ sụt 10-12 cm (Theo Định mức 12 Bộ Xây Dựng)"
            ),
            NormEntity(
                name = "Bê tông Đá 1x2, Mác 200 (PC40)",
                category = "Bê tông",
                grade = "B15 / M200",
                cement = 342.0,
                sand = 0.469,
                stone = 0.841,
                water = 185.0,
                note = "Độ sụt 10-12 cm (Theo Định mức 12 Bộ Xây Dựng)"
            ),
            NormEntity(
                name = "Bê tông Đá 1x2, Mác 250 (PC40)",
                category = "Bê tông",
                grade = "B20 / M250",
                cement = 398.0,
                sand = 0.439,
                stone = 0.838,
                water = 185.0,
                note = "Độ sụt 10-12 cm (Theo Định mức 12 Bộ Xây Dựng)"
            ),
            NormEntity(
                name = "Bê tông Đá 1x2, Mác 300 (PC40)",
                category = "Bê tông",
                grade = "B22.5 / M300",
                cement = 450.0,
                sand = 0.413,
                stone = 0.835,
                water = 185.0,
                note = "Độ sụt 10-12 cm (Theo Định mức 12 Bộ Xây Dựng)"
            ),
            // Mortar norms
            NormEntity(
                name = "Vữa xây mác 50 cát mịn MLC (PC40)",
                category = "Vữa xây",
                grade = "M50 / PC40",
                cement = 230.0,
                sand = 1.09,
                stone = 0.0,
                water = 210.0,
                note = "Vữa cát mịn độ lớn từ 1.5 - 2.0 (TCVN)"
            ),
            NormEntity(
                name = "Vữa xây mác 75 cát mịn MLC (PC40)",
                category = "Vữa xây",
                grade = "M75 / PC40",
                cement = 320.0,
                sand = 1.05,
                stone = 0.0,
                water = 220.0,
                note = "Vữa cát mịn độ lớn từ 1.5 - 2.0 (TCVN)"
            ),
            NormEntity(
                name = "Vữa xây mác 100 cát mịn MLC (PC40)",
                category = "Vữa xây",
                grade = "M100 / PC40",
                cement = 405.0,
                sand = 1.00,
                stone = 0.0,
                water = 230.0,
                note = "Vữa cát mịn độ lớn từ 1.5 - 2.0 (TCVN)"
            ),
            NormEntity(
                name = "Vữa xây mác 75 cát to MLC (PC30)",
                category = "Vữa xây",
                grade = "M75 / PC30",
                cement = 315.0,
                sand = 1.06,
                stone = 0.0,
                water = 250.0,
                note = "Vữa dùng xi măng PC30 cát to (Mác 75 truyền thống)"
            )
        )
    }
}
