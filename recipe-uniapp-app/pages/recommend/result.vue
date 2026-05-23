<template>
	<view class="recommend-result-page">
		<!-- 自定义导航栏 -->
		<view class="custom-navbar" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="navbar-content">
				<view class="back-btn" @click="goBack">
					<u-icon name="arrow-left" size="22" color="#fff"></u-icon>
				</view>
				<text class="navbar-title">AI 智能配餐</text>
				<view class="navbar-right"></view>
			</view>
		</view>

		<view class="page-content" :style="{ paddingTop: (statusBarHeight + 44) + 'px' }">
			<!-- 顶部说明卡片 -->
			<view class="header-card">
				<view class="header-icon">
					<u-icon name="star-fill" color="#006a63" size="48"></u-icon>
				</view>
				<view class="header-info">
					<text class="header-title">为您精心搭配</text>
					<text class="header-desc">已为您筛选并组合出符合全家健康需求的餐单</text>
				</view>
			</view>

			<!-- 推荐菜品列表 (卡片式布局) -->
			<view class="recipe-list">
				<view 
					class="recipe-card" 
					v-for="(recipe, index) in recommendList" 
					:key="recipe.id"
					:class="{ 'selected': selectedRecipes.has(recipe.id) }"
					@click="goToDetail(recipe.id)"
				>
					<!-- 多选框 (悬浮在卡片左上角) -->
					<view class="checkbox" @click.stop="toggleSelect(recipe.id)">
						<view class="checkbox-inner" :class="{'is-checked': selectedRecipes.has(recipe.id)}">
							<u-icon v-if="selectedRecipes.has(recipe.id)" name="checkbox-mark" color="#fff" size="24" />
						</view>
					</view>

					<!-- 卡片上半部分：高清大图 -->
					<view class="card-image-section">
						<image :src="recipe.coverUrl" mode="aspectFill" class="recipe-image"></image>
						<view class="cuisine-tag">{{ getCuisineName(recipe.cuisineType) }}</view>
						
						<!-- 换一换按钮 -->
						<view class="swap-btn" @click.stop="substituteRecipe(recipe.id, index)">
							<u-loading-icon v-if="substitutingIndex === index" mode="circle" color="#FFF" size="24"></u-loading-icon>
							<u-icon v-else name="reload" color="#fff" size="28"></u-icon>
							<text v-if="substitutingIndex === index">寻找中</text>
						</view>
					</view>
					
					<!-- 卡片下半部分：菜品信息 -->
					<view class="card-info-section">
						<text class="recipe-name">{{ recipe.recipeName }}</text>
						
						<!-- 核心数据展示 -->
						<view class="core-data-row">
							<view class="data-item">
								<text class="data-value">{{ recipe.totalKcal || 0 }}</text>
								<text class="data-label">大卡</text>
							</view>
							<view class="data-divider" />
							<view class="data-item">
								<text class="data-value">{{ recipe.totalProteinG ? recipe.totalProteinG.toFixed(1) : '0' }}</text>
								<text class="data-label">蛋白</text>
							</view>
							<view class="data-divider" />
							<view class="data-item">
								<text class="data-value">{{ recipe.totalPurineMg ? recipe.totalPurineMg.toFixed(0) : '0' }}</text>
								<text class="data-label">嘌呤</text>
							</view>
							<view class="data-divider" />
							<view class="data-item">
								<text class="data-value">{{ recipe.prepTimeMin || 0 }}</text>
								<text class="data-label">分钟</text>
							</view>
						</view>
						
						<!-- AI 预警标签 -->
						<view class="warning-tags" v-if="recipe.warningTags && recipe.warningTags.length > 0">
							<view 
								v-for="(warn, wIndex) in recipe.warningTags" 
								:key="wIndex" 
								class="warning-tag"
								:class="getWarningClass(warn.color)"
							>
								<u-icon :name="getWarningIcon(warn.color)" :size="20" :color="getWarningColor(warn.color)"></u-icon>
								<text class="warning-text">{{ warn.roleName || warn.role_name }}: {{ warn.reason }}</text>
							</view>
						</view>
						
						<!-- 健康标签 (无预警时显示) -->
						<view class="health-tags" v-else>
							<view class="health-tag safe" v-if="recipe.isHighSodium === 0"><u-icon name="heart-fill" color="#40aba1" size="20"></u-icon><text>低钠友好</text></view>
							<view class="health-tag safe" v-if="recipe.isHighGi === 0"><u-icon name="star-fill" color="#66aa6a" size="20"></u-icon><text>低GI选择</text></view>
							<view class="health-tag safe"><u-icon name="happy-fill" color="#006a63" size="20"></u-icon><text>全家适宜</text></view>
						</view>
					</view>
				</view>
			</view>

			<!-- 底部按钮 -->
			<view class="footer-actions">
				<u-button 
					type="primary" 
					shape="circle" 
					:custom-style="{ background: '#006a63', width: '100%', height: '100rpx' }"
					:disabled="selectedRecipes.size === 0"
					@click="generateShoppingList"
				>
					<u-icon name="shopping-cart" color="#fff" size="36"></u-icon>
					<text style="margin-left: 16rpx; font-size: 32rpx; font-weight: bold;">生成购物清单 (已选{{ selectedRecipes.size }}道)</text>
				</u-button>
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { recommendApi, dietPlanApi } from '@/utils/api.js';
import { getDictLabel, CUISINE_PREFS } from '@/utils/dict.js';

const recommendList = ref([]);
const selectedRecipes = ref(new Set());
const statusBarHeight = ref(0);
const substitutingIndex = ref(-1);

const getStatusBarHeight = () => {
	const systemInfo = uni.getSystemInfoSync();
	statusBarHeight.value = systemInfo.statusBarHeight || 0;
};

const goBack = () => uni.navigateBack();

onLoad((options) => {
	getStatusBarHeight();
	if (options.data) {
		try {
			const data = JSON.parse(decodeURIComponent(options.data));
			recommendList.value = data;
			data.forEach(recipe => selectedRecipes.value.add(recipe.id));
		} catch (e) {
			console.error('解析推荐数据失败:', e);
			uni.showToast({ title: '数据加载失败', icon: 'none' });
		}
	}
});

const toggleSelect = (recipeId) => {
	if (selectedRecipes.value.has(recipeId)) {
		selectedRecipes.value.delete(recipeId);
	} else {
		selectedRecipes.value.add(recipeId);
	}
	selectedRecipes.value = new Set(selectedRecipes.value);
};

const getCuisineName = (code) => getDictLabel(CUISINE_PREFS, code) || '推荐菜系';
const getWarningClass = (color) => ({ 'RED': 'red', 'YELLOW': 'yellow', 'GREEN': 'green' })[color] || '';
const getWarningIcon = (color) => ({ 'RED': 'error-circle-fill', 'YELLOW': 'warning-fill', 'GREEN': 'checkmark-circle-fill' })[color] || 'info-circle-fill';
const getWarningColor = (color) => ({ 'RED': '#ba1a1a', 'YELLOW': '#704800', 'GREEN': '#006a63' })[color] || '#666';

const goToDetail = (recipeId) => uni.navigateTo({ url: `/pages/recipe/detail?recipeId=${recipeId}` });

const substituteRecipe = async (recipeId, index) => {
	if (substitutingIndex.value !== -1) return;
	substitutingIndex.value = index;
	
	uni.showLoading({ title: 'AI寻找替代方案...', mask: true });
	try {
		const newRecipe = await recommendApi.substituteRecipe(recipeId);
		if (newRecipe) {
			recommendList.value[index] = newRecipe;
			uni.showToast({ title: '已成功替换', icon: 'success' });
		} else {
			uni.showToast({ title: '未找到合适替代方案', icon: 'none' });
		}
	} catch (e) {
		console.error('替换失败:', e);
		uni.showToast({ title: e.message || '替换失败，请稍后重试', icon: 'none' });
	} finally {
		uni.hideLoading();
		substitutingIndex.value = -1;
	}
};

const generateShoppingList = async () => {
	if (selectedRecipes.value.size === 0) {
		return uni.showToast({ title: '请至少选择一道菜', icon: 'none' });
	}
	
	const selectedData = recommendList.value.filter(recipe => selectedRecipes.value.has(recipe.id));
	uni.setStorageSync('current_rich_recipes', selectedData);
	
	const ids = Array.from(selectedRecipes.value);
	
	uni.showLoading({ title: '正在同步清单...' });
	try {
		await dietPlanApi.saveTodayPlan({ mealType: 3, recipeIds: ids });
		uni.showToast({ title: '清单已生成', icon: 'success' });
		setTimeout(() => uni.switchTab({ url: '/pages/list/index' }), 1200);
	} catch (e) {
		console.error('同步清单失败', e);
		uni.showToast({ title: '生成失败，请重试', icon: 'none' });
	} finally {
		uni.hideLoading();
	}
};
</script>

<style lang="scss" scoped>
/* 定义基础颜色变量，方便统一管理 */
$primary-color: #006a63;
$secondary-color: #40aba1;
$background-color: #f8faf9;
$text-color-dark: #191c1c;
$text-color-medium: #6f7a6b;
$text-color-light: #ffffff;
$border-color-light: #e1e3e2;
$card-shadow-color: rgba(0, 0, 0, 0.04);
$card-selected-border: #006a63;

.recommend-result-page { min-height: 100vh; background-color: $background-color; }
.custom-navbar { position: fixed; top: 0; left: 0; right: 0; z-index: 999; background: linear-gradient(135deg, $primary-color 0%, $secondary-color 100%); }
.navbar-content { height: 44px; display: flex; align-items: center; justify-content: space-between; padding: 0 16rpx; }
.back-btn, .navbar-right { width: 44px; height: 44px; display: flex; align-items: center; justify-content: center; }
.navbar-title { font-size: 34rpx; font-weight: 600; color: $text-color-light; flex: 1; text-align: center; }
.page-content { padding: 32rpx; padding-bottom: 200rpx; }

.header-card {
	background: $text-color-light; border-radius: 32rpx; padding: 40rpx; margin-bottom: 32rpx;
	display: flex; align-items: center; gap: 24rpx;
	box-shadow: 0 8rpx 32rpx rgba($primary-color, 0.08);
}
.header-icon { width: 88rpx; height: 88rpx; background: #e6f1f0; border-radius: 24rpx; display: flex; align-items: center; justify-content: center; }
.header-title { font-size: 34rpx; font-weight: 800; color: darken($primary-color, 10%); display: block; margin-bottom: 8rpx; }
.header-desc { font-size: 26rpx; color: $text-color-medium; }

.recipe-list { display: flex; flex-direction: column; gap: 32rpx; }

.recipe-card {
	background: $text-color-light; border-radius: 32rpx;
	box-shadow: 0 8rpx 32rpx $card-shadow-color;
	position: relative; transition: all 0.3s ease; border: 4rpx solid transparent;
	overflow: hidden;
	&:active { transform: translateY(-4rpx); box-shadow: 0 12rpx 48rpx rgba($card-shadow-color, 1.2); }
	&.selected { border-color: $card-selected-border; box-shadow: 0 8rpx 32rpx rgba($primary-color, 0.15); }
}

.checkbox {
	position: absolute; top: 24rpx; left: 24rpx; z-index: 20;
	width: 56rpx; height: 56rpx; background: rgba(255,255,255,0.85);
	backdrop-filter: blur(8px); border-radius: 50%;
	display: flex; align-items: center; justify-content: center;
	box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.1);
	.checkbox-inner {
		width: 44rpx; height: 44rpx; border: 3rpx solid $border-color-light; border-radius: 50%;
		transition: all 0.3s;
		&.is-checked { background: $primary-color; border-color: $primary-color; }
	}
}

.card-image-section {
	width: 100%; height: 320rpx; position: relative; overflow: hidden;
	.recipe-image { width: 100%; height: 100%; object-fit: cover; border-radius: 32rpx 32rpx 0 0; }
	.cuisine-tag {
		position: absolute; bottom: 20rpx; right: 20rpx;
		background: rgba(0,0,0,0.5); backdrop-filter: blur(8px);
		color: $text-color-light; padding: 8rpx 20rpx; border-radius: 100rpx; font-size: 22rpx; font-weight: 700;
	}
	
	.swap-btn {
		position: absolute; top: 24rpx; right: 24rpx; z-index: 20;
		width: 100rpx; height: 56rpx; background: rgba(0,0,0,0.6); backdrop-filter: blur(8px);
		border-radius: 100rpx; display: flex; align-items: center; justify-content: center;
		gap: 8rpx; color: $text-color-light; font-size: 22rpx; font-weight: 700;
		transition: all 0.3s;
		&:active { transform: scale(0.95); }
	}
}

.card-info-section {
	padding: 24rpx 32rpx 32rpx;
	.recipe-name {
		font-size: 38rpx; font-weight: 800; color: $text-color-dark; display: block;
		margin-bottom: 24rpx; line-height: 1.4;
	}
}

.core-data-row {
	display: flex; justify-content: space-around; background: $background-color;
	border-radius: 20rpx; padding: 24rpx 0; margin-bottom: 24rpx;
	.data-item { text-align: center; flex: 1; }
	.data-value { font-size: 36rpx; font-weight: 800; color: $text-color-dark; display: block; }
	.data-label { font-size: 22rpx; color: $text-color-medium; margin-top: 4rpx; display: block; }
	.data-divider { width: 2rpx; height: 50rpx; background: $border-color-light; margin: auto 0; }
}

.warning-tags, .health-tags { display: flex; flex-direction: column; gap: 12rpx; }
.warning-tag, .health-tag { display: flex; align-items: center; gap: 12rpx; padding: 12rpx 20rpx; border-radius: 12rpx; font-weight: 700; }
.warning-tag.red { background: #ffdad6; .warning-text { color: #93000a; } }
.warning-tag.yellow { background: #ffddb4; .warning-text { color: #704800; } }
.warning-tag.green { background: #abf4ac; .warning-text { color: #002107; } }
.warning-text { font-size: 24rpx; }
.health-tag.safe { background: #e6f1f0; color: $primary-color; font-size: 24rpx; }

.footer-actions {
	position: fixed; bottom: 0; left: 0; right: 0; z-index: 100;
	background: $text-color-light; padding: 24rpx 32rpx calc(24rpx + env(safe-area-inset-bottom));
	box-shadow: 0 -4rpx 20rpx rgba(0, 0, 0, 0.05);
}
</style>