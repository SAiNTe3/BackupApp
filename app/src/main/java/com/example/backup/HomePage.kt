package com.example.backup

import android.Manifest
import android.content.ContentUris
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.example.backup.network.MyViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

//首页
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomePage(
    modifier: Modifier = Modifier,
    settings: Settings,
    viewModel: MyViewModel,
    onSettingsChange: (Settings) -> Unit,
) {
    //权限管理
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionState = rememberPermissionState(permission)
    //类似getCurrentContext()
    val context = LocalContext.current
    var imageUris by remember { mutableStateOf(emptyList<String>()) }
    var selectedImageUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    val inSelectionMode = selectedImageUris.isNotEmpty()
    //"?"表示可空
    var viewingImageUri by remember { mutableStateOf<String?>(null) }

    val gridState = rememberLazyGridState()
    var sortOrder by remember { mutableIntStateOf(settings.sortOrder) }
    //数据加载
    LaunchedEffect(permissionState.status.isGranted && imageUris.isEmpty()) {
        if (permissionState.status.isGranted) {
            if(imageUris.isEmpty()){
                //数据加载
                val uris = mutableListOf<String>()//图片uri
                val projection = arrayOf(MediaStore.Images.Media._ID)//id列
                val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"//时间倒序

                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, null, null, sortOrder
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idColumn)
                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id
                        )
                        uris.add(contentUri.toString())
                    }
                }//.use安全调用，自动关闭
                imageUris = uris
            }
        } else {
            //如果权限没被授予，则请求权限
            permissionState.launchPermissionRequest()
        }
    }

    //定义事件处理器
    //点击选中图片项
    val onItemClick: (String) -> Unit = { uri ->
        if (inSelectionMode) {
            selectedImageUris = if (uri in selectedImageUris) {
                selectedImageUris - uri
            } else {
                selectedImageUris + uri
            }
        } else {
            viewingImageUri = uri
        }
    }
    //长按图片
    val onItemLongClick: (String) -> Unit = { uri ->
        if (!inSelectionMode) {
            selectedImageUris = selectedImageUris + uri
        }
    }
    //取消备份
    val onCancelSelection: () -> Unit = {
        selectedImageUris = emptySet()
    }
    //关闭PhotoViewer
    val onClosePhotoViewer: ()->Unit={
        viewingImageUri=null
    }
    //(左右滑动时)改变图片uri以更换图片
    val onChangeUri: (action: String) -> Unit = { action ->
        val currentIndex = imageUris.indexOf(viewingImageUri)

        val newUri = when (action) {
            "NEXT" -> imageUris.getOrNull(currentIndex + 1)
            "PREV" -> imageUris.getOrNull(currentIndex - 1)
            else -> null
        }
        if (newUri != null) {
            viewingImageUri = newUri
        }
    }
    //若viewingImageUri不为空则显示该图片的PhotoViewer
    if(viewingImageUri!=null){
        PhotoViewer(
            modifier=modifier,
            uri = viewingImageUri!!,
            onClose = onClosePhotoViewer,
            onChangeUri = onChangeUri,
            viewModel = viewModel,
        )

    }else{
        Column(
            modifier=modifier
        ) {
            TopBar(modifier = modifier,settings = settings,onSettingsChange)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                if (inSelectionMode) {
                    SelectionActionBar(
                        selection = selectedImageUris,
                        onCancelClick = onCancelSelection,
                        viewModel = viewModel
                    )
                }

                if (permissionState.status.isGranted) {
                    if (imageUris.isNotEmpty()) {
                        PhotoGrid(
                            imageUris = imageUris,
                            selectedImageUris = selectedImageUris,
                            onItemClick = onItemClick,
                            onItemLongClick = onItemLongClick,
                            modifier = Modifier.fillMaxSize(),
                            gridState = gridState,
                            settings = settings
                        )
                    } else {
                        // 加载中或相册为空的提示
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("相册中没有图片。")
                        }
                    }
                } else {
                    // 权限提示
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("需要访问相册的权限才能显示图片。")
                    }
                }
            }
        }
    }
}
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    settings: Settings,
    onSettingsChange:(Settings)->Unit
) {
    val context=LocalContext.current
    var isExpanded by remember{mutableStateOf(false)}
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ){
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = "账户",
            tint = Color.Black,
            modifier = Modifier
                .scale(2f)
                .padding(start = 12.dp)
                .clickable(
                    onClick = {
                        Toast.makeText(
                            context, "点击了图标", Toast.LENGTH_SHORT
                        ).show()
                    }
                )
        )
        Box(
            modifier = Modifier.padding(end = 16.dp),
        ){
            IconButton(
                onClick = {isExpanded=true}
            ) {
                Icon(Icons.Default.MoreVert,"更多")
            }
            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = {
                    isExpanded=false;
                },
            ) {
                DropdownMenuItem(
                    text = {Text("按最新时间排序")},
                    onClick = {
                        onSettingsChange(settings.copy(sortOrder = 0))
                        isExpanded=false
                    },
                    trailingIcon={
                        if(settings.sortOrder==0){
                            Icon(Icons.Default.Done,contentDescription = null)
                        }
                    }
                )
                DropdownMenuItem(
                    text = {Text("按最旧时间排序")},
                    onClick = {
                        onSettingsChange(settings.copy(sortOrder = 1))
                        isExpanded=false
                    },
                    trailingIcon={
                        if(settings.sortOrder==1){
                            Icon(Icons.Default.Done,contentDescription = null)
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }
}

//选中图片时的动作栏
@Composable
fun SelectionActionBar(
    modifier: Modifier = Modifier,
    selection: Set<String>,
    viewModel: MyViewModel,
    onCancelClick: () -> Unit,
){
    val context=LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "已选择 ${selection.size} 项")
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "备份",
            modifier = Modifier
                .clickable {
                    for (item in selection) {
                        viewModel.uploadContent(
                            context = context,
                            fileUri = item.toUri(),
                        )
                    }
                }
                .padding(8.dp)
        )
        Text(
            text = "取消",
            modifier = Modifier
                .clickable(onClick = onCancelClick) // 点击取消所有选择
                .padding(8.dp)
        )

    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGridItem(
    uri: String,
    isSelected: Boolean,
    onItemClick: (String) -> Unit,
    onItemLongClick: (String) -> Unit,
    modifier: Modifier = Modifier
){
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .combinedClickable(
                onClick = { onItemClick(uri) },
                onLongClick = { onItemLongClick(uri) }
            )
    ) {
        //异步加载图片
        AsyncImage(
            model = uri,
            contentDescription = "相册图片",
            modifier = Modifier.fillMaxSize(), // 填满父Box
            contentScale = ContentScale.Crop
        )

        //选中状态的覆盖层
        if (isSelected) {
            // 遮罩
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.5f))
            )
            // 选中图标
            Icon(
                imageVector = Icons.Default.Done,
                contentDescription = "已选中",
                tint = Color.Black
            )
        }
    }
}
@Composable
fun PhotoGrid(
    imageUris: List<String>,
    selectedImageUris: Set<String>,
    onItemClick: (String) -> Unit,
    onItemLongClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState,
    settings: Settings
) {
    LazyVerticalGrid(
        columns= GridCells.Fixed(settings.gridColumnNum),
        //columns = GridCells.Adaptive(minSize = 100.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
        state = gridState
    ) {
        val sortedUris = when(settings.sortOrder){
            0->imageUris.sortedByDescending { it }
            1->imageUris.sortedBy { it }
            else -> imageUris
        }
        items(sortedUris) { uri ->
            PhotoGridItem(
                uri = uri,
                isSelected = uri in selectedImageUris,
                onItemClick = onItemClick,
                onItemLongClick = onItemLongClick
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewer(
    modifier: Modifier = Modifier,
    uri:String,
    viewModel: MyViewModel,
    onClose:()->Unit,
    onChangeUri:(action:String)->Unit,
) {
    var isToolBarShown by remember { mutableStateOf(true) }
    var isExpanded by remember {mutableStateOf(false)}
    var isBottomSheetShown by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val imageDetail = Utils.getImageDetails(LocalContext.current.contentResolver, uri.toUri())
    var totalDragDistanceX by remember { mutableFloatStateOf(0f) }

    Column(
        modifier=modifier
            .fillMaxSize()
    ) {
        val density = LocalDensity.current
        AnimatedVisibility(
            visible = isToolBarShown,
            enter = slideInVertically {
                // Slide in from 40 dp from the top.
                with(density) { -40.dp.roundToPx() }
            } + expandVertically(
                // Expand from the top.
                expandFrom = Alignment.Top
            ) + fadeIn(
                // Fade in with the initial alpha of 0.3f.
                initialAlpha = 0.3f
            ),
            exit = slideOutVertically() + shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier= Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回"
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(imageDetail.getValue("拍摄日期"))
                Spacer(modifier = Modifier.weight(0.5f))
                Row{
                    IconButton(
                        onClick = {},
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "收藏"
                        )
                    }
                    IconButton(
                        onClick = {isExpanded=true},
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "更多"
                        )
                    }
                    DropdownMenu(
                        expanded = isExpanded,
                        onDismissRequest = {
                            isExpanded=false
                        }
                    ) {
                        DropdownMenuItem(
                            text = { Text("关于") },
                            onClick = {
                                isBottomSheetShown=true
                                isExpanded=false
                            },
                            leadingIcon = {Icon(Icons.Outlined.Info,contentDescription = null)}
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .clickable {
                    isToolBarShown = !isToolBarShown
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            totalDragDistanceX = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDragDistanceX += dragAmount.x

                            if (dragAmount.y < -50) {
                                isBottomSheetShown = true
                            }
                        },
                        onDragEnd = {
                            when {
                                totalDragDistanceX > 150 -> onChangeUri("PREV")
                                totalDragDistanceX < -150 -> onChangeUri("NEXT")
                            }
                        }
                    )
                }
            ,
            contentAlignment = Alignment.Center
        ){
            AsyncImage(
                model = uri,
                contentDescription = "全屏图片",
                // 让图片尽可能大，但保持其原始宽高比
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        if(isBottomSheetShown){
            ModalBottomSheet(
                onDismissRequest = { isBottomSheetShown=false},
                sheetState = sheetState,
            ) {
                Column(
                    modifier= Modifier
                        .padding(16.dp)
                ){
                    Row(
                        Modifier.padding(bottom = 16.dp)
                    ){
                        Text(imageDetail.getValue("拍摄日期")+" "+imageDetail.getValue("拍摄时间")
                        )
                    }
                    HorizontalDivider(Modifier.padding(bottom = 16.dp))
                    Text("详细信息", Modifier.padding(bottom = 16.dp))
                    Row(
                        Modifier.padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ){
                        Icon(
                            painter = painterResource(id = R.drawable.ic_image),
                            contentDescription = null,
                            modifier = Modifier.padding(end=16.dp)
                        )
                        Column{
                            Text(imageDetail.getValue("文件名"))
                            Text(imageDetail.getValue("尺寸")+" · "+imageDetail.getValue("文件大小"), fontSize = 14.sp)
                        }
                    }
                    Row(
                        Modifier.padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ){
                        Icon(
                            painter = painterResource(id = R.drawable.ic_file),
                            contentDescription = null,
                            modifier = Modifier.padding(end=16.dp)
                        )
                        Text(imageDetail.getValue("路径"), lineHeight = 20.sp, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}