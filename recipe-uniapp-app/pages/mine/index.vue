<template>
	<view class="mine-page">
		<!-- 顶部背景 + 用户信息区 (高端深青色沉浸式头部) -->
		<view class="header-bg">
			<view class="status-bar-placeholder" />
			<text class="page-title">个人中心</text>
		</view>

		<!-- 登录状态：已登录 -->
		<view v-if="userStore.isLoggedIn" class="content">
			<!-- 头像 + 昵称卡片（悬浮在背景之上，Bento风格） -->
			<view class="user-card">
				<view class="avatar-wrap">
					<view class="avatar-inner">
						<text class="avatar-char">{{ userStore.avatarText }}</text>
					</view>
				</view>
				<view class="user-info">
					<text class="nickname">{{ userStore.nickname }}</text>
					<view class="user-tag">
						<u-icon name="checkmark-circle-fill" size="28" color="#40aba1" />
						<text class="tag-text">账号正常</text>
					</view>
				</view>
				<view class="arrow-wrap">
					<u-icon name="arrow-right" size="24" color="#becab9" />
				</view>
			</view>

			<!-- 数据统计行 -->
			<view class="stats-row">
				<view class="stat-item">
					<text class="stat-num">{{ stats.familyCount }}</text>
					<text class="stat-label">家庭成员</text>
				</view>
				<view class="stat-divider" />
				<view class="stat-item">
					<text class="stat-num">{{ stats.recipeCount }}</text>
					<text class="stat-label">推荐食谱</text>
				</view>
				<view class="stat-divider" />
				<view class="stat-item">
					<text class="stat-num">{{ stats.daysUsed }}</text>
					<text class="stat-label">使用天数</text>
				</view>
			</view>

			<!-- 功能菜单 (Bento风格) -->
			<view class="menu-section">
				<view class="menu-item" @click="nav.toFamily()">
					<view class="menu-left">
						<view class="menu-icon-wrap" style="background: #e6f1f0;">
							<u-icon name="account-fill" size="36" color="#006a63" />
						</view>
						<text class="menu-label">家庭档案</text>
					</view>
					<view class="menu-right">
						<text class="menu-desc">管理家庭成员画像</text>
						<u-icon name="arrow-right" size="24" color="#becab9" />
					</view>
				</view>

				<view class="menu-divider" />

				<view class="menu-item" @click="nav.toList()">
					<view class="menu-left">
						<view class="menu-icon-wrap" style="background: #fff5e5;">
							<u-icon name="list-dot" size="40" color="#835500" />
						</view>
						<text class="menu-label">购物清单</text>
					</view>
					<view class="menu-right">
						<text class="menu-desc">食材采购列表</text>
						<u-icon name="arrow-right" size="24" color="#becab9" />
					</view>
				</view>

				<view class="menu-divider" />
				
				<view class="menu-divider" />
				<view class="menu-item" @click="nav.toRecord()">
				    <view class="menu-left">
				        <view class="menu-icon-wrap" style="background: #e6f0ff;">
				            <u-icon name="calendar-fill" size="40" color="#0066ff" />
				        </view>
				        <text class="menu-label">饮食记录</text>
				    </view>
				    <view class="menu-right">
				        <text class="menu-desc">历史打卡与统计</text>
				        <u-icon name="arrow-right" size="24" color="#becab9" />
				    </view>
				</view>
				
				<view class="menu-divider" />

				<view class="menu-item" @click="showAbout">
					<view class="menu-left">
						<view class="menu-icon-wrap" style="background: #ebf5ec;">
							<u-icon name="info-circle-fill" size="36" color="#286b33" />
						</view>
						<text class="menu-label">关于应用</text>
					</view>
					<view class="menu-right">
						<text class="menu-desc">v1.0.0</text>
						<u-icon name="arrow-right" size="24" color="#becab9" />
					</view>
				</view>
			</view>

			<!-- 退出登录按钮 -->
			<view class="logout-section">
				<u-button
					text="退出登录"
					shape="circle"
					@click="handleLogout"
					:custom-style="{
						background: '#ffffff',
						color: '#ba1a1a',
						border: '2rpx solid #ffdad6',
						height: '96rpx',
						fontSize: '32rpx',
						fontWeight: 'bold',
						fontFamily: 'Plus Jakarta Sans, sans-serif',
						boxShadow: '0 8rpx 24rpx rgba(186, 26, 26, 0.05)'
					}"
				/>
			</view>

			<!-- 版权信息 -->
			<text class="copyright">© 2026 智慧食谱 · 陈旭毕业设计</text>
		</view>

		<!-- 未登录状态 (Elegant Empty State) -->
		<view v-else class="not-logged-in">
			<view class="not-login-icon-wrap">
				<u-icon name="account-fill" size="100" color="#e1e3e2" />
			</view>
			<text class="not-login-tip">您还未登录</text>
			<text class="not-login-sub">登录后可查看个人信息和家庭档案健康数据</text>
			<u-button
				shape="circle"
				text="立即登录"
				icon="account"
				@click="toLoginPage"
				:custom-style="{ 
					background: 'linear-gradient(135deg, #006a63, #40aba1)', 
					color: '#fff',
					border: 'none', 
					width: '420rpx', 
					height: '96rpx', 
					fontSize: '32rpx',
					fontWeight: 'bold',
					fontFamily: 'Plus Jakarta Sans, sans-serif',
					boxShadow: '0 12rpx 32rpx rgba(0, 106, 99, 0.25)',
					marginTop: '40rpx'
				}"
			/>
		</view>
	</view>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useUserStore } from '@/store/user.js';
import { PAGE_LOGIN } from '@/utils/pages.js';
import nav from '@/utils/nav.js';
import { onShow } from '@dcloudio/uni-app';

const userStore = useUserStore();

// 统计数据（暂用占位值，后续接入真实接口时替换）
const stats = reactive({
	familyCount: 0,
	recipeCount: 0,
	daysUsed: 1,
});

// 每次切换到此 Tab 时更新统计数据
onShow(() => {
	// 简易计算使用天数（从首次注册到现在）
	const firstLogin = uni.getStorageSync('firstLoginTime');
	if (!firstLogin && userStore.isLoggedIn) {
		uni.setStorageSync('firstLoginTime', Date.now());
		stats.daysUsed = 1;
	} else if (firstLogin) {
		stats.daysUsed = Math.max(1, Math.ceil((Date.now() - Number(firstLogin)) / 86400000));
	}
});

// ===================== 业务方法 =====================

/** 退出登录 */
function handleLogout() {
	uni.showModal({
		title: '确认退出',
		content: '退出后需要重新登录才能使用完整功能',
		confirmColor: '#ff4d4f',
		success(res) {
			if (res.confirm) {
				userStore.logout();
				uni.showToast({ title: '已退出登录', icon: 'success', duration: 1200 });
				setTimeout(() => nav.toLogin(), 1200);
			}
		}
	});
}

/** 跳转到登录页 */
function toLoginPage() {
	nav.navigate(PAGE_LOGIN);
}

/** 关于应用弹窗 */
function showAbout() {
	uni.showModal({
		title: '智慧食谱 v1.0',
		content: '基于家庭健康画像的智能饮食推荐系统\n\n技术栈：Uni-app + Spring Boot 3 + AI推荐\n作者：陈旭',
		showCancel: false
	});
}
</script>

<style lang="scss" scoped>
// @import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@600;700;800&family=Manrope:wght@400;500;600;700;800&display=swap');

.mine-page {
	min-height: 100vh;
	background-color: #f8faf9;
	font-family: 'Manrope', sans-serif;
}

// 统一 Bento Box 卡片样式
@mixin bento-card {
	background: #ffffff;
	border-radius: 32rpx;
	box-shadow: 0 8rpx 32rpx rgba(25, 28, 28, 0.04);
	border: 2rpx solid rgba(190, 202, 185, 0.15);
}

/* 顶部深青色沉浸式背景 */
.header-bg {
	width: 100%;
	height: 420rpx;
	background: linear-gradient(160deg, #00504a 0%, #006a63 60%, #40aba1 100%);
	padding-top: 80rpx;
	position: relative;
	border-radius: 0 0 60rpx 60rpx;
}

.status-bar-placeholder {
	height: var(--status-bar-height, 44rpx);
}

.page-title {
	display: block;
	text-align: center;
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 36rpx;
	font-weight: 800;
	color: #ffffff;
	letter-spacing: 2rpx;
}

/* ===== 已登录状态 ===== */
.content {
	padding: 0 32rpx 60rpx;
	margin-top: -180rpx; /* 卡片悬浮到背景上 */
	position: relative;
	z-index: 10;
}

/* 用户信息卡片 (Bento) */
.user-card {
	@include bento-card;
	display: flex;
	align-items: center;
	padding: 40rpx 32rpx;
	margin-bottom: 24rpx;
}

.avatar-wrap {
	margin-right: 32rpx;
	flex-shrink: 0;
}

.avatar-inner {
	width: 120rpx;
	height: 120rpx;
	background: #e6f1f0;
	border-radius: 36rpx; /* NurtureCurator标志性的Squircle圆角 */
	display: flex;
	align-items: center;
	justify-content: center;
	border: 4rpx solid #ffffff;
	box-shadow: 0 8rpx 20rpx rgba(0, 106, 99, 0.15);
}

.avatar-char {
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 52rpx;
	font-weight: 800;
	color: #006a63;
}

.user-info {
	flex: 1;
	display: flex;
	flex-direction: column;
	justify-content: center;
	gap: 8rpx;
}

.nickname {
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 40rpx;
	font-weight: 800;
	color: #191c1c;
	line-height: 1.2;
}

.user-tag {
	display: flex;
	align-items: center;
	gap: 8rpx;
	background: #f2f4f3;
	padding: 4rpx 16rpx 4rpx 8rpx;
	border-radius: 100rpx;
	align-self: flex-start;
}

.tag-text {
	font-family: 'Manrope', sans-serif;
	font-size: 22rpx;
	font-weight: 600;
	color: #6f7a6b;
}

.arrow-wrap {
	width: 64rpx;
	height: 64rpx;
	background: #f8faf9;
	border-radius: 50%;
	display: flex;
	align-items: center;
	justify-content: center;
}

/* 数据统计行 (Bento) */
.stats-row {
	@include bento-card;
	display: flex;
	align-items: center;
	justify-content: space-around;
	padding: 36rpx 0;
	margin-bottom: 24rpx;
}

.stat-item {
	display: flex;
	flex-direction: column;
	align-items: center;
	flex: 1;
}

.stat-num {
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 44rpx;
	font-weight: 800;
	color: #006a63;
	margin-bottom: 4rpx;
}

.stat-label {
	font-family: 'Manrope', sans-serif;
	font-size: 24rpx;
	font-weight: 600;
	color: #6f7a6b;
}

.stat-divider {
	width: 2rpx;
	height: 60rpx;
	background: #eceeed;
}

/* 菜单区 (Bento) */
.menu-section {
	@include bento-card;
	padding: 16rpx 32rpx;
}

.menu-item {
	display: flex;
	align-items: center;
	justify-content: space-between;
	padding: 32rpx 0;
	transition: opacity 0.2s;
	&:active { opacity: 0.7; }
}

.menu-left {
	display: flex;
	align-items: center;
	gap: 24rpx;
}

.menu-right {
	display: flex;
	align-items: center;
	gap: 12rpx;
}

.menu-desc {
	font-family: 'Manrope', sans-serif;
	font-size: 26rpx;
	font-weight: 500;
	color: #9aa49d;
}

.menu-icon-wrap {
	width: 72rpx;
	height: 72rpx;
	border-radius: 20rpx;
	display: flex;
	align-items: center;
	justify-content: center;
}

.menu-label {
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 30rpx;
	color: #191c1c;
	font-weight: 700;
}

.menu-divider {
	height: 2rpx;
	background: #f2f4f3;
}

/* 退出登录 */
.logout-section {
	margin-top: 48rpx;
	padding: 0 16rpx;
}

/* 版权 */
.copyright {
	display: block;
	text-align: center;
	font-family: 'Manrope', sans-serif;
	font-weight: 500;
	font-size: 24rpx;
	color: #becab9;
	margin-top: 60rpx;
}

/* ===== 未登录状态 (Elegant Empty State) ===== */
.not-logged-in {
	display: flex;
	flex-direction: column;
	align-items: center;
	justify-content: center;
	padding-top: 240rpx;
	padding-bottom: 60rpx;
}

.not-login-icon-wrap {
	width: 200rpx;
	height: 200rpx;
	background: #f2f4f3;
	border-radius: 50%;
	display: flex;
	align-items: center;
	justify-content: center;
	margin-bottom: 32rpx;
}

.not-login-tip {
	font-family: 'Plus Jakarta Sans', sans-serif;
	font-size: 40rpx;
	font-weight: 800;
	color: #191c1c;
	margin-bottom: 16rpx;
}

.not-login-sub {
	font-family: 'Manrope', sans-serif;
	font-size: 28rpx;
	color: #6f7a6b;
	text-align: center;
	line-height: 1.6;
	padding: 0 60rpx;
}
</style>