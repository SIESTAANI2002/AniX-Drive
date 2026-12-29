package com.animesh.anix.drive.domain.model

import org.json.JSONArray
import org.json.JSONObject

data class FailedCloneFile(
    val name: String,
    val folderPath: String,
    val size: Long = 0L,
    val errorMessage: String = ""
)

fun List<FailedCloneFile>.toJsonString(): String {
    if (isEmpty()) return ""
    val arr = JSONArray()
    for (item in this) {
        val obj = JSONObject()
        obj.put("name", item.name)
        obj.put("folderPath", item.folderPath)
        obj.put("size", item.size)
        obj.put("errorMessage", item.errorMessage)
        arr.put(obj)
    }
    return arr.toString()
}

fun parseFailedFilesJson(json: String?): List<FailedCloneFile> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        val list = mutableListOf<FailedCloneFile>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                FailedCloneFile(
                    name = obj.optString("name", "Unknown"),
                    folderPath = obj.optString("folderPath", "/"),
                    size = obj.optLong("size", 0L),
                    errorMessage = obj.optString("errorMessage", "")
                )
            )
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}
