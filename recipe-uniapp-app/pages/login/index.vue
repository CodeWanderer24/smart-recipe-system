<template>
	<view class="page-container">
		<!-- 顶部沉浸式图片与色彩蒙层 (替换为更符合医疗健康的柔和青色渐变) -->
		<view class="top-header">
			<image src="https://images.unsplash.com/photo-1490645935967-10de6ba17061?auto=format&fit=crop&w=400&q=80" class="bg-img" mode="aspectFill" />
			<view class="overlay"></view>
			<view class="brand-box">
				<text class="brand-title">智慧食谱</text>
				<text class="brand-slogan">用科学数据，吃出健康与活力</text>
			</view>
		</view>

		<!-- 悬浮登录面板 (Bento Box 风格) -->
		<view class="auth-panel">
			<view class="panel-header">
				<text class="login-title">手机快捷登录</text>
				<view class="title-decoration"></view>
			</view>

			<!-- 手机号输入框 -->
			<view class="input-wrap">
				<view class="icon-box">
					<!-- 主题色改为深青色 #006a63 -->
					<u-icon name="phone-fill" size="40" color="#006a63" />
				</view>
				<u-input
					v-model="phone"
					type="number"
					placeholder="请输入11位手机号"
					maxlength="11"
					border="none"
					clearable
					confirm-type="done"
					:adjust-position="true"
					:customStyle="{
						height: '100rpx',
						fontSize: '32rpx',
						fontFamily: 'Manrope, sans-serif',
						paddingLeft: '20rpx',
						color: '#191c1c'
					}"
				/>
			</view>

			<!-- 验证码输入框 -->
			<view class="input-wrap">
				<view class="icon-box">
					<u-icon name="lock-fill" size="40" color="#006a63" />
				</view>
				<u-input
					v-model="code"
					type="number"
					placeholder="请输入验证码"
					maxlength="6"
					border="none"
					clearable
					confirm-type="done"
					:adjust-position="true"
					:customStyle="{
						height: '100rpx',
						fontSize: '32rpx',
						fontFamily: 'Manrope, sans-serif',
						paddingLeft: '20rpx',
						color: '#191c1c'
					}"
				/>
				<!-- 验证码按钮样式调整为浅色背景+深色字的质感 -->
				<view class="code-btn" :class="{ disabled: !canSendCode }" @click="handleSendCode">
					{{ codeBtnText }}
				</view>
			</view>

			<!-- 登录按钮 -->
			<view class="submit-wrap">
				<u-button
					:loading="loading"
					:customStyle="{
						height: '110rpx',
						borderRadius: '100rpx',
						background: canSubmit ? 'linear-gradient(135deg, #006a63, #40aba1)' : '#e1e3e2',
						color: canSubmit ? '#ffffff' : '#6f7a6b',
						fontSize: '34rpx',
						fontFamily: 'Plus Jakarta Sans, sans-serif',
						fontWeight: '700',
						border: 'none',
						boxShadow: canSubmit ? '0 16rpx 40rpx rgba(0, 106, 99, 0.25)' : 'none',
						transition: 'all 0.3s cubic-bezier(0.4, 0, 0.2, 1)'
					}"
					@click="handleLogin"
				>
					{{ loading ? '登录中...' : '立即登录' }}
				</u-button>
			</view>

			<view class="hint-text">
				<text>未注册的手机号验证后将自动免费创建账号</text>
			</view>

			<!-- 底部协议 -->
			<view class="footer-agreement">
				<u-icon name="checkmark-circle-fill" size="28" color="#becab9" />
				<text class="text-gray" style="margin-left: 12rpx;">登录即代表同意</text>
				<text class="text-primary">《用户协议》</text>
				<text class="text-gray">与</text>
				<text class="text-primary">《隐私政策》</text>
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { authApi } from '@/utils/api.js';
import { useUserStore } from '@/store/user.js';
import nav from '@/utils/nav.js';

const userStore = useUserStore();

const phone = ref('');
const code = ref('');
const loading = ref(false);
const codeLoading = ref(false);
const codeCountdown = ref(0);
const codeTimer = ref(null);

const isPhoneValid = computed(() => /^1[3-9]\d{9}$/.test(phone.value));
const isCodeValid = computed(() => code.value.length === 6);
const canSendCode = computed(() => isPhoneValid.value && codeCountdown.value === 0 && !codeLoading.value);
const canSubmit = computed(() => isPhoneValid.value && isCodeValid.value && !loading.value);
const codeBtnText = computed(() => codeCountdown.value > 0 ? `${codeCountdown.value}s后重试` : '获取验证码');

async function handleSendCode() {
	if (!canSendCode.value) return;
	
	codeLoading.value = true;
	try {
		await authApi.sendCode(phone.value);
		uni.showToast({ title: '验证码已发送', icon: 'success' });
		
		// 开始倒计时
		codeCountdown.value = 60;
		codeTimer.value = setInterval(() => {
			if (codeCountdown.value > 0) {
				codeCountdown.value--;
			} else {
				clearInterval(codeTimer.value);
				codeTimer.value = null;
			}
		}, 1000);
	} catch (err) {
		console.error('发送验证码失败', err);
	} finally {
		codeLoading.value = false;
	}
}

async function handleLogin() {
	if (!canSubmit.value) return;
	loading.value = true;

	try {
		const loginVO = await authApi.login(phone.value, code.value);
		userStore.setLoginInfo(loginVO);

		// 【修改跳转逻辑】
		if (loginVO.isNewUser) {
			uni.showToast({ title: '账号创建成功，请完善健康档案', icon: 'none' });
			setTimeout(async () => {
				try {
					// 新用户首次登录，先拉取/触发创建默认家庭
					const familyData = await familyApi.getMyFamily();
					// 跳转到档案填写页，并携带 isSelf 标识
					uni.reLaunch({
						url: `/pages/family/member-edit?familyId=${familyData.familyId}&isSelf=1`
					});
				} catch (e) {
					nav.toIndex();
				}
			}, 1000);
		} else {
			uni.showToast({ title: '登录成功', icon: 'success' });
			setTimeout(() => nav.toIndex(), 1000);
		}

	} catch (err) {
		console.error('登录失败', err);
	} finally {
		loading.value = false;
	}
}
</script>

<style lang="scss" scoped>
/* 引入 NurtureCurator 使用的字体 */
// @import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@600;700;800&family=Manrope:wght@400;500;600;700&display=swap');

.page-container {
	min-height: 100vh;
	background-color: #f8faf9; /* 替换为高端的淡灰绿色背景 */
	font-family: 'Manrope', sans-serif;
}

.top-header {
	height: 640rpx;
	position: relative;
	.bg-img { 
		width: 100%; 
		height: 100%; 
		position: absolute; 
		object-fit: cover; 
	}
	.overlay { 
		position: absolute; 
		top: 0; left: 0; right: 0; bottom: 0; 
		/* 修改为符合医疗健康主题的青色/翠绿色渐变 */
		background: linear-gradient(to bottom, rgba(0,33,23,0.1) 0%, rgba(0, 106, 99, 0.85) 100%); 
	}
	.brand-box {
		position: absolute; 
		top: 220rpx; 
		left: 60rpx;
		.brand-title { 
			font-family: 'Plus Jakarta Sans', sans-serif;
			font-size: 72rpx; 
			color: #ffffff; 
			font-weight: 800; 
			margin-bottom: 24rpx; 
			display: block; 
			letter-spacing: -2rpx; /* 标题增加紧凑感 */
			text-shadow: 0 4rpx 16rpx rgba(0, 32, 29, 0.4); 
		}
		.brand-slogan { 
			font-size: 30rpx; 
			color: rgba(255,255,255,0.9); 
			font-weight: 500;
			text-shadow: 0 2rpx 8rpx rgba(0, 32, 29, 0.3); 
		}
	}
}

.auth-panel {
	background: #ffffff;
	border-radius: 60rpx 60rpx 0 0;
	padding: 70rpx 50rpx 0rpx;
	margin-top: -120rpx; /* 增加一点重叠区域，更具悬浮感 */
	position: relative;
	z-index: 20;
	min-height: calc(100vh - 520rpx);
	/* 使用极淡的阴影和细微的边框，体现现代 UI 质感 */
	box-shadow: 0 -16rpx 48rpx rgba(25, 28, 28, 0.06);
	border-top: 2rpx solid rgba(190, 202, 185, 0.2); 
	box-sizing: border-box;
	display: flex;
	flex-direction: column;

	.panel-header {
		margin-bottom: 70rpx;
		position: relative;
		display: inline-block;
		.login-title { 
			font-family: 'Plus Jakarta Sans', sans-serif;
			font-size: 48rpx; 
			font-weight: 800; 
			color: #191c1c; 
			position: relative; 
			z-index: 2;
			letter-spacing: -1rpx;
		}
		/* 标题底部增加一个小巧的装饰条，增加精致感 */
		.title-decoration {
			position: absolute;
			bottom: 4rpx;
			left: 0;
			width: 60rpx;
			height: 12rpx;
			background-color: #8ef4e9; /* 亮青色点缀 */
			border-radius: 6rpx;
			z-index: 1;
		}
	}

	.input-wrap {
		display: flex;
		align-items: center;
		height: 116rpx;
		background-color: #ffffff;
		border-radius: 28rpx; /* 增大圆角，符合 bento 风格 */
		margin-bottom: 36rpx;
		padding: 0 32rpx;
		/* 默认状态使用浅色边框 */
		border: 2rpx solid #e1e3e2;
		transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
		
		&:focus-within {
			background-color: #ffffff;
			/* 聚焦时使用主品牌色 #006a63 */
			border-color: #006a63;
			box-shadow: 0 8rpx 24rpx rgba(0, 106, 99, 0.08);
			transform: translateY(-2rpx);
		}
		
		.icon-box { 
			flex-shrink: 0; 
			margin-right: 12rpx; 
			display: flex;
			align-items: center;
			justify-content: center;
		}
		
		.code-btn {
			flex-shrink: 0;
			padding: 16rpx 32rpx;
			border-radius: 100rpx;
			/* 使用浅青色底深青色字，高端且不抢戏 */
			background: #e6f1f0;
			color: #006a63;
			font-size: 26rpx;
			font-weight: 700;
			cursor: pointer;
			transition: all 0.3s;
			
			&:active {
				transform: scale(0.95);
			}
			
			&.disabled {
				background: #f2f4f3;
				color: #9aa49d;
				cursor: not-allowed;
				&:active {
					transform: none;
				}
			}
		}
	}

	.submit-wrap { 
		margin-top: 60rpx; 
	}
	
	.hint-text { 
		text-align: center; 
		margin-top: 40rpx; 
		font-size: 26rpx; 
		color: #6f7a6b; /* NurtureCurator 的浅文字色 */
		font-weight: 500;
	}
	
	.footer-agreement {
		margin-top: auto; 
		padding-bottom: 80rpx; 
		padding-top: 60rpx;
		display: flex; 
		justify-content: center; 
		align-items: center; 
		font-size: 24rpx;
		font-weight: 500;
		.text-gray { color: #6f7a6b; }
		.text-primary { 
			color: #006a63; 
			font-weight: 700; 
			/* 给协议增加一点交互感 */
			transition: opacity 0.2s;
			&:active { opacity: 0.7; }
		}
	}
}
</style>