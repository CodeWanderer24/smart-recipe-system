<template>
	<view class="ai-meal-engine">
		<!-- 1. 沉浸式 AI 状态栏 -->
		<u-navbar 
			title="AI 营养管家" 
			autoBack 
			placeholder 
			bgColor="transparent" 
			titleStyle="color: #FFFFFF; font-weight: 800; font-family: 'Plus Jakarta Sans';"
			leftIconColor="#FFFFFF"
		/>

		<!-- 2. 动态 Hero 区域 -->
		<view class="hero-section">
			<view class="hero-bg"></view>
			<view class="hero-content">
				<view class="ai-avatar-wrap">
					<view class="ai-pulse"></view>
					<text class="ai-emoji">🤖</text>
				</view>
				<view class="ai-chat-bubble">
					<text class="chat-text">你好！我已分析了您家 {{ memberCount }} 位成员的健康画像。准备好开启今日营养餐单了吗？</text>
				</view>
			</view>
		</view>

		<view class="main-body">
			<!-- 3. 策略生成卡片 (Generate Bento) -->
			<view class="bento-card action-card" :class="{ 'is-loading': isLoading }">
				<view class="strategy-info">
					<text class="s-title">今日晚餐配餐策略</text>
					<text class="s-desc">包含：1汤 + 2热菜 + 1主食</text>
				</view>
				<view class="generate-trigger" @click="generateMealPlan">
					<view class="trigger-inner">
						<u-icon v-if="!isLoading" name="magic-stick" color="#FFF" size="28"></u-icon>
						<u-loading-icon v-else mode="circle" color="#FFF" size="24"></u-loading-icon>
						<text>{{ isLoading ? '正在精算...' : '一键生成' }}</text>
					</view>
				</view>
			</view>

			<!-- 4. 推荐结果列表 -->
			<view class="result-container" v-if="recommendList.length > 0">
				<view class="section-header">
					<text class="title">推荐餐单建议</text>
					<view class="regen-btn" @click="generateMealPlan">
						<u-icon name="reload" color="#006A63" size="14"></u-icon>
						<text>重新规划</text>
					</view>
				</view>

				<view class="recipe-grid">
					<view class="recipe-bento" v-for="(recipe, index) in recommendList" :key="recipe.id">
						<!-- 卡片顶部：类型与替换 -->
						<view class="bento-top">
							<text class="type-tag">{{ index === 3 ? '汤品' : '主菜' }}</text>
							<view class="swap-icon" @click.stop="substituteRecipe(recipe.id, index)">
								<u-icon name="reload" color="#9AA49D" size="16"></u-icon>
							</view>
						</view>

						<!-- 卡片主体：点击跳转详情 -->
						<view class="bento-main" @click="goToDetail(recipe.id)">
							<view class="img-wrap">
								<image :src="recipe.coverUrl" mode="aspectFill" class="recipe-img" />
							</view>
							
							<view class="info-wrap">
								<text class="name">{{ recipe.recipeName }}</text>
								<view class="meta-row">
									<text class="m-val">{{ recipe.totalKcal }}<text class="u">kcal</text></text>
									<text class="m-divider">·</text>
									<text class="m-val">{{ recipe.prepTimeMin }}<text class="u">min</text></text>
								</view>
								
								<!-- 核心视觉升级：家庭成员适配仪表盘 -->
								<view class="family-fit-panel" v-if="recipe.warningTags?.length">
									<text class="fit-label">成员适宜度</text>
									<view class="avatar-row">
										<view 
											v-for="(warn, wIndex) in recipe.warningTags" :key="wIndex"
											class="member-avatar-ring"
											:class="warn.color.toLowerCase()"
										>
											<view class="avatar-dot">{{ (warn.roleName || warn.role_name).charAt(0) }}</view>
											<!-- 风险气泡提示 -->
											<view v-if="warn.color !== 'GREEN'" class="risk-pop">{{ warn.reason }}</view>
										</view>
									</view>
								</view>
							</view>
						</view>
					</view>
				</view>

				<!-- 5. 底部固定确认栏 -->
				<view class="fixed-footer">
					<view class="confirm-btn" @click="confirmDietPlan">
						<text>确认方案 · 生成购物清单</text>
						<u-icon name="arrow-right" color="#FFF" size="20"></u-icon>
					</view>
				</view>
			</view>

			<!-- 空状态或加载占位 -->
			<view v-else-if="!isLoading" class="empty-state">
				<image class="empty-img" src="https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=Minimalist robot chef thinking, 3D clay style, soft green background&image_size=square" />
				<text class="empty-text">点击上方“一键生成”开始配餐</text>
			</view>
		</view>

		<!-- 智能替换遮罩 -->
		<view class="glass-overlay" v-if="substitutingIndex !== -1">
			<u-loading-icon mode="circle" color="#006A63" size="30"></u-loading-icon>
			<text>AI正在寻找替代方案...</text>
		</view>
	</view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { recommendApi, dietPlanApi } from '@/utils/api.js';
import { useUserStore } from '@/store/user.js';
import { PAGE_RECIPE_DETAIL, PAGE_LIST } from '@/utils/pages.js';

const userStore = useUserStore();
const isLoading = ref(false);
const recommendList = ref([]);
const substitutingIndex = ref(-1);
const memberCount = ref(3); // 示例数据

async function generateMealPlan() {
	if (!userStore.isLoggedIn) return uni.showToast({ title: '请先登录', icon: 'none' });
	
	isLoading.value = true;
	try {
		const res = await recommendApi.generateMealPlan(3);
		recommendList.value = res || [];
		if(res.length > 0) uni.vibrateShort();
	} finally {
		isLoading.value = false;
	}
}

async function substituteRecipe(id, idx) {
	substitutingIndex.value = idx;
	try {
		const res = await recommendApi.substituteRecipe(id);
		if (res) recommendList.value[idx] = res;
	} finally {
		substitutingIndex.value = -1;
	}
}

async function confirmDietPlan() {
	uni.showLoading({ title: '同步清单...' });
	try {
		const ids = recommendList.value.map(r => r.id);
		await dietPlanApi.saveTodayPlan({ mealType: 3, recipeIds: ids });
		uni.showToast({ title: '方案已确认' });
		setTimeout(() => uni.switchTab({ url: PAGE_LIST }), 1500);
	} finally {
		uni.hideLoading();
	}
}

const goToDetail = (id) => uni.navigateTo({ url: `${PAGE_RECIPE_DETAIL}?recipeId=${id}` });
</script>

<style lang="scss" scoped>
.ai-meal-engine {
	min-height: 100vh;
	background: #F8FAF9;
	padding-bottom: 200rpx;
}

/* Hero Section 沉浸式头部 */
.hero-section {
	position: absolute; top: 0; left: 0; right: 0; height: 500rpx; overflow: hidden;
	.hero-bg {
		position: absolute; inset: 0;
		background: linear-gradient(160deg, #00504A 0%, #006A63 60%, #40ABA1 100%);
		border-radius: 0 0 80rpx 80rpx;
	}
}

.hero-content {
	position: relative; z-index: 2; padding: 180rpx 40rpx 0;
	display: flex; align-items: center; gap: 30rpx;
}

.ai-avatar-wrap {
	position: relative; width: 120rpx; height: 120rpx;
	background: #FFF; border-radius: 40rpx;
	display: flex; align-items: center; justify-content: center;
	.ai-emoji { font-size: 60rpx; }
	.ai-pulse {
		position: absolute; inset: -10rpx; border: 4rpx solid rgba(255,255,255,0.4);
		border-radius: 44rpx; animation: pulse 2s infinite;
	}
}

.ai-chat-bubble {
	flex: 1; background: rgba(255,255,255,0.15); backdrop-filter: blur(10px);
	padding: 24rpx 30rpx; border-radius: 30rpx 30rpx 30rpx 0;
	border: 1px solid rgba(255,255,255,0.2);
	.chat-text { color: #FFF; font-size: 26rpx; line-height: 1.5; font-weight: 600; }
}

.main-body { position: relative; z-index: 10; padding: 40rpx 32rpx; margin-top: 20rpx; }

/* 生成卡片 */
.action-card {
	background: #FFFFFF; border-radius: 48rpx; padding: 48rpx;
	display: flex; justify-content: space-between; align-items: center;
	margin-bottom: 40rpx; box-shadow: 0 10rpx 40rpx rgba(0, 106, 99, 0.08);
	
	.strategy-info {
		.s-title { font-size: 32rpx; font-weight: 800; color: #191C1C; display: block; }
		.s-desc { font-size: 24rpx; color: #9AA49D; margin-top: 8rpx; display: block; }
	}
	
	.generate-trigger {
		width: 180rpx; height: 180rpx; background: #E6F1F0; border-radius: 50%;
		display: flex; align-items: center; justify-content: center; padding: 12rpx;
		.trigger-inner {
			width: 100%; height: 100%; background: #006A63; border-radius: 50%;
			display: flex; flex-direction: column; align-items: center; justify-content: center;
			color: #FFF; font-size: 24rpx; font-weight: 800; gap: 8rpx;
		}
	}
}

/* 食谱卡片网格 */
.recipe-bento {
	background: #FFFFFF; border-radius: 40rpx; padding: 30rpx; margin-bottom: 30rpx;
	box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.03);
	
	.bento-top {
		display: flex; justify-content: space-between; align-items: center; margin-bottom: 20rpx;
		.type-tag { font-size: 20rpx; font-weight: 800; color: #006A63; background: #E6F1F0; padding: 6rpx 20rpx; border-radius: 100rpx; }
		.swap-icon { padding: 10rpx; }
	}
	
	.bento-main { display: flex; gap: 24rpx; }
	.img-wrap { width: 220rpx; height: 220rpx; border-radius: 32rpx; overflow: hidden; }
	.recipe-img { width: 100%; height: 100%; }
	
	.info-wrap {
		flex: 1; display: flex; flex-direction: column;
		.name { font-size: 34rpx; font-weight: 800; color: #191C1C; line-height: 1.3; margin-bottom: 12rpx; }
		.meta-row { 
			display: flex; align-items: center; gap: 10rpx; margin-bottom: 20rpx;
			.m-val { font-size: 26rpx; font-weight: 700; color: #191C1C; .u { font-size: 20rpx; color: #9AA49D; margin-left: 4rpx; } }
			.m-divider { color: #E1E3E2; }
		}
	}
}

/* 家庭成员适配仪表盘 */
.family-fit-panel {
	background: #F8FAF9; padding: 16rpx 20rpx; border-radius: 24rpx;
	.fit-label { font-size: 18rpx; font-weight: 800; color: #9AA49D; text-transform: uppercase; margin-bottom: 12rpx; display: block; }
	.avatar-row { display: flex; gap: 12rpx; }
	
	.member-avatar-ring {
		position: relative; width: 56rpx; height: 56rpx; border-radius: 50%; padding: 4rpx;
		&.green { background: #abf4ac; } &.yellow { background: #ffddb4; } &.red { background: #ffdad6; }
		
		.avatar-dot { 
			width: 100%; height: 100%; background: #FFF; border-radius: 50%; 
			display: flex; align-items: center; justify-content: center;
			font-size: 22rpx; font-weight: 800; color: #191C1C;
		}
		
		.risk-pop {
			position: absolute; bottom: 110%; left: 50%; transform: translateX(-50%);
			background: #191C1C; color: #FFF; font-size: 18rpx; padding: 4rpx 12rpx;
			border-radius: 8rpx; white-space: nowrap; pointer-events: none; opacity: 0;
		}
		&:hover .risk-pop { opacity: 1; }
	}
}

/* 固定底部 */
.fixed-footer {
	position: fixed; bottom: 0; left: 0; right: 0; padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	background: rgba(248, 250, 249, 0.8); backdrop-filter: blur(15px); z-index: 100;
	.confirm-btn {
		height: 110rpx; background: #006A63; border-radius: 55rpx;
		display: flex; align-items: center; justify-content: center; gap: 16rpx;
		color: #FFF; font-weight: 800; font-size: 30rpx; box-shadow: 0 10rpx 30rpx rgba(0,106,99,0.3);
	}
}

.glass-overlay {
	position: fixed; inset: 0; background: rgba(255,255,255,0.7); backdrop-filter: blur(10px);
	z-index: 1000; display: flex; flex-direction: column; align-items: center; justify-content: center;
	gap: 20rpx; color: #006A63; font-weight: 700;
}

@keyframes pulse {
	0% { transform: scale(1); opacity: 0.8; }
	50% { transform: scale(1.1); opacity: 0.4; }
	100% { transform: scale(1); opacity: 0.8; }
}
</style>