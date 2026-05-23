<template>
	<view class="list-page">
		<!-- 导航栏背景色与页面背景融合 -->
		<u-navbar title="购物清单" :safe-area-inset-top="true" bg-color="#F4F7F6" title-color="#0A7065" :title-bold="true" :fixed="true" :is-back="false" />

		<!-- 空状态 -->
		<view class="empty-state" v-if="!hasShoppingList && !loading">
			<view class="empty-illustration">
				<u-icon name="list-dot" size="140" color="#B2D0CE" />
			</view>
			<text class="empty-title">尚未生成购物清单</text>
			<text class="empty-desc">让AI为您推荐个性化菜谱，并一键生成今日采购清单吧。</text>
			<view class="action-btn-wrap">
				<u-button shape="circle" icon="star-fill" text="让AI为我推荐" @click="goToIndex" 
					:custom-style="{ 
						background: 'linear-gradient(135deg, #0A7065, #14B8A6)', color: '#fff', border: 'none', 
						width: '460rpx', height: '100rpx', fontSize: '32rpx', fontWeight: 'bold',
						boxShadow: '0 16rpx 40rpx rgba(10, 112, 101, 0.3)'
					}" />
			</view>

			<!-- 常备食材卡片 -->
			<view class="staple-section">
				<view class="staple-header">
					<view class="icon-box">
						<u-icon name="bag-fill" size="36" color="#0A7065" />
					</view>
					<text class="staple-title">家中常备食材</text>
				</view>
				<view class="staple-tags">
					<u-tag v-for="item in stapleItems" :key="item.name" :text="item.name" :plain="!item.checked"
						:bg-color="item.checked ? '#E6F2F1' : '#FFFFFF'" 
						:color="item.checked ? '#0A7065' : '#4B5563'"
						:border-color="item.checked ? '#E6F2F1' : '#E5E7EB'" 
						shape="circle" @click="toggleStaple(item)"
						custom-style="margin-right: 20rpx; margin-bottom: 20rpx; padding: 12rpx 28rpx; font-weight: 600; font-size: 26rpx; box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.02);"
					/>
				</view>
				<text class="staple-hint">点击标记已有食材，生成清单时会自动排除</text>
			</view>
		</view>

		<!-- 加载状态 -->
		<view class="loading-state" v-if="loading">
			<u-loading-icon mode="circle" size="60" color="#0A7065" />
			<text class="loading-text">正在拉取最新采购计划...</text>
		</view>

		<!-- 清单内容区域 -->
		<view class="content-wrap" v-else-if="hasShoppingList">
			<!-- 概览卡片 -->
			<view class="summary-card">
				<view class="summary-left">
					<view class="date-row">
						<view class="icon-box">
							<u-icon name="calendar-fill" size="44" color="#0A7065" />
						</view>
						<text class="date-text">今日采购</text>
					</view>
					<text class="progress-label">已买 {{ boughtCount }} / 共 {{ totalCount }}</text>
				</view>
				<view class="summary-right">
					<!-- ⭐ 修复：属性名应为 percentage，并调整大小 -->
					<u-circle-progress :percentage="progressPercent" active-color="#0A7065" inactive-color="#E6F2F1" :width="65" :border-width="6">
						<view class="circle-progress-text">
							<text class="percent-val">{{ progressPercent }}</text>
							<text class="percent-sym">%</text>
						</view>
					</u-circle-progress>
				</view>
			</view>

			<!-- 已选菜谱展示 -->
			<view class="selected-recipes-card" v-if="selectedRecipes.length > 0">
				<view class="card-header">
					<text class="card-title">今日餐单档案</text>
				</view>
				<view class="recipe-detail-list">
					<!-- ⭐ 修复：为卡片添加点击事件 -->
					<view class="recipe-meta-card" v-for="recipe in selectedRecipes" :key="recipe.id" @click="goToRecipeDetail(recipe.id)">
						<view class="meta-card-inner">
							<image :src="recipe.coverUrl" mode="aspectFill" class="r-thumb"></image>
							
							<view class="r-content">
								<view class="r-top">
									<text class="r-name">{{ recipe.recipeName }}</text>
									<!-- ⭐ 修复：包装标签和箭头，使其同行显示 -->
									<view class="cuisine-arrow">
										<text class="r-cuisine">{{ getCuisineName(recipe.cuisineType) }}</text>
										<u-icon name="arrow-right" color="#9CA3AF" size="24" style="margin-left: 8rpx;"></u-icon>
									</view>
								</view>
								
								<view class="r-data">
									<view class="data-item"><text class="d-icon">🔥</text><text>{{ recipe.totalKcal || 0 }} kcal</text></view>
									<view class="data-item"><text class="d-icon">🥩</text><text>{{ recipe.totalProteinG || 0 }}g</text></view>
									<view class="data-item" :class="{'danger-text': recipe.totalPurineMg > 150}"><text class="d-icon">💧</text><text>{{ recipe.totalPurineMg || 0 }}mg</text></view>
								</view>
							</view>
						</view>
						
						<view class="r-warnings" v-if="recipe.warningTags && recipe.warningTags.length > 0">
							<view class="w-tag" v-for="(w, idx) in recipe.warningTags" :key="idx" 
								:class="w.color === 'RED' ? 'w-red' : (w.color === 'YELLOW' ? 'w-yellow' : 'w-green')">
								{{ w.roleName || w.role_name }}: {{ w.reason }}
							</view>
						</view>
					</view>
				</view>
			</view>

			<view class="kitchenware-card" v-if="kitchenwareList.length > 0">
				<view class="card-header">
					<text class="card-title">特殊厨具准备</text>
				</view>
				<view class="kitchenware-list">
					<view class="kitchenware-item" v-for="(item, index) in kitchenwareList" :key="index">
						<u-icon name="checkmark-circle-fill" size="32" color="#14B8A6" />
						<text class="kitchenware-name">{{ getApplianceName(item) }}</text>
					</view>
				</view>
			</view>

			<!-- 分区清单卡片 -->
			<view class="category-block" v-for="area in groupedItems" :key="area.category">
				<view class="category-title" :class="{'title-completed': area.isAllChecked}">
					<view class="title-left">
						<view class="title-icon-bg"><u-icon :name="getCategoryIcon(area.category)" size="36" color="#0A7065" /></view>
						<text class="title-text">{{ area.category }}</text>
					</view>
					<text class="title-count">{{ area.items.filter(i => i.checked).length }} / {{ area.items.length }}</text>
				</view>
				
				<view class="item-list">
					<view class="list-item" v-for="(item) in area.items" :key="item.id" @click="toggleStatus(item)">
						<view class="item-left">
							<view class="checkbox-wrapper" :class="{'is-checked': item.checked}">
								<u-icon v-if="item.checked" name="checkbox-mark" color="#fff" size="24" />
							</view>
							<view class="item-info">
								<text class="item-name" :class="{'text-checked': item.checked}">{{ item.name }}</text>
								<view class="usage-row" v-if="item.relatedRecipes && item.relatedRecipes.length > 0">
									<text class="usage-tag" :class="{'tag-checked': item.checked}" v-for="(rName, idx) in item.relatedRecipes" :key="idx">{{ rName }}</text>
								</view>
							</view>
						</view>
						<text class="item-amount" :class="{'text-checked': item.checked}">{{ item.amount }}</text>
					</view>
				</view>
			</view>

			<view class="complete-btn-wrap" v-if="boughtCount === totalCount && totalCount > 0">
				<u-button shape="circle" text="全部采购完成" icon="checkmark-circle-fill" @click="markAllComplete" 
					:custom-style="{ 
						background: 'linear-gradient(135deg, #10B981, #059669)', border: 'none', 
						width: '460rpx', height: '100rpx', color: '#fff', fontSize: '34rpx', fontWeight: 'bold',
						boxShadow: '0 16rpx 40rpx rgba(16, 185, 129, 0.3)'
					}" />
			</view>

			<view style="height: 100rpx;"></view>
		</view>
	</view>
</template>

<script>
import { shoppingApi } from '@/utils/api.js';

export default {
	data() {
		return {
			loading: false,
			hasShoppingList: false,
			boughtCount: 0,
			totalCount: 0,
			progressPercent: 0,
			groupedItems: [],
			selectedRecipes: [],
			kitchenwareList:[],
			stapleItems:[
				{ name: '盐', checked: false }, { name: '酱油', checked: false },
				{ name: '食用油', checked: false }, { name: '大米', checked: false }
			],
			currentListId: null
		};
	},
	onShow() {
		this.fetchHybridShoppingData();
	},
	methods: {
		// ⭐ 新增：跳转食谱详情页方法
		goToRecipeDetail(recipeId) {
			uni.navigateTo({
				url: `/pages/recipe/detail?recipeId=${recipeId}`
			});
		},
		async fetchHybridShoppingData() {
			this.loading = true;
			try {
				const richRecipes = uni.getStorageSync('current_rich_recipes') ||[];
				this.selectedRecipes = richRecipes;
				
				const tools = new Set();
				richRecipes.forEach(r => {
					if (r.reqAppliance && r.reqAppliance !== 'NONE' && String(r.reqAppliance).trim() !== '') {
						tools.add(r.reqAppliance);
					}
				});
				this.kitchenwareList = Array.from(tools);

				const todayList = await shoppingApi.getToday();
				if (todayList && todayList.id) {
					this.currentListId = todayList.id;
					const aggregatedData = await shoppingApi.getAggregatedItems();
					if (aggregatedData && aggregatedData.length > 0) {
						this.formatBackendItems(aggregatedData);
						this.hasShoppingList = true;
					} else {
						this.hasShoppingList = false;
					}
				} else {
					this.hasShoppingList = false;
				}
			} catch (e) {
				console.error('拉取清单数据失败:', e);
				this.hasShoppingList = false;
			} finally {
				this.loading = false;
			}
		},
		
		formatBackendItems(backendItems) {
			const grouped = {};
			backendItems.forEach((item, index) => {
				const category = item.marketArea || '杂货区';
				if (!grouped[category]) grouped[category] = [];
				grouped[category].push({
					id: item.id,
					name: item.name,
					amount: item.amount,
					checked: item.status === 1,
					originalIndex: index,
					relatedRecipes: item.relatedRecipes ||[]
				});
			});
			
			this.groupedItems = Object.keys(grouped).map(cat => ({
				category: cat,
				items: grouped[cat],
				isAllChecked: grouped[cat].length > 0 && grouped[cat].every(i => i.checked)
			}));
			this.updateProgress();
		},

		async toggleStatus(item) {
			item.checked = !item.checked;
			this.updateProgress();
			if (this.currentListId && item.originalIndex !== undefined) {
				try {
					await shoppingApi.toggleItemStatus(this.currentListId, item.originalIndex, item.checked ? 1 : 0);
				} catch (e) { console.error('状态同步失败', e); }
			}
		},
		
		updateProgress() {
			let total = 0, bought = 0;
			this.groupedItems.forEach(area => {
				total += area.items.length;
				bought += area.items.filter(i => i.checked).length;
				area.isAllChecked = area.items.length > 0 && area.items.every(i => i.checked);
			});
			this.totalCount = total;
			this.boughtCount = bought;
			this.progressPercent = total > 0 ? Math.round((bought / total) * 100) : 0;
		},
		
		getCuisineName(code) {
			const map = { 'SICHUAN': '川湘菜', 'CANTONESE': '粤菜', 'NORTHERN': '北方菜', 'ZHEJIANG': '江浙菜', 'WESTERN': '西餐' };
			return map[code] || '推荐菜系';
		},
		getApplianceName(code) {
			const map = {
				'1': '烤箱',
				'2': '空气炸锅',
				'3': '微波炉',
				'4': '蒸锅',
				'5': '电磁炉',
				'6': '电饭锅',
				'OVEN': '烤箱',
				'AIR_FRYER': '空气炸锅',
				'MICROWAVE': '微波炉',
				'STEAMER': '蒸锅',
				'INDUCTION_COOKER': '电磁炉',
				'RICE_COOKER': '电饭锅'
			};
			return map[String(code)] || ('未知厨具(' + code + ')');
		},
		getCategoryIcon(category) {
			const iconMap = { '蔬菜区': 'grid-fill', '生鲜区': 'bookmark-fill', '水产区': 'heart-fill', '奶制品区': 'star-fill', '调味区': 'file-text-fill', '粮油区': 'shopping-bag-fill' };
			return iconMap[category] || 'more-circle-fill';
		},
		toggleStaple(item) { item.checked = !item.checked; },
		goToIndex() { uni.switchTab({ url: '/pages/index/index' }); },
		markAllComplete() {
			uni.showModal({
				title: '确认完成', content: '是否标记所有食材为已采购？', confirmColor: '#0A7065',
				success: (res) => {
					if (res.confirm) {
						this.groupedItems.forEach(area => { area.items.forEach(i => i.checked = true); area.isAllChecked = true; });
						this.updateProgress();
						uni.showToast({ title: '已完成采购', icon: 'success' });
					}
				}
			});
		}
	}
};
</script>

<style lang="scss" scoped>
/* 全局页面背景：清爽的高级灰绿 */
.list-page { 
	min-height: 100vh; 
	background-color: #F4F7F6; 
	padding-top: 88px; 
}

/* 核心 Mixin：呼吸感便当盒卡片 */
@mixin bento-card {
	background: #FFFFFF; 
	border-radius: 32rpx; 
	box-shadow: 0 16rpx 48rpx rgba(0, 0, 0, 0.03);
	padding: 40rpx; 
	box-sizing: border-box;
	margin-bottom: 28rpx;
}

/* 卡片通用标题样式 */
.card-header {
	display: flex; align-items: center; margin-bottom: 32rpx;
	.card-title { font-size: 34rpx; font-weight: 800; color: #111827; position: relative; padding-left: 20rpx; }
	.card-title::before {
		content: ''; position: absolute; left: 0; top: 50%; transform: translateY(-50%);
		width: 8rpx; height: 32rpx; background: #0A7065; border-radius: 8rpx;
	}
}

/* ---------------- 空状态与加载状态 ---------------- */
.empty-state { display: flex; flex-direction: column; align-items: center; padding: 80rpx 40rpx; text-align: center; }
.empty-illustration { 
	width: 220rpx; height: 220rpx; background: linear-gradient(135deg, #E6F2F1 0%, #F4F7F6 100%); 
	border-radius: 50%; display: flex; align-items: center; justify-content: center; margin-bottom: 48rpx; 
	box-shadow: inset 0 8rpx 24rpx rgba(255,255,255,0.8);
}
.empty-title { font-size: 42rpx; font-weight: 800; color: #111827; margin-bottom: 20rpx; }
.empty-desc { font-size: 28rpx; color: #6B7280; line-height: 1.6; margin-bottom: 70rpx; padding: 0 20rpx; }

.staple-section { 
	@include bento-card; margin: 70rpx 28rpx 0; padding: 48rpx 40rpx; width: auto;
	.staple-header { 
		display: flex; align-items: center; gap: 16rpx; margin-bottom: 32rpx; 
		.icon-box { width: 64rpx; height: 64rpx; background: #E6F2F1; border-radius: 16rpx; display: flex; align-items: center; justify-content: center; }
	}
	.staple-title { font-size: 34rpx; font-weight: 800; color: #111827; }
	.staple-tags { display: flex; flex-wrap: wrap; }
	.staple-hint { font-size: 24rpx; color: #9CA3AF; margin-top: 24rpx; display: block; text-align: left; }
}

.loading-state { 
	display: flex; flex-direction: column; align-items: center; justify-content: center; height: 60vh; 
	.loading-text { font-size: 28rpx; color: #6B7280; margin-top: 32rpx; letter-spacing: 2rpx; } 
}

/* ---------------- 内容区域 ---------------- */
.content-wrap { padding: 32rpx 28rpx; }

.summary-card {
	@include bento-card; 
	display: flex; justify-content: space-between; align-items: center;
	padding: 48rpx 40rpx;
	
	.summary-left {
		display: flex; flex-direction: column; gap: 20rpx;
		.date-row { 
			display: flex; align-items: center; gap: 16rpx;
			.icon-box { width: 72rpx; height: 72rpx; background: #E6F2F1; border-radius: 20rpx; display: flex; align-items: center; justify-content: center; }
			.date-text { font-size: 42rpx; font-weight: 800; color: #111827; } 
		}
		.progress-label { font-size: 28rpx; color: #6B7280; font-weight: 600; margin-left: 8rpx; }
	}
	.summary-right {
		.circle-progress-text { 
			display: flex; align-items: baseline; justify-content: center;
			.percent-val { font-size: 36rpx; font-weight: 900; color: #0A7065; }
			.percent-sym { font-size: 22rpx; font-weight: bold; color: #0A7065; margin-left: 4rpx; }
		}
	}
}

.selected-recipes-card { @include bento-card; }
.recipe-detail-list { display: flex; flex-direction: column; gap: 24rpx; }

.recipe-meta-card {
	background: #FFFFFF; border: 2rpx solid #F3F4F6; border-radius: 24rpx; padding: 24rpx;
	box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.01); transition: all 0.2s ease;
	&:active { transform: scale(0.97); background: #F9FAFB; }
	
	.meta-card-inner {
		display: flex; gap: 24rpx;
		.r-thumb { width: 140rpx; height: 140rpx; border-radius: 16rpx; background: #F3F4F6; flex-shrink: 0; border: 2rpx solid #F9FAFB; }
		.r-content {
			flex: 1; display: flex; flex-direction: column; justify-content: space-between; padding: 4rpx 0;
			.r-top { 
				display: flex; justify-content: space-between; align-items: flex-start; 
				.r-name { font-size: 32rpx; font-weight: 800; color: #111827; line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
				.cuisine-arrow { display: flex; align-items: center; flex-shrink: 0; margin-left: 16rpx;}
				.r-cuisine { font-size: 22rpx; color: #0A7065; background: #E6F2F1; padding: 6rpx 16rpx; border-radius: 100rpx; font-weight: 700; } 
			}
			.r-data { 
				display: flex; gap: 16rpx; margin-top: 12rpx;
				.data-item { font-size: 22rpx; color: #4B5563; font-weight: 600; background: #F3F4F6; padding: 6rpx 16rpx; border-radius: 12rpx; display: flex; align-items: center; .d-icon { margin-right: 6rpx; font-size: 20rpx; } } 
				.danger-text { background: #FEF2F2; color: #DC2626; } 
			}
		}
	}
	.r-warnings { 
		display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 20rpx; padding-top: 20rpx; border-top: 2rpx dashed #E5E7EB; 
		.w-tag { font-size: 22rpx; font-weight: 700; padding: 8rpx 20rpx; border-radius: 12rpx; 
			&.w-red { background: #FEF2F2; color: #B91C1C; } 
			&.w-yellow { background: #FFFBEB; color: #B45309; } 
			&.w-green { background: #ECFDF5; color: #047857; } 
		} 
	}
}

.kitchenware-card { @include bento-card; }
.kitchenware-list { display: flex; flex-wrap: wrap; gap: 20rpx; }
.kitchenware-item { display: flex; align-items: center; gap: 12rpx; padding: 14rpx 28rpx; background: #F9FAFB; border-radius: 20rpx; border: 2rpx solid #F3F4F6; }
.kitchenware-name { font-size: 28rpx; color: #374151; font-weight: 700; }

.category-block {
	@include bento-card; padding: 16rpx 36rpx 24rpx;
	
	.category-title {
		display: flex; justify-content: space-between; align-items: center; padding: 32rpx 0; transition: opacity 0.3s;
		.title-left { display: flex; align-items: center; gap: 20rpx; }
		.title-icon-bg { width: 72rpx; height: 72rpx; background: #E6F2F1; border-radius: 20rpx; display: flex; align-items: center; justify-content: center; }
		.title-text { font-size: 36rpx; font-weight: 800; color: #111827; }
		.title-count { font-size: 28rpx; color: #6B7280; font-weight: 700; background: #F3F4F6; padding: 6rpx 20rpx; border-radius: 100rpx;}
		&.title-completed { opacity: 0.5; .title-text { text-decoration: line-through; color: #9CA3AF; } }
	}

	.item-list {
		display: flex; flex-direction: column; border-top: 2rpx solid #F3F4F6;
		
		.list-item {
			display: flex; justify-content: space-between; align-items: center; padding: 36rpx 0; border-bottom: 2rpx solid #F9FAFB;
			transition: all 0.2s ease-in-out;
			&:last-child { border-bottom: none; padding-bottom: 10rpx; }
			
			.item-left { display: flex; align-items: center; gap: 28rpx; flex: 1; }
			
			.checkbox-wrapper {
				width: 48rpx; height: 48rpx; border-radius: 50%; border: 4rpx solid #D1D5DB;
				display: flex; align-items: center; justify-content: center; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
				&.is-checked { background: #0A7065; border-color: #0A7065; transform: scale(0.95); }
			}

			.item-info { display: flex; flex-direction: column; gap: 10rpx; }
			.item-name { font-size: 34rpx; color: #111827; font-weight: 800; transition: all 0.3s ease; }
			
			.usage-row { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 4rpx; }
			.usage-tag { font-size: 22rpx; color: #0A7065; background: #E6F2F1; padding: 6rpx 16rpx; border-radius: 8rpx; font-weight: 600; transition: all 0.3s ease;}
			
			.item-amount { font-size: 36rpx; color: #0A7065; font-weight: 900; transition: all 0.3s ease; }
			
			.text-checked { color: #9CA3AF; text-decoration: line-through; }
			.tag-checked { background: #F3F4F6; color: #9CA3AF; text-decoration: line-through; }
		}
	}
}

.complete-btn-wrap { display: flex; justify-content: center; margin-top: 60rpx; }
</style>