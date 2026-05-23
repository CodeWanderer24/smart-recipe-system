<template>
	<view class="record-page">
		<u-navbar title="饮食记录" autoBack placeholder bgColor="#F8FAF9" titleStyle="font-weight: 800; color: #191C1C;" />

		<!-- 日期切换器 -->
		<view class="date-selector">
			<view class="arrow-btn" @click="changeDate(-1)">
				<u-icon name="arrow-left" color="#006A63" size="20"></u-icon>
			</view>
			<view class="current-date">
				<text class="date-txt">{{ displayDate }}</text>
				<text class="today-tag" v-if="isToday">今天</text>
			</view>
			<view class="arrow-btn" :class="{ disabled: isToday }" @click="changeDate(1)">
				<u-icon name="arrow-right" color="#006A63" size="20"></u-icon>
			</view>
		</view>

		<view class="content-body" v-if="!loading">
			<!-- 营养全景看板 -->
			<view class="bento-card nutrition-card">
				<view class="kcal-ring">
					<u-circle-progress :percentage="kcalPercent" active-color="#006A63" inactive-color="#E6F1F0" :width="120" :border-width="8">
						<view class="ring-center">
							<text class="kcal-val">{{ stats.totalIntakeKcal || 0 }}</text>
							<text class="kcal-lab">/ {{ stats.targetKcal || 2000 }} kcal</text>
						</view>
					</u-circle-progress>
				</view>
				
				<view class="macro-stats">
					<view class="m-item pro">
						<text class="m-title">蛋白质</text>
						<text class="m-val">{{ stats.proteinIntake || 0 }}g</text>
					</view>
					<view class="m-item fat">
						<text class="m-title">脂肪</text>
						<text class="m-val">{{ stats.fatIntake || 0 }}g</text>
					</view>
					<view class="m-item carb">
						<text class="m-title">碳水</text>
						<text class="m-val">{{ stats.carbsIntake || 0 }}g</text>
					</view>
				</view>
			</view>

			<!-- 打卡记录流水 -->
			<view class="record-list-section">
				<text class="section-title">用餐记录</text>
				
				<view class="empty-box" v-if="records.length === 0">
					<u-icon name="file-text" size="80" color="#E1E3E2"></u-icon>
					<text>这一天还没有打卡记录哦</text>
				</view>
				
				<view class="record-item" v-for="record in records" :key="record.id">
					<image class="r-cover" :src="record.coverUrl || '/static/default-recipe.jpg'" mode="aspectFill"></image>
					<view class="r-info">
						<text class="r-name">{{ record.recipeName }}</text>
						<view class="r-meta">
							<text class="m-tag">{{ getMealTypeName(record.mealType) }}</text>
							<text class="m-txt">食用量：{{ (record.intakePortion * 100).toFixed(0) }}%</text>
						</view>
					</view>
					<view class="r-kcal">
						<text class="val">{{ record.realKcal }}</text>
						<text class="unit">kcal</text>
					</view>
				</view>
			</view>
		</view>
        
        <u-loading-page :loading="loading" loading-text="正在加载数据..."></u-loading-page>
	</view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import { recordApi, statsApi } from '@/utils/api.js';

const currentDate = ref('');
const loading = ref(true);
const stats = ref({});
const records = ref([]);

// 格式化今日日期 YYYY-MM-DD
const getTodayStr = () => {
	const d = new Date();
	return `${d.getFullYear()}-${(d.getMonth()+1).toString().padStart(2,'0')}-${d.getDate().toString().padStart(2,'0')}`;
};

onLoad(() => {
	currentDate.value = getTodayStr();
});

onShow(() => {
	loadData();
});

const isToday = computed(() => currentDate.value === getTodayStr());

const displayDate = computed(() => {
    // 转换为 MM月DD日
    const parts = currentDate.value.split('-');
    return `${parts[1]}月${parts[2]}日`;
});

const kcalPercent = computed(() => {
	if (!stats.value.targetKcal || stats.value.targetKcal === 0) return 0;
	let p = (stats.value.totalIntakeKcal / stats.value.targetKcal) * 100;
	return p > 100 ? 100 : Math.round(p);
});

const getMealTypeName = (type) => {
	const map = { 1: '早餐', 2: '午餐', 3: '晚餐', 4: '加餐' };
	return map[type] || '餐饮';
};

const changeDate = (offset) => {
	if (offset > 0 && isToday.value) return; // 不能看未来
	const d = new Date(currentDate.value);
	d.setDate(d.getDate() + offset);
	currentDate.value = `${d.getFullYear()}-${(d.getMonth()+1).toString().padStart(2,'0')}-${d.getDate().toString().padStart(2,'0')}`;
	loadData();
};

async function loadData() {
	loading.value = true;
	try {
		// 并发拉取两个接口：记录流+营养统计面板
		const [statsRes, recordsRes] = await Promise.all([
			statsApi.getByDate(currentDate.value),
			recordApi.getRecordsByDate(currentDate.value)
		]);
		stats.value = statsRes || {};
		records.value = recordsRes || [];
	} catch (e) {
		console.error("加载打卡数据失败", e);
		stats.value = {};
		records.value = [];
	} finally {
		loading.value = false;
	}
}
</script>

<style lang="scss" scoped>
.record-page {
	min-height: 100vh;
	background-color: #F8FAF9;
}

.date-selector {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 24rpx 32rpx;
	background: #FFF;
	border-bottom: 1rpx solid #F0F0F0;
	
	.arrow-btn {
		width: 64rpx;
		height: 64rpx;
		background: #E6F1F0;
		border-radius: 50%;
		display: flex;
		align-items: center;
		justify-content: center;
		&.disabled {
			opacity: 0.4;
		}
	}
	
	.current-date {
		display: flex;
		align-items: center;
		gap: 16rpx;
		.date-txt {
			font-size: 36rpx;
			font-weight: 800;
			color: #191C1C;
		}
		.today-tag {
			background: #006A63;
			color: #FFF;
			font-size: 20rpx;
			font-weight: 700;
			padding: 4rpx 14rpx;
			border-radius: 8rpx;
		}
	}
}

.content-body {
	padding: 32rpx;
}

.bento-card {
	background: #FFFFFF;
	border-radius: 32rpx;
	padding: 40rpx;
	margin-bottom: 24rpx;
	box-shadow: 0 4rpx 20rpx rgba(25, 28, 28, 0.03);
}

.nutrition-card {
	display: flex;
	gap: 40rpx;
	align-items: center;
	.kcal-ring {
		flex-shrink: 0;
		.ring-center {
			text-align: center;
			.kcal-val { font-size: 36rpx; font-weight: 800; color: #191C1C; display: block; }
			.kcal-lab { font-size: 22rpx; color: #9AA49D; display: block; }
		}
	}
	.macro-stats {
		flex: 1;
		display: grid;
		grid-template-columns: repeat(3, 1fr);
		gap: 16rpx;
		.m-item {
			padding: 20rpx;
			border-radius: 20rpx;
			&.pro { background: #E6F1F0; }
			&.fat { background: #FFF1F0; }
			&.carb { background: #FFF8E5; }
			.m-title { display: block; font-size: 22rpx; font-weight: 700; color: #6F7A6B; }
			.m-val { display: block; font-size: 28rpx; font-weight: 800; color: #191C1C; margin-top: 8rpx; }
		}
	}
}

.record-list-section {
	@extend .bento-card;
	.section-title {
		font-size: 32rpx;
		font-weight: 800;
		color: #191C1C;
		margin-bottom: 30rpx;
	}
}

.empty-box {
	display: flex;
	flex-direction: column;
	align-items: center;
	padding: 60rpx 0;
	color: #9AA49D;
	font-size: 26rpx;
}

.record-item {
	display: flex;
	align-items: center;
	padding: 24rpx 0;
	border-bottom: 1rpx solid #F2F4F3;
	&:last-child {
		border: none;
	}
	
	.r-cover {
		width: 100rpx;
		height: 100rpx;
		border-radius: 20rpx;
		background: #F8FAF9;
		margin-right: 24rpx;
	}
	.r-info {
		flex: 1;
		.r-name { font-size: 30rpx; font-weight: 700; color: #191C1C; display: block; }
		.r-meta { display: flex; align-items: center; gap: 16rpx; margin-top: 10rpx;
			.m-tag { font-size: 22rpx; font-weight: 700; color: #006A63; background: #E6F1F0; padding: 4rpx 14rpx; border-radius: 8rpx; }
			.m-txt { font-size: 24rpx; color: #6F7A6B; }
		}
	}
	.r-kcal {
		text-align: right;
		.val { font-size: 32rpx; font-weight: 800; color: #006A63; }
		.unit { font-size: 22rpx; color: #006A63; margin-left: 4rpx; }
	}
}
</style>