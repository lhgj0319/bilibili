package top.suzhelan.bili.comment.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.delay
import top.suzhelan.bili.api.BiliResponse
import top.suzhelan.bili.api.isError
import top.suzhelan.bili.api.isLoading
import top.suzhelan.bili.api.isSuccess
import top.suzhelan.bili.comment.entity.CommentSourceType
import top.suzhelan.bili.comment.ui.item.CommentCard
import top.suzhelan.bili.comment.viewmodel.CommentViewModel
import top.suzhelan.bili.shared.common.ui.PagerBottomIndicator
import top.suzhelan.bili.shared.common.ui.theme.ColorPrimary

data class ReplyTarget(
    val rpid: Long,
    val root: Long,
    val userName: String
)

@Composable
fun CommentContent(oid: String, type: CommentSourceType) {
    val viewModel = viewModel { CommentViewModel() }

    val lazyPagingItems = viewModel.getCommentList(oid, type).collectAsLazyPagingItems()
    val sendResult by viewModel.sendCommentResult.collectAsState()

    // 输入框文本状态
    var commentText by remember { mutableStateOf("") }
    // 是否正在发送
    val isSending = sendResult.isLoading()

    var replyTarget by remember { mutableStateOf<ReplyTarget?>(null) }
    
    val newComments = remember { mutableStateListOf<top.suzhelan.bili.comment.entity.Comment>() }

    // 发送成功后的处理：清空输入框
    LaunchedEffect(sendResult) {
        if (sendResult.isSuccess()) {
            commentText = ""
            replyTarget = null
            
            val successData = sendResult as? BiliResponse.Success
            successData?.data?.let {
                lazyPagingItems.refresh()
            }
            
            delay(500)
            viewModel.clearSendResult()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFFFFF))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(newComments.size) { index ->
                CommentCard(
                    comment = newComments[index],
                    onReplyClick = { comment ->
                        replyTarget = ReplyTarget(
                            rpid = comment.rpid,
                            root = if (comment.root == 0L) comment.rpid else comment.root,
                            userName = comment.member.uname
                        )
                    }
                )
            }
            
            items(
                count = lazyPagingItems.itemCount,
                key = { index ->
                    lazyPagingItems[index]?.rpid ?: "page_$index"
                }
            ) { index ->
                val item = lazyPagingItems[index]
                if (item != null) {
                    CommentCard(
                        comment = item,
                        onReplyClick = { comment ->
                            replyTarget = ReplyTarget(
                                rpid = comment.rpid,
                                root = if (comment.root == 0L) comment.rpid else comment.root,
                                userName = comment.member.uname
                            )
                        }
                    )
                }
            }
            item {
                PagerBottomIndicator(lazyPagingItems)
            }
        }

        // 底部固定输入栏
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                AnimatedVisibility(
                    visible = replyTarget != null,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "回复 @${replyTarget?.userName}",
                            fontSize = 12.sp,
                            color = ColorPrimary
                        )
                        TextButton(
                            onClick = { replyTarget = null },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("取消", fontSize = 12.sp)
                        }
                    }
                }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("评论千万条，等你发一条", fontSize = 14.sp) },
                        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                        singleLine = true,
                        enabled = !isSending,
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0x05FCFAFA),
                            unfocusedContainerColor = Color(0xFFF8F8F8),
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            cursorColor = ColorPrimary
                        )
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            if (commentText.isNotBlank() && !isSending) {
                                viewModel.sendComment(
                                    oid = oid.toLongOrNull() ?: 0L,
                                    type = type,
                                    message = commentText,
                                    root = replyTarget?.root,
                                    parent = replyTarget?.rpid
                                )
                            }
                        },
                        enabled = commentText.isNotBlank() && !isSending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.Gray.copy(alpha = 0.3f),
                            disabledContentColor = Color.Black.copy(alpha = 0.5f)
                        )
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.Black
                            )
                        } else {
                            Text("发布", fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    // 可选：发送失败时显示 Snackbar
    if (sendResult.isError()) {
        val errorMsg = (sendResult as? BiliResponse.Error)?.msg ?: "发送失败"
        LaunchedEffect(sendResult) {
            // 可以显示 Snackbar，这里简单用临时状态处理
            kotlinx.coroutines.delay(1500)
            viewModel.clearSendResult()
        }
        // 简单提示：可以用 Toast 或 Snackbar，这里为了简洁不添加额外组件
    }
}
