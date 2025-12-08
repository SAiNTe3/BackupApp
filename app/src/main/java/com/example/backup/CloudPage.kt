package com.example.backup

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.backup.network.MyViewModel
import com.example.backup.network.Photo
import com.example.backup.network.UiState

@Composable
fun CloudPage(modifier: Modifier = Modifier, viewModel: MyViewModel) {
    val result by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.loadContent()
        Toast.makeText(context, "成功连接服务器，服务器当前共存储${(result as UiState.Success).photos.size}张图片", Toast.LENGTH_SHORT).show()
    }
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ){
        when (result) {
            is UiState.Success -> SuccessScreen((result as UiState.Success).photos)
            is UiState.Loading -> LoadingScreen(modifier)
            is UiState.Error -> ErrorScreen(modifier, onRetry = {viewModel.loadContent()})
        }
    }
}

@Composable
fun SuccessScreen(result: List<Photo>) {

    LazyColumn(modifier = Modifier
        .padding(12.dp)
        .fillMaxSize()) {
        items(result) { photo ->
            Text(
                fontSize = 12.sp,
                lineHeight = 14.sp,
                text = buildAnnotatedString {
                    append("ID: ")
                    withStyle(
                        SpanStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Cyan,Color.Blue,Color.Magenta)
                            )
                        )
                    ) {
                        append(photo.id+"\n")
                    }
                    append("URL: ")
                    withStyle(
                        SpanStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Cyan,Color.Blue,Color.Magenta)
                            )
                        )
                    ) {
                        append(photo.url+"\n")
                    }
                    append("Hash: ")
                    withStyle(
                        SpanStyle(
                            brush = Brush.linearGradient(
                                colors = listOf(Color.Cyan,Color.Blue,Color.Magenta)
                            )
                        )
                    ) {
                        append(photo.hash)
                    }
                }
            )
        }
    }
}

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    Image(
        modifier = modifier.size(64.dp),
        painter = painterResource(R.drawable.ic_loading),
        contentDescription = "加载中",
    )
}
@Composable
fun ErrorScreen(modifier: Modifier = Modifier,onRetry:()->Unit) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_connection_error),
            contentDescription = "网络错误图标",
            modifier = Modifier.size(100.dp) // 给 Icon 设置大小
        )

        Text(text = "服务器连接错误", modifier = Modifier.padding(top = 16.dp, bottom = 16.dp))
        Text(
            text="以下是可能造成错误的原因:\n" +
                    "1.网络未连接\n" +
                    "2.服务器故障\n" +
                    "3.服务器配置错误"
        )
        // 5. 添加一个重试按钮
        Button(onClick = onRetry, Modifier.padding(16.dp)) { // 点击时调用 onRetry 回调
            Text("重新加载")
        }

    }
}
