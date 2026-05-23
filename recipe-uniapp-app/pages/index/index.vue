<template>
	<view class="index-page">
		<!-- 1. 顶部导航与搜索区 -->
		<view class="header-section">
			<u-navbar title="发现美食" :safe-area-inset-top="true" bg-color="#f8faf9" title-color="#006a63" :title-bold="true" :is-back="false" />
			
			<view class="search-and-filter">
				<view class="search-bar-wrap">
					<u-search 
						placeholder="搜索营养菜谱..." 
						v-model="keyword" 
						bg-color="#ffffff" 
						color="#191c1c" 
						placeholder-color="#becab9" 
						:show-action="false"
						height="80"
						@search="onSearch"
						@clear="onSearch"
						search-icon-color="#006a63"
					/>
				</view>
				<view class="filter-trigger" @click="showFilter = true" :class="{ 'filter-active': hasActiveFilters }">
					<u-icon name="filter" :color="hasActiveFilters ? '#ffffff' : '#006a63'" size="40"></u-icon>
					<view class="filter-dot" v-if="hasActiveFilters"></view>
				</view>
			</view>

			<!-- 家庭成员快速过滤 -->
			<view class="member-filter" v-if="familyMembers.length > 0">
				<view class="filter-scroll">
					<view class="filter-item family-filter" :class="{ active: searchStore.isFamilyMode }" @click="toggleFamilyMode">
						<view class="filter-avatar family-avatar"><u-icon name="grid-fill" size="28" /></view>
						<text class="filter-name">全家合餐</text>
					</view>
					<view class="filter-divider"></view>
					<view class="filter-item" :class="{ active: !searchStore.isFamilyMode && searchStore.selectedMemberId === member.id }" v-for="member in familyMembers" :key="member.id" @click="selectMember(member.id, member.roleName)">
						<view class="filter-avatar member-avatar">
							<text class="filter-avatar-text">{{ (member.roleName || '?').charAt(0) }}</text>
						</view>
						<text class="filter-name">{{ member.roleName }}</text>
					</view>
				</view>
			</view>
		</view>

		<!-- 2. 分类 Tabs (加大字号) -->
		<view class="tabs-container">
			<u-tabs 
				:list="tabList" 
				:current="currentTab" 
				@change="onTabChange" 
				bg-color="#f8faf9" 
				active-color="#006a63" 
				inactive-color="#6f7a6b" 
				lineWidth="40"
				lineHeight="6"
				:itemStyle="{ height: '88rpx', padding: '0 30rpx' }"
				:activeStyle="{ fontSize: '32rpx', fontWeight: 'bold', color: '#006a63' }"
				:inactiveStyle="{ fontSize: '28rpx', color: '#6f7a6b' }"
			/>
		</view>

		<!-- 3. 食谱瀑布流 -->
		<view class="recipe-container">
			<u-waterfall v-model="flowList" ref="uWaterfallRef">
				<template v-slot:left="{leftList}">
					<view class="recipe-card" v-for="item in leftList" :key="item.id" @click="goToDetail(item.id)">
						<view class="image-container">
							<u-image width="100%" mode="widthFix" :src="item.coverUrl" radius="32rpx 32rpx 0 0" />
							<view class="avoid-badge" v-if="shouldAvoid(item)">
								<u-icon name="warning-fill" color="#ba1a1a" size="20" />
								<text>不建议</text>
							</view>
						</view>
						<view class="card-info">
							<text class="recipe-name u-line-1">{{ item.recipeName }}</text>
							<view class="meta-row">
								<text class="kcal-text">{{ item.totalKcal }} kcal</text>
								<text class="time-text">{{ item.prepTimeMin }}min</text>
							</view>
							<view class="health-badges">
								<view class="h-badge sodium" v-if="item.isHighSodium === 0">低钠</view>
								<view class="h-badge gi" v-if="item.isHighGi === 0">低GI</view>
							</view>
						</view>
					</view>
				</template>
				<template v-slot:right="{rightList}">
					<view class="recipe-card" v-for="item in rightList" :key="item.id" @click="goToDetail(item.id)">
						<view class="image-container">
							<u-image width="100%" mode="widthFix" :src="item.coverUrl" radius="32rpx 32rpx 0 0" />
							<view class="avoid-badge" v-if="shouldAvoid(item)">
								<u-icon name="warning-fill" color="#ba1a1a" size="20" />
								<text>不建议</text>
							</view>
						</view>
						<view class="card-info">
							<text class="recipe-name u-line-1">{{ item.recipeName }}</text>
							<view class="meta-row">
								<text class="kcal-text">{{ item.totalKcal }} kcal</text>
								<text class="time-text">{{ item.prepTimeMin }}min</text>
							</view>
							<view class="health-badges">
								<view class="h-badge sodium" v-if="item.isHighSodium === 0">低钠</view>
								<view class="h-badge gi" v-if="item.isHighGi === 0">低GI</view>
							</view>
						</view>
					</view>
				</template>
			</u-waterfall>
			<u-empty v-if="flowList.length === 0 && loadStatus === 'nomore'" text="没找到符合条件的美食" icon="search" />
		</view>

		<u-loadmore :status="loadStatus" margin-top="40" margin-bottom="40" />

		<!-- 4. 筛选抽屉 -->
		<u-popup v-model="showFilter" mode="right" width="600rpx">
			<view class="filter-drawer">
				<view class="drawer-header">高级筛选</view>
				<scroll-view scroll-y class="drawer-content">
					<view class="filter-group">
						<view class="group-title">烹饪难度</view>
						<view class="options-grid">
							<view class="opt-btn" :class="{ active: filterForm.difficulty === 1 }" @click="filterForm.difficulty = 1">简易</view>
							<view class="opt-btn" :class="{ active: filterForm.difficulty === 2 }" @click="filterForm.difficulty = 2">适中</view>
							<view class="opt-btn" :class="{ active: filterForm.difficulty === 3 }" @click="filterForm.difficulty = 3">挑战</view>
						</view>
					</view>
					<view class="filter-group">
						<view class="group-title">控糖控盐</view>
						<view class="switch-row">
							<text>低钠推荐</text>
							<u-switch v-model="filterForm.lowSodiumOnly" active-color="#006a63" size="36" />
						</view>
						<view class="switch-row">
							<text>低GI推荐</text>
							<u-switch v-model="filterForm.lowGiOnly" active-color="#006a63" size="36" />
						</view>
					</view>
				</scroll-view>
				<view class="drawer-footer">
					<view class="reset-btn" @click="resetFilters">重置</view>
					<view class="confirm-btn" @click="applyFilters">应用筛选</view>
				</view>
			</view>
		</u-popup>

		<!-- 5. 悬浮按钮 -->
		<view class="fab-group">
			<view class="fab-item ai-meal" @click="generateMealPlan">
				<u-icon name="grid-fill" color="#fff" size="44" />
				<text>AI配餐</text>
			</view>
			<view class="fab-item ai-chat" @click="goToChat">
				<u-icon name="chat-fill" color="#00504a" size="44" />
				<text>问AI</text>
			</view>
		</view>
	</view>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue';
import { onLoad, onReachBottom, onPullDownRefresh, onShow } from '@dcloudio/uni-app';
import { recipeApi, familyApi, recommendApi } from '@/utils/api.js';
import { useUserStore } from '@/store/user.js';
import { useSearchStore } from '@/store/search.js';
import { PAGE_RECIPE_DETAIL, PAGE_CHAT } from '@/utils/pages.js';
import { getDictLabel, CUISINE_PREFS } from '@/utils/dict.js';

const userStore = useUserStore();
const searchStore = useSearchStore();
const uWaterfallRef = ref(null);

const keyword = ref('');
const currentTab = ref(0);
const tabList = ref([{ name: '推荐' }, { name: '快手菜' }, { name: '减脂' }, { name: '控糖' }]);
const flowList = ref([]);
const pageNo = ref(1);
const loadStatus = ref('loadmore');
const familyMembers = ref([]);
const showFilter = ref(false);

const filterForm = reactive({
	difficulty: null,
	maxSpicinessLevel: null,
	maxPrepTime: 60,
	lowSodiumOnly: false,
	lowGiOnly: false,
	reqAppliance: null
});

const hasActiveFilters = computed(() => {
	return filterForm.difficulty !== null || filterForm.lowSodiumOnly || filterForm.lowGiOnly;
});

onLoad(() => {
	fetchCuisineTypes();
	fetchData(true);
});

onShow(() => {
	if (userStore.isLoggedIn) loadFamilyMembers();
});

onReachBottom(() => {
	if (loadStatus.value === 'nomore' || loadStatus.value === 'loading') return;
	pageNo.value++;
	fetchData(false);
});

async function fetchCuisineTypes() {
	try {
		const res = await recipeApi.getCuisineTypes();
		if (res && Array.isArray(res)) {
			const cuisineTabs = res.map(code => ({ name: getDictLabel(CUISINE_PREFS, code), code }));
			tabList.value = [{ name: '推荐' }, { name: '快手菜' }, { name: '减脂' }, { name: '控糖' }, ...cuisineTabs];
		}
	} catch (e) {}
}

async function loadFamilyMembers() {
	const data = await familyApi.getMyFamily();
	if (data?.members) familyMembers.value = data.members;
}

async function fetchData(isRefresh = false) {
	if (isRefresh) {
		pageNo.value = 1;
		if (uWaterfallRef.value) uWaterfallRef.value.clear();
		flowList.value = [];
	}
	loadStatus.value = 'loading';

	const params = {
		pageNo: pageNo.value,
		pageSize: 10,
		keyword: keyword.value
	};

	// 1. 抽屉筛选条件
	if (filterForm.difficulty) params.difficulty = filterForm.difficulty;
	if (filterForm.lowSodiumOnly) params.isHighSodium = 0;
	if (filterForm.lowGiOnly) params.isHighGi = 0;

	// 2. Tab 筛选条件 (带防御判断)
	const currentIdx = parseInt(currentTab.value);
	const tab = tabList.value[currentIdx];
	if (tab) {
		if (currentIdx === 1) params.maxPrepTime = 30;
		else if (currentIdx === 2) params.maxKcal = 400;
		else if (currentIdx === 3) params.isHighGi = 0;
		else if (tab.code) params.cuisineType = tab.code;
	}

	try {
		const res = await recipeApi.queryPage(params);
		if (res && res.records) {
			if (isRefresh) flowList.value = res.records;
			else flowList.value.push(...res.records);
			loadStatus.value = flowList.value.length >= res.total ? 'nomore' : 'loadmore';
		} else {
			loadStatus.value = 'nomore';
		}
	} catch (e) {
		loadStatus.value = 'loadmore';
	}
}

// ⭐ 重要修复：u-tabs 的 change 事件处理
function onTabChange(item) {
	// uview-plus 返回的是 item 对象，我们需要找到它的索引数字
	const index = tabList.value.findIndex(t => t.name === item.name);
	currentTab.value = index;
	fetchData(true);
}

function onSearch() { fetchData(true); }

function resetFilters() {
	filterForm.difficulty = null;
	filterForm.lowSodiumOnly = false;
	filterForm.lowGiOnly = false;
}

function applyFilters() {
	showFilter.value = false;
	fetchData(true);
}

// 1. 选中单个成员的逻辑
function selectMember(id, name) {
	searchStore.setMember(id, name);
	
	// ❌ 删除原来的这行导致 Bug 的代码
	// keyword.value = name || ''; 
	
	// ✅ 进化功能：自动读取该成员的画像，并应用到筛选器中！
	const member = familyMembers.value.find(m => m.id === id);
	if (member) {
		// 假如该成员有高血压，自动开启“低钠推荐”
		filterForm.lowSodiumOnly = member.chronicDiseases?.includes('HYPERTENSION') || false;
		// 假如该成员有糖尿病，自动开启“低GI推荐”
		filterForm.lowGiOnly = member.chronicDiseases?.includes('DIABETES_2') || false;
	}
	
	fetchData(true);
}

// 2. 切回全家合餐的逻辑
function toggleFamilyMode() {
	searchStore.isFamilyMode ? searchStore.clearMember() : searchStore.setFamilyMode();
	
	// ✅ 切回全家模式时，重置刚才的个人专属过滤
	filterForm.lowSodiumOnly = false;
	filterForm.lowGiOnly = false;
	keyword.value = ''; // 顺便清空之前的异常搜索词
	
	fetchData(true);
}

function shouldAvoid(recipe) {
	return recipe.warningTags?.some(w => w.color === 'RED');
}

async function generateMealPlan() {
	if (!userStore.isLoggedIn) return uni.showToast({ title: '请先登录', icon: 'none' });

	// 【新增拦截逻辑】：如果家庭成员为 0，引导去完善个人档案
	if (!familyMembers.value || familyMembers.value.length === 0) {
		uni.showModal({
			title: '缺少健康档案',
			content: 'AI 主厨需要您的生理数据(身高/体重)与口味偏好来定制专属食谱。是否现在去完善？',
			confirmText: '立即完善',
			confirmColor: '#006a63',
			success: async (res) => {
				if (res.confirm) {
					uni.showLoading({ title: '准备档案中...' });
					try {
						// 触发获取/创建家庭，拿到 familyId
						const familyData = await familyApi.getMyFamily();
						uni.hideLoading();
						// 携带 isSelf 标识跳转到编辑页
						uni.navigateTo({ url: `/pages/family/member-edit?familyId=${familyData.familyId}&isSelf=1` });
					} catch (e) {
						uni.hideLoading();
					}
				}
			}
		});
		return;
	}
	
	uni.showLoading({ title: 'AI正在计算方案...' });
	try {
		const res = await recommendApi.generateMealPlan(3);
		if (res?.length) {
			uni.navigateTo({ url: `/pages/recommend/result?data=${encodeURIComponent(JSON.stringify(res))}` });
		}
	} catch (e) {
		// 这里的报错提示会更友好
		uni.showToast({ title: e.message || '推荐失败', icon: 'none' });
	} finally {
		uni.hideLoading();
	}
}

const goToDetail = (id) => uni.navigateTo({ url: `${PAGE_RECIPE_DETAIL}?recipeId=${id}` });
const goToChat = () => uni.navigateTo({ url: PAGE_CHAT });
</script>

<style lang="scss" scoped>
.index-page {
	min-height: 100vh;
	background-color: #f8faf9;
	padding-bottom: 220rpx;
}

.header-section {
	background: rgba(248, 250, 249, 0.96);
	backdrop-filter: blur(15px);
	position: sticky; top: 0; z-index: 100;
	padding-bottom: 24rpx;

	.search-and-filter {
		display: flex; align-items: center;
		padding: 10rpx 32rpx; gap: 20rpx;
		.search-bar-wrap { flex: 1; border-radius: 100rpx; box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.03); }
		.filter-trigger {
			width: 88rpx; height: 88rpx; background: #fff; border-radius: 28rpx;
			display: flex; align-items: center; justify-content: center;
			position: relative; box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.04);
			&.filter-active { background: #006a63; transform: scale(1.05); }
			.filter-dot { position: absolute; top: 16rpx; right: 16rpx; width: 14rpx; height: 14rpx; background: #ba1a1a; border: 3rpx solid #fff; border-radius: 50%; }
		}
	}
}

.member-filter {
	padding: 24rpx 32rpx 0;
	.filter-scroll { display: flex; align-items: center; gap: 24rpx; overflow-x: auto; &::-webkit-scrollbar { display: none; } }
	.filter-item { display: flex; flex-direction: column; align-items: center; gap: 10rpx; opacity: 0.7; transition: 0.3s; &.active { opacity: 1; transform: translateY(-2rpx); } }
	.filter-avatar { width: 88rpx; height: 88rpx; border-radius: 30rpx; background: #eceeed; color: #6f7a6b; display: flex; align-items: center; justify-content: center; }
	.active .filter-avatar { background: #e6f1f0; color: #006a63; border: 2rpx solid #006a63; box-shadow: 0 6rpx 20rpx rgba(0,106,99,0.1); }
	.filter-name { font-size: 24rpx; font-weight: 700; color: #6f7a6b; }
	.active .filter-name { color: #003a36; }
	.filter-divider { width: 2rpx; height: 60rpx; background: #e1e3e2; margin: 0 10rpx; }
}

.tabs-container {
	margin: 20rpx 0;
}

.recipe-container {
	padding: 10rpx 24rpx;
	.recipe-card {
		background: #fff; border-radius: 36rpx; margin: 12rpx;
		box-shadow: 0 8rpx 24rpx rgba(25, 28, 28, 0.04);
		overflow: hidden;
		.card-info {
			padding: 24rpx;
			.recipe-name { font-size: 30rpx; font-weight: 800; color: #191c1c; margin-bottom: 12rpx; }
			.meta-row { display: flex; justify-content: space-between; font-size: 24rpx; color: #6f7a6b; font-weight: 700; margin-bottom: 16rpx; .kcal-text { color: #006a63; } }
			.health-badges { display: flex; gap: 10rpx; .h-badge { font-size: 20rpx; padding: 4rpx 14rpx; border-radius: 8rpx; font-weight: 800; &.sodium { background: #e6f1f0; color: #006a63; } &.gi { background: #ebf5ec; color: #286b33; } } }
		}
	}
}

.filter-drawer {
	height: 100vh; background: #f8faf9; display: flex; flex-direction: column;
	.drawer-header { padding: 80rpx 40rpx 30rpx; font-size: 40rpx; font-weight: 900; color: #003a36; }
	.drawer-content { flex: 1; padding: 0 40rpx; .filter-group { margin-bottom: 60rpx; .group-title { font-size: 30rpx; font-weight: 800; color: #191c1c; margin-bottom: 30rpx; } .options-grid { display: flex; flex-wrap: wrap; gap: 20rpx; .opt-btn { padding: 20rpx 40rpx; background: #fff; border-radius: 24rpx; font-size: 26rpx; color: #6f7a6b; font-weight: 700; border: 2rpx solid #eceeed; &.active { background: #e6f1f0; border-color: #006a63; color: #006a63; } } } .switch-row { display: flex; justify-content: space-between; align-items: center; padding: 24rpx 0; font-size: 28rpx; color: #3f4a3c; font-weight: 700; } } }
	.drawer-footer { padding: 40rpx; display: flex; gap: 24rpx; background: #fff; .reset-btn { flex: 1; height: 100rpx; border-radius: 50rpx; background: #f2f4f3; display: flex; align-items: center; justify-content: center; color: #6f7a6b; font-weight: 700; } .confirm-btn { flex: 2; height: 100rpx; border-radius: 50rpx; background: #006a63; display: flex; align-items: center; justify-content: center; color: #fff; font-weight: 800; } }
}

.fab-group {
	position: fixed; bottom: 60rpx; right: 40rpx;
	display: flex; flex-direction: column; gap: 30rpx;
	.fab-item {
		width: 140rpx; height: 140rpx; border-radius: 44rpx;
		display: flex; flex-direction: column; align-items: center; justify-content: center;
		transition: 0.3s; &:active { transform: scale(0.9); }
		text { font-size: 24rpx; font-weight: 800; margin-top: 6rpx; }
		&.ai-meal { background: linear-gradient(135deg, #006a63, #40aba1); color: #fff; box-shadow: 0 12rpx 32rpx rgba(0, 106, 99, 0.3); }
		&.ai-chat { background: #fff; border: 2rpx solid #e1e3e2; color: #00504a; box-shadow: 0 8rpx 24rpx rgba(0, 0, 0, 0.08); }
	}
}
</style>