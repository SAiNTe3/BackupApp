package com.example.backup

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.backup.network.AppConfig
import com.example.backup.network.MyViewModel
import com.example.backup.network.ServerConfig
import com.example.backup.network.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Settings(
    val gridColumnNum:Int=3,
    val isDeveloperMode:Boolean=false,
    val sortOrder:Int=0
)

@Composable
fun SettingsPage(
    modifier: Modifier = Modifier,
    onSettingsChange:(Settings)->Unit,
    settings:Settings,
    viewModel: MyViewModel
) {
    val context = LocalContext.current
    var isServerDetailsEditable by remember { mutableStateOf(false) }
    val dataStore = remember { SettingsDataStore(context) }
    LazyColumn(
        modifier= Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item{
            Row(
                modifier= Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier= modifier,
                    text = "开发者模式"
                )
                Switch(
                    modifier=modifier,
                    checked = settings.isDeveloperMode,
                    onCheckedChange = {
                        onSettingsChange(settings.copy(isDeveloperMode = it))
                    },
                    thumbContent = {
                        if(settings.isDeveloperMode){
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize),
                            )
                        }
                        else null
                    }
                )
            }
        }
        item{
            Slider(
                value = settings.gridColumnNum.toFloat(),
                onValueChange = {
                    newValue->onSettingsChange(settings.copy(gridColumnNum = newValue.toInt()))
                },
                steps = 3,
                valueRange = 1f..5f,
                enabled = settings.isDeveloperMode,
            )
            Text(text = "列数:"+settings.gridColumnNum.toString(), Modifier.padding(bottom = 16.dp))
            HorizontalDivider()
        }
        item{
            val brush = remember {
                Brush.linearGradient(
                    colors = listOf(Color.Red,Color.Green, Color.Blue, Color.Magenta)
                )
            }
            OutlinedTextField(
                value = AppConfig.baseUrl,
                onValueChange = {},
                label = { Text("服务器地址") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                textStyle = TextStyle(brush),
                singleLine = true
            )
        }
        item{
            OutlinedTextField(
                value = AppConfig.username,
                onValueChange = {},
                label = { Text("用户名") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                singleLine = true
            )
        }
        item{
            OutlinedTextField(
                value = AppConfig.password,
                onValueChange = {},
                label = { Text("密码") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
        }
        item{
            val scope = rememberCoroutineScope()
            ElevatedButton(
                onClick = {
                    isServerDetailsEditable = true
                }
            ) {
                Text("编辑配置")
            }
            ElevatedButton(
                onClick = {
                    scope.launch {
                        val isServereResult = viewModel.pingServer()
                        // 在主线程上显示 Toast
                        withContext(Dispatchers.Main) {
                            if (isServereResult.first) {
                                Toast.makeText(context, "服务器连接成功！延迟:${isServereResult.second}ms", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "无法连接到服务器。", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            ) {
                Text("测试连接")
            }
        }
    }
    if(isServerDetailsEditable){
        var temp_serverAddress by remember { mutableStateOf(AppConfig.baseUrl) }
        var temp_username by remember { mutableStateOf(AppConfig.username) }
        var temp_password by remember { mutableStateOf(AppConfig.password) }

        Dialog(
            onDismissRequest = {
                isServerDetailsEditable = false
            }
        ){
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
            ){
                LazyColumn(
                    modifier= Modifier
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item{
                        val brush = remember {
                            Brush.linearGradient(
                                colors = listOf(Color.Red,Color.Green, Color.Blue, Color.Magenta)
                            )
                        }
                        OutlinedTextField(
                            value = temp_serverAddress,
                            onValueChange = {
                                temp_serverAddress = it
                            },
                            label = { Text("服务器地址") },
                            modifier = Modifier.fillMaxSize(),
                            enabled = true,
                            textStyle = TextStyle(brush),
                            singleLine = false
                        )
                    }
                    item{
                        OutlinedTextField(
                            value = temp_username,
                            onValueChange = {
                                temp_username = it
                            },
                            label = { Text("用户名") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = true,
                            singleLine = true
                        )
                    }
                    item{
                        OutlinedTextField(
                            value = temp_password,
                            onValueChange = {
                                temp_password = it
                            },
                            label = { Text("密码") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = true,
                            singleLine = true
                        )
                    }
                    item{
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ){
                            ElevatedButton(
                                onClick = {
                                    isServerDetailsEditable = false
                                }
                            ) {
                                Text("取消")
                            }
                            ElevatedButton(
                                onClick = {
                                    isServerDetailsEditable = false
                                    // 创建新的配置对象
                                    val newConfig = ServerConfig(
                                        baseUrl = temp_serverAddress,
                                        username = temp_username,
                                        password = temp_password
                                    )
                                    // 调用 AppConfig 的更新方法，传入新配置和 dataStore 实例
                                    AppConfig.updateConfig(newConfig, dataStore)

                                    viewModel.loadContent()
                                }
                            ) {
                                Text("保存")
                            }
                        }
                    }
                }
            }
        }
    }
}