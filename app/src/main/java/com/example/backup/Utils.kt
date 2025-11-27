package com.example.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.security.MessageDigest

class Utils{
    companion object {
        fun getImageDetails(contentResolver: ContentResolver, imageUri: Uri): Map<String, String> {
            val projection = arrayOf(
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT,
                MediaStore.Images.Media.LATITUDE,
                MediaStore.Images.Media.LONGITUDE,
                MediaStore.Images.Media.DATA
            )
            val details = mutableMapOf<String, String>()
            contentResolver.query(
                imageUri,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    details["文件名"] =
                        cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
                    val pathColumnIndex = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                    if (pathColumnIndex != -1) {
                        details["路径"] = cursor.getString(pathColumnIndex) ?: "未知"
                    } else {
                        details["路径"] = "无法访问"
                    }
                    val dateTaken =
                        cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN))
                    details["拍摄日期"] = java.text.SimpleDateFormat(
                        "yyyy年MM月dd日",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date(dateTaken))
                    details["拍摄时间"] = java.text.SimpleDateFormat(
                        "HH:mm:ss",
                        java.util.Locale.getDefault()
                    ).format(java.util.Date(dateTaken))

                    val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                    val sizeInBytes = cursor.getLong(sizeColumn)
                    // 将 Bytes 转换为更易读的 MB 或 KB 格式
                    val sizeFormatted = when {
                        // 明确使用 java.util.Locale
                        sizeInBytes >= 1024 * 1024 -> String.format(java.util.Locale.getDefault(), "%.2f MB", sizeInBytes / (1024.0 * 1024.0))
                        sizeInBytes >= 1024 -> String.format(java.util.Locale.getDefault(), "%d KB", sizeInBytes / 1024)
                        else -> String.format(java.util.Locale.getDefault(), "%d B", sizeInBytes)
                    }
                    details["文件大小"] = sizeFormatted

                    val width =
                        cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH))
                    val height =
                        cursor.getInt(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT))
                    details["尺寸"] = "$width × $height"

                    val latitude =
                        cursor.getDouble(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.LATITUDE))
                    val longitude =
                        cursor.getDouble(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.LONGITUDE))
                    if (latitude != 0.0 && longitude != 0.0) {
                        details["位置"] = "纬度: $latitude, 经度: $longitude"
                    } else {
                        details["位置"] = "无"
                    }
                }
            }
            return details
        }
        fun getFileName(context: Context, uri: Uri): String {
            var result: String? = null
            if (uri.scheme == "content") {
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                try {
                    if (cursor != null && cursor.moveToFirst()) {
                        val columnIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (columnIndex != -1) {
                            result = cursor.getString(columnIndex)
                        }
                    }
                } finally {
                    cursor?.close()
                }
            }
            if (result == null) {
                result = uri.path
                val cut = result?.lastIndexOf('/')
                if (cut != -1) {
                    if (cut != null) {
                        result = result.substring(cut + 1)
                    }
                }
            }
            return result ?: "unknown_file"
        }
        fun getFileHash(context: Context, uri: Uri): String {
            val digest = MessageDigest.getInstance("MD5")
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val buffer = ByteArray(8192)
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            // 将字节数组转换为十六进制字符串
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

