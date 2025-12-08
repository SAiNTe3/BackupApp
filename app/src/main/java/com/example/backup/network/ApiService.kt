package com.example.backup.network

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.backup.Utils.Companion.getFileHash
import com.example.backup.Utils.Companion.getFileName
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import kotlin.system.measureTimeMillis

data class Photo(
    @SerializedName("id")
    val id:String,
    @SerializedName("img_src")
    val url:String,
    @SerializedName("hash")
    val hash:String
)

object AppConfig {
    fun initialize(initialConfig: ServerConfig) {
        baseUrl = initialConfig.baseUrl
        username = initialConfig.username
        password = initialConfig.password
        isInitialized = true
    }
    fun updateConfig(newConfig: ServerConfig, dataStore: SettingsDataStore) {
        baseUrl = newConfig.baseUrl
        username = newConfig.username
        password = newConfig.password

        // 启动协程将新配置保存到 DataStore
        CoroutineScope(Dispatchers.IO).launch {
            dataStore.saveServerConfig(newConfig.baseUrl, newConfig.username, newConfig.password)
        }
    }
    // 标记配置是否已从 DataStore 加载
    var isInitialized by mutableStateOf(false)
        private set
    var baseUrl by mutableStateOf("https://android-kotlin-fun-mars-server.appspot.com")
    var username by mutableStateOf("")
    var password by mutableStateOf("")
}
interface ApiService{
    @GET("photos")
    suspend fun getContent():List<Photo>

    @Multipart
    @POST("upload")
    suspend fun uploadContent(
        @Part photo: MultipartBody.Part,
        @Part("hash") hash: RequestBody
    ): Photo

    @GET("ping")
    suspend fun ping()
}
class RetrofitClient(
    private val BASE_URL:String
){
    val retrofit: Retrofit by lazy {
        try {
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        } catch (e: Exception) {
            // 如果出错，使用一个安全的默认 URL，保证 App 能启动进入 UI
            // 或者记录错误状态，在 UI 上提示用户“配置错误”
            Retrofit.Builder()
                .baseUrl("http://localhost/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }

    }
    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }
}


sealed interface UiState {
    data class Success(val photos: List<Photo>) : UiState
    object Error : UiState
    object Loading : UiState
}
class MyViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    private var retrofitClient = RetrofitClient(AppConfig.baseUrl)
    init {
        loadContent()
    }

    fun loadContent() = viewModelScope.launch {
        _uiState.value = UiState.Loading
        if (retrofitClient.retrofit.baseUrl().toString() != AppConfig.baseUrl + "/") {
            // 如果已更改，则创建新的 RetrofitClient 实例
            retrofitClient = RetrofitClient(AppConfig.baseUrl)
        }
        try {
            val photos = retrofitClient.apiService.getContent()
            _uiState.value = UiState.Success(photos)

        } catch (e: Exception) {
            _uiState.value = UiState.Error
        }
    }
    fun uploadContent(context: Context, fileUri: Uri)=viewModelScope.launch {
        try{
            // 1. 获取当前服务器上的图片列表状态
            val currentState = _uiState.value
            if (currentState !is UiState.Success) {
                // 如果当前没有成功加载过列表，则无法进行比对。
                Toast.makeText(context,"无法获取服务器列表",Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 2. 计算待上传文件的哈希值
            val localFileHash = getFileHash(context, fileUri)

            // 3. 检查哈希值是否存在于服务器列表
            val isAlreadyUploaded = currentState.photos.any { photo -> photo.hash == localFileHash }

            if (isAlreadyUploaded) {
                println("图片已存在于服务器，无需重复上传。哈希: $localFileHash")
                return@launch
            }

            val filePart=context.contentResolver.openInputStream(fileUri)?.use{
                inputStream ->
                val fileByte = inputStream.readBytes()
                val requestFile=fileByte.toRequestBody(
                    context.contentResolver.getType(fileUri)?.toMediaTypeOrNull()//获取文件的 MIME 类型
                )
                MultipartBody.Part.createFormData(
                    "photo",getFileName(context,fileUri),requestFile
                )
            }?:throw IllegalArgumentException("无法打开文件")
            val hashRequestBody = localFileHash.toRequestBody("text/plain".toMediaTypeOrNull())
            val uploadedPhoto = retrofitClient.apiService.uploadContent(filePart, hashRequestBody)
            Toast.makeText(context,"上传成功！",Toast.LENGTH_SHORT).show()
        }
        catch (e:Exception){
            _uiState.value = UiState.Error
            Toast.makeText(context,"上传失败！",Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun pingServer(): Pair<Boolean, Long> {
        // 确保 ping 操作使用最新的服务器地址
        if (retrofitClient.retrofit.baseUrl().toString() != AppConfig.baseUrl + "/") {
            retrofitClient = RetrofitClient(AppConfig.baseUrl)
        }

        return try {
            var pingTime = 0L
            // 使用 withContext(Dispatchers.IO) 在后台线程执行网络请求
            withContext(Dispatchers.IO) {
                pingTime = measureTimeMillis {
                    retrofitClient.apiService.ping()
                }
            }
            // 如果 ping() 没有抛出异常，说明请求成功
            Pair<Boolean,Long>(true,pingTime)
        } catch (e: Exception) {
            // 如果捕获到任何异常（网络错误、服务器错误等），说明 ping 失败
            println("Ping failed: ${e.message}") // 在日志中打印错误信息
            Pair<Boolean, Long>(false, -1)
        }
    }
}