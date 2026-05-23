<template>
	<view class="chat-page">
		<!-- 1. 自定义沉浸式导航栏 -->
		<view class="custom-navbar" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="navbar-content">
				<view class="back-btn" @click="goBack">
					<u-icon name="arrow-left" size="22" color="#fff"></u-icon>
				</view>
				<text class="navbar-title">AI 智能管家</text>
				<view class="navbar-right"></view>
			</view>
		</view>
		
		<!-- 2. 聊天内容区 -->
		<view class="chat-container" :style="{ paddingTop: (statusBarHeight + 44) + 'px' }">
			<scroll-view 
				class="message-list" 
				scroll-y 
				:scroll-top="scrollTop"
				:scroll-with-animation="true"
				enhanced
				:show-scrollbar="false"
			>
				<view class="welcome-box">
					<view class="welcome-icon">🍲</view>
					<text class="welcome-text">AI 主厨正在为您精打细算</text>
				</view>
				
				<view 
					v-for="(message, index) in messages" 
					:key="index"
					class="message-item"
					:class="message.type === 'user' ? 'user-row' : 'ai-row'"
				>
					<!-- AI 头像 -->
					<view v-if="message.type === 'ai'" class="avatar-box ai-avatar">
						<u-icon name="man-add-fill" color="#006a63" size="24"></u-icon>
					</view>
					
					<view class="bubble-wrap">
						<view class="bubble-content" :class="message.type === 'user' ? 'user-bubble' : 'ai-bubble'">
							
							<!-- 【修改点】根据发送者类型区分渲染方式 -->
							<!-- 用户消息：保持普通文本展示 -->
							<text v-if="message.type === 'user'" class="msg-text">{{ message.content }}</text>
							
							<!-- AI消息：使用 zero-markdown-view 渲染 -->
							<!-- 开启 aiMode=true 能完美适配你下面的 typeWriterEffect 流式打字机效果 -->
							<zero-markdown-view 
								v-else
								:markdown="message.content" 
								:aiMode="true"
								themeColor="#006a63"
							></zero-markdown-view>

							<!-- 参考来源展示 -->
							<view v-if="message.sources && message.sources.length > 0" class="sources-box">
								<view class="source-divider"></view>
								<text class="source-label">数据来源：</text>
								<view class="source-tags">
									<text class="s-tag" v-for="(src, si) in message.sources" :key="si">{{ src }}</text>
								</view>
							</view>
						</view>
					</view>
					
					<!-- 用户头像 (可选，此处使用首字母或默认图标) -->
					<view v-if="message.type === 'user'" class="avatar-box user-avatar">
						<text>{{ userStore.nickname ? userStore.nickname.charAt(0) : '我' }}</text>
					</view>
				</view>
				
				<!-- 输入状态指示器 -->
				<view v-if="isTyping" class="message-item ai-row">
					<view class="avatar-box ai-avatar">
						<u-icon name="man-add-fill" color="#006a63" size="24"></u-icon>
					</view>
					<view class="typing-indicator">
						<view class="dot"></view>
						<view class="dot"></view>
						<view class="dot"></view>
					</view>
				</view>
				
				<!-- 底部留白 -->
				<view style="height: 40rpx;"></view>
			</scroll-view>
		</view>
		
		<!-- 3. 底部交互区 (快捷提问 + 输入框) -->
		<view class="bottom-area">
			<view class="quick-questions" v-if="messages.length <= 1">
				<scroll-view scroll-x class="quick-scroll" :show-scrollbar="false">
					<view class="quick-item" v-for="(q, qi) in quickQuestions" :key="qi" @click="askQuick(q)">
						{{ q }}
					</view>
				</scroll-view>
			</view>
			
			<view class="input-panel">
				<view class="input-container">
					<input 
						v-model="inputValue" 
						placeholder="询问营养、禁忌或菜谱..." 
						class="chat-input"
						:maxlength="200"
						confirm-type="send"
						@confirm="sendMessage"
					/>
					<view 
						class="send-btn" 
						@click="sendMessage"
						:class="{ 'btn-active': inputValue.trim() && !isLoading }"
					>
						<u-icon name="arrow-upward" size="24" color="#fff"></u-icon>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue';
import { useUserStore } from '@/store/user';
import { chatAsk } from '@/utils/api';

const userStore = useUserStore();
const messages = ref([
	{
		type: 'ai',
		content: '您好！我是您的 AI 营养管家。我已经准备好为您和您的家人制定健康的膳食建议了。\n\n您可以问我：\n- 高血压能吃红烧肉吗？\n- 推荐一些补钙的家常菜\n- 减脂期间晚餐怎么吃？',
		sources: []
	}
]);
const inputValue = ref('');
const scrollTop = ref(0);
const isLoading = ref(false);
const isTyping = ref(false);
const statusBarHeight = ref(0);

const quickQuestions = ref([
	'高血压饮食禁忌',
	'减脂晚餐推荐',
	'痛风不能吃什么？',
	'番茄的营养价值'
]);

onMounted(() => {
	const systemInfo = uni.getSystemInfoSync();
	statusBarHeight.value = systemInfo.statusBarHeight || 0;
});

const goBack = () => uni.navigateBack();

const askQuick = (question) => {
	inputValue.value = question;
	sendMessage();
};

const sendMessage = async () => {
	if (!inputValue.value.trim() || isLoading.value) return;
	
	const userMessage = inputValue.value.trim();
	messages.value.push({ type: 'user', content: userMessage });
	inputValue.value = '';
	
	await nextTick();
	scrollToBottom();
	
	isLoading.value = true;
	isTyping.value = true;
	
	try {
		const history = messages.value
			.slice(-6)
			.map(m => ({ role: m.type === 'user' ? 'user' : 'assistant', content: m.content }));
		
		const res = await chatAsk({ question: userMessage, history });
		isTyping.value = false;
		
		if (res && res.answer) {
			const aiMsgIndex = messages.value.push({ type: 'ai', content: '', sources: res.sources ||[] }) - 1;
			await typeWriterEffect(res.answer, aiMsgIndex);
		}
	} catch (error) {
		isTyping.value = false;
		messages.value.push({ type: 'ai', content: '连接超时，请检查网络设置。' });
	} finally {
		isLoading.value = false;
	}
};

const typeWriterEffect = async (text, index) => {
	for (let i = 0; i <= text.length; i++) {
		messages.value[index].content = text.slice(0, i);
		if (i % 3 === 0) {
			await nextTick();
			scrollToBottom();
		}
		await new Promise(resolve => setTimeout(resolve, 30));
	}
};

const scrollToBottom = () => {
	setTimeout(() => {
		scrollTop.value += 1000;
	}, 100);
};
</script>

<style lang="scss" scoped>
/* 样式保留你原来的设定，不干扰插件运行 */
.chat-page {
	min-height: 100vh;
	background-color: #f8faf9;
	display: flex;
	flex-direction: column;
}

/* 1. 导航栏 */
.custom-navbar {
	position: fixed; top: 0; left: 0; right: 0; z-index: 1000;
	background: linear-gradient(135deg, #006a63 0%, #40aba1 100%);
}
.navbar-content {
	height: 44px; display: flex; align-items: center; justify-content: space-between;
	padding: 0 20rpx;
	.navbar-title { font-size: 32rpx; font-weight: 800; color: #fff; }
	.back-btn, .navbar-right { width: 80rpx; height: 80rpx; display: flex; align-items: center; justify-content: center; }
}

/* 2. 聊天内容 */
.chat-container { flex: 1; overflow: hidden; }
.message-list { height: 100%; padding: 30rpx 32rpx; box-sizing: border-box; }

.welcome-box {
	display: flex; flex-direction: column; align-items: center;
	margin-bottom: 50rpx; opacity: 0.6;
	.welcome-icon { font-size: 60rpx; margin-bottom: 10rpx; }
	.welcome-text { font-size: 22rpx; color: #6f7a6b; font-weight: 700; text-transform: uppercase; letter-spacing: 2rpx; }
}

.message-item {
	display: flex; margin-bottom: 40rpx;
	&.user-row { justify-content: flex-end; }
	&.ai-row { justify-content: flex-start; }
}

.avatar-box {
	width: 80rpx; height: 80rpx; border-radius: 24rpx; /* Squircle */
	display: flex; align-items: center; justify-content: center;
	flex-shrink: 0;
}
.ai-avatar { background: #e6f1f0; border: 2rpx solid #c8dcd9; }
.user-avatar { 
	background: #006a63; color: #fff; font-weight: 800; font-size: 32rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 106, 99, 0.2);
}

.bubble-wrap { max-width: 72%; margin: 0 20rpx; }
.bubble-content {
	padding: 24rpx 30rpx; border-radius: 30rpx;
	font-size: 28rpx; line-height: 1.6; position: relative;
	box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.02);
}

.ai-bubble {
	background: #ffffff; color: #191c1c; border-top-left-radius: 4rpx;
	border: 1rpx solid rgba(190, 202, 185, 0.3);
}
.user-bubble {
	background: linear-gradient(135deg, #006a63 0%, #40aba1 100%);
	color: #ffffff; border-top-right-radius: 4rpx;
}

.sources-box {
	margin-top: 20rpx;
	.source-divider { height: 1rpx; background: #eceeed; margin-bottom: 16rpx; }
	.source-label { font-size: 20rpx; color: #9aa49d; font-weight: 700; }
	.source-tags { 
		display: flex; flex-wrap: wrap; gap: 10rpx; margin-top: 8rpx;
		.s-tag { font-size: 20rpx; color: #006a63; background: #e6f1f0; padding: 2rpx 12rpx; border-radius: 6rpx; font-weight: 700; }
	}
}

/* 输入指示器 */
.typing-indicator {
	display: flex; gap: 8rpx; padding: 24rpx 30rpx; background: #fff; 
	border-radius: 30rpx; border-top-left-radius: 4rpx; margin-left: 20rpx;
	.dot {
		width: 12rpx; height: 12rpx; background: #006a63; border-radius: 50%;
		animation: blink 1.4s infinite; opacity: 0.3;
		&:nth-child(2) { animation-delay: 0.2s; }
		&:nth-child(3) { animation-delay: 0.4s; }
	}
}
@keyframes blink { 0% { opacity: 0.3; } 50% { opacity: 1; } 100% { opacity: 0.3; } }

/* 3. 底部区域 */
.bottom-area {
	background: rgba(255, 255, 255, 0.95);
	backdrop-filter: blur(20px);
	padding-bottom: env(safe-area-inset-bottom);
}

.quick-questions {
	padding: 20rpx 0;
	.quick-scroll { 
		white-space: nowrap; width: 100%; padding: 0 32rpx; box-sizing: border-box;
		.quick-item {
			display: inline-block; padding: 14rpx 28rpx; background: #ffffff;
			border: 2rpx solid #e1e3e2; border-radius: 40rpx;
			font-size: 24rpx; color: #3f4a3c; font-weight: 700;
			margin-right: 16rpx; transition: 0.2s;
			&:active { background: #e6f1f0; border-color: #006a63; color: #006a63; }
		}
	}
}

.input-panel {
	padding: 20rpx 32rpx 30rpx;
	.input-container {
		display: flex; align-items: center; background: #f2f4f3;
		border-radius: 32rpx; padding: 10rpx 10rpx 10rpx 30rpx;
		.chat-input { flex: 1; height: 80rpx; font-size: 28rpx; color: #191c1c; }
		.send-btn {
			width: 80rpx; height: 80rpx; border-radius: 24rpx;
			background: #becab9; display: flex; align-items: center; justify-content: center;
			transition: 0.3s;
			&.btn-active { background: #006a63; box-shadow: 0 4rpx 12rpx rgba(0, 106, 99, 0.3); }
		}
	}
}
</style>