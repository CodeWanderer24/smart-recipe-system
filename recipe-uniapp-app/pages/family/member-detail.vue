<template>
	<view class="member-radar-container">
		<!-- 1. 沉浸式自定义导航栏 -->
		<u-navbar 
			title="成员健康画像" 
			:autoBack="true" 
			placeholder
			bgColor="transparent" 
			titleStyle="color: #FFFFFF; font-weight: 800; font-family: 'Plus Jakarta Sans', sans-serif;"
			leftIconColor="#FFFFFF"
		/>

		<!-- 2. 顶部背景装饰 -->
		<view class="header-visual-bg"></view>

		<view class="main-content" v-if="!loading">
			<!-- 3. 个人信息卡片 (Profile Bento) -->
			<view class="glass-card profile-section">
				<view class="avatar-wrapper">
					<view class="avatar-inner">{{ (profile.roleName || '?').charAt(0) }}</view>
					<view class="edit-badge" @click="goEdit">
						<u-icon name="edit-pen" color="#006a63" size="18"></u-icon>
					</view>
				</view>
				<view class="user-info">
					<view class="name-row">
						<text class="user-name">{{ profile.roleName }}</text>
						<text class="gender-tag">{{ profile.gender === 1 ? '♂' : '♀' }}</text>
					</view>
					<text class="user-meta">{{ calculateAge(profile.birthDate) }}岁 · 活跃成员</text>
				</view>
			</view>

			<!-- 4. BMI 深度分析卡片 -->
			<view class="bento-card bmi-analysis">
				<view class="card-header">
					<text class="card-title">体质指数 (BMI)</text>
					<view class="status-badge" :style="{ background: bmiColor }">{{ bmiStatus }}</view>
				</view>
				
				<view class="bmi-main">
					<view class="bmi-value-group">
						<text class="bmi-value" :style="{ color: bmiColor }">{{ bmiValue }}</text>
						<text class="bmi-unit">kg/m²</text>
					</view>
					
					<view class="physical-stats">
						<view class="stat-item">
							<text class="stat-label">身高</text>
							<text class="stat-num">{{ profile.height }}<text class="u">cm</text></text>
						</view>
						<view class="stat-divider"></view>
						<view class="stat-item">
							<text class="stat-label">体重</text>
							<text class="stat-num">{{ profile.weight }}<text class="u">kg</text></text>
						</view>
					</view>
				</view>

				<!-- 现代进度条 -->
				<view class="bmi-track-container">
					<view class="bmi-track">
						<view class="track-segment thin"></view>
						<view class="track-segment normal"></view>
						<view class="track-segment over"></view>
						<view class="track-segment obese"></view>
						<!-- 指针位置动态计算 -->
						<view class="bmi-indicator" :style="{ left: indicatorPosition + '%' }">
							<view class="indicator-dot" :style="{ backgroundColor: bmiColor }"></view>
						</view>
					</view>
					<view class="track-labels">
						<text>偏瘦</text><text>正常</text><text>超重</text><text>肥胖</text>
					</view>
				</view>
				
				<view class="ideal-range">
					<u-icon name="info-circle" color="#9aa49d" size="14"></u-icon>
					<text>您的理想体重范围为 {{ idealWeightRange }}</text>
				</view>
			</view>

			<!-- 5. 饮食偏好雷达 -->
			<view class="bento-card radar-section">
				<view class="card-header">
					<text class="card-title">口味与活力偏好</text>
				</view>
				<view class="chart-container">
					<qiun-data-charts
						type="radar"
						:opts="radarOpts"
						:chartData="chartData"
						:canvas2d="true"
						background="none"
					/>
				</view>
				<view class="chart-footer">基于历史饮食选择与身体活动强度测算</view>
			</view>

			<!-- 6. 核心健康红线 (Dietary Red Line) -->
			<view class="bento-card health-tags-section">
				<view class="card-header">
					<view class="title-with-icon">
						<u-icon name="heart-fill" color="#ba1a1a" size="20"></u-icon>
						<text class="card-title">饮食安全红线</text>
					</view>
				</view>

				<view class="timeline-tags">
					<!-- 绝对禁忌 -->
					<view class="tag-group critical" v-if="profile.allergens?.length">
						<view class="group-label">🚫 严禁摄入</view>
						<view class="tags-flex">
							<view class="tag red" v-for="tag in profile.allergens" :key="tag">
								{{ getLabel(ALLERGEN_PRESETS, tag) }}
							</view>
						</view>
					</view>

					<!-- 慢病风险 -->
					<view class="tag-group warning" v-if="profile.chronicDiseases?.length">
						<view class="group-label">⚠️ 需控油盐</view>
						<view class="tags-flex">
							<view class="tag orange" v-for="tag in profile.chronicDiseases" :key="tag">
								{{ getLabel(CHRONIC_DISEASES, tag) }}
							</view>
						</view>
					</view>

					<!-- 健康目标 -->
					<view class="tag-group success">
						<view class="group-label">✅ 优先推荐</view>
						<view class="tags-flex">
							<view class="tag green" v-for="tag in profile.healthGoals" :key="tag">
								{{ getLabel(HEALTH_GOALS, tag) }}
							</view>
							<view v-if="!profile.healthGoals?.length" class="empty-hint">暂无特定目标</view>
						</view>
					</view>
				</view>
			</view>

			<!-- 7. Curator Insights (AI建议) -->
			<view class="ai-insight-card">
				<view class="ai-header">
					<u-icon name="man-add-fill" color="#00504a" size="22"></u-icon>
					<text>智能餐单建议</text>
				</view>
				<view class="ai-body">
					{{ aiSummary || '正在分析您的健康档案，请稍后...' }}
				</view>
			</view>

			<view class="action-footer">
				<text class="delete-link" @click="confirmDelete">移除该成员档案</text>
			</view>
		</view>
		
		<!-- 加载态 -->
		<u-loading-page :loading="loading" loading-text="正在绘制健康画像..." color="#006a63"></u-loading-page>
	</view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import { memberApi } from '@/utils/api.js';
import { HEALTH_GOALS, CHRONIC_DISEASES, ALLERGEN_PRESETS, getDictLabel } from '@/utils/dict.js';

const loading = ref(true);
const profile = ref({});
const memberId = ref(null);
const chartData = ref({});

const radarOpts = {
	color: ["#006a63"],
	padding: [20, 20, 20, 20],
	dataLabel: false,
	legend: { show: false },
	extra: {
		radar: {
			gridType: "radar",
			gridColor: "#E1E3E2",
			gridCount: 3,
			opacity: 0.2,
			max: 5,
			labelColor: "#6F7A6B",
			labelSize: 11
		}
	}
};

onLoad((opt) => { memberId.value = opt.memberId; });
onShow(() => { if(memberId.value) loadData(); });

async function loadData() {
	loading.value = true;
	try {
		const res = await memberApi.getProfile(memberId.value);
		profile.value = res;
		renderChart(res);
	} finally {
		loading.value = false;
	}
}

// 核心计算逻辑
const bmiValue = computed(() => {
	if (!profile.value.height || !profile.value.weight) return 0;
	const h = profile.value.height / 100;
	return (profile.value.weight / (h * h)).toFixed(1);
});

const indicatorPosition = computed(() => {
	const val = parseFloat(bmiValue.value);
	if (val < 15) return 5;
	if (val > 35) return 95;
	return ((val - 15) / (35 - 15)) * 100;
});

const bmiStatus = computed(() => {
	const val = parseFloat(bmiValue.value);
	if (val < 18.5) return '偏瘦';
	if (val < 24) return '正常';
	if (val < 28) return '超重';
	return '肥胖';
});

const bmiColor = computed(() => {
	const val = parseFloat(bmiValue.value);
	if (val < 18.5) return '#007AFF';
	if (val < 24) return '#286B33';
	if (val < 28) return '#835500';
	return '#BA1A1A';
});

const idealWeightRange = computed(() => {
	const h = profile.value.height / 100;
	return `${(18.5 * h * h).toFixed(1)} - ${(23.9 * h * h).toFixed(1)}kg`;
});

const aiSummary = computed(() => {
	// ... (保持原有逻辑，可增加更有温度的措辞)
	return `基于您的${bmiStatus.value}状态，建议控制精制碳水摄入。同时您的${profile.value.healthGoals?.[0] || '健康'}目标，我们将在今日推荐中优先过滤高钠食材。`;
});

function renderChart(data) {
	chartData.value = {
		categories: ["辣度", "甜度", "咸度", "活动量", "精致度"],
		series: [{
			name: "偏好",
			data: [data.spicinessLevel || 3, data.sweetnessLevel || 2, data.saltinessLevel || 3, data.activityLevel || 4, 3.5]
		}]
	};
}

const getLabel = (dict, val) => getDictLabel(dict, val) || val;
const calculateAge = (date) => new Date().getFullYear() - new Date(date).getFullYear();
const goEdit = () => uni.navigateTo({ url: `/pages/family/member-edit?id=${memberId.value}` });
</script>

<style lang="scss" scoped>
.member-radar-container {
	min-height: 100vh;
	background-color: #F8FAF9;
	padding-bottom: 60rpx;
}

.header-visual-bg {
	position: absolute;
	top: 0; left: 0; right: 0;
	height: 420rpx;
	background: linear-gradient(180deg, #00504A 0%, #006A63 100%);
	border-radius: 0 0 60rpx 60rpx;
	z-index: 0;
}

.main-content {
	position: relative;
	z-index: 1;
	padding: 0 32rpx;
	margin-top: 20rpx;
}

/* 卡片通用样式 (Bento Style) */
.bento-card {
	background: #FFFFFF;
	border-radius: 40rpx;
	padding: 40rpx;
	margin-bottom: 24rpx;
	box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.03);
}

/* 个人信息卡片 */
.profile-section {
	display: flex;
	align-items: center;
	padding: 50rpx 40rpx;
	margin-bottom: 30rpx;
	background: rgba(255, 255, 255, 0.95);
	backdrop-filter: blur(10px);
	border-radius: 40rpx;
}

.avatar-wrapper {
	position: relative;
	margin-right: 32rpx;
	.avatar-inner {
		width: 120rpx; height: 120rpx;
		background: #E6F1F0;
		border-radius: 40rpx;
		display: flex; align-items: center; justify-content: center;
		font-size: 50rpx; font-weight: 800; color: #006A63;
	}
	.edit-badge {
		position: absolute; bottom: -8rpx; right: -8rpx;
		background: #FFF; width: 48rpx; height: 48rpx;
		border-radius: 50%; display: flex; align-items: center; justify-content: center;
		box-shadow: 0 4rpx 10rpx rgba(0,0,0,0.1);
	}
}

.user-name { font-size: 44rpx; font-weight: 800; color: #191C1C; }
.gender-tag { margin-left: 16rpx; color: #006A63; font-weight: bold; }
.user-meta { font-size: 26rpx; color: #6F7A6B; margin-top: 8rpx; display: block; }

/* BMI 卡片 */
.card-header {
	display: flex; justify-content: space-between; align-items: center;
	margin-bottom: 30rpx;
	.card-title { font-size: 32rpx; font-weight: 800; color: #191C1C; }
	.status-badge { 
		padding: 6rpx 24rpx; border-radius: 100rpx; 
		color: #FFF; font-size: 24rpx; font-weight: 700;
	}
}

.bmi-main {
	display: flex; justify-content: space-between; align-items: flex-end;
	margin-bottom: 40rpx;
}
.bmi-value { font-size: 80rpx; font-weight: 800; line-height: 1; }
.bmi-unit { font-size: 24rpx; color: #6F7A6B; margin-left: 10rpx; }

.physical-stats {
	display: flex; gap: 30rpx; align-items: center;
	.stat-item { display: flex; flex-direction: column; align-items: flex-end; }
	.stat-label { font-size: 22rpx; color: #9AA49D; }
	.stat-num { font-size: 32rpx; font-weight: 700; color: #191C1C; .u { font-size: 20rpx; margin-left: 4rpx; } }
	.stat-divider { width: 2rpx; height: 40rpx; background: #E1E3E2; }
}

/* BMI 进度条 */
.bmi-track-container {
	margin-bottom: 24rpx;
	.bmi-track {
		height: 12rpx; border-radius: 6rpx; display: flex; position: relative;
		overflow: visible; background: #EEE;
	}
	.track-segment { flex: 1; height: 100%; opacity: 0.3; }
	.thin { background: #007AFF; border-radius: 6rpx 0 0 6rpx; }
	.normal { background: #286B33; }
	.over { background: #835500; }
	.obese { background: #BA1A1A; border-radius: 0 6rpx 6rpx 0; }
	
	.bmi-indicator {
		position: absolute; top: -6rpx; transition: left 0.6s cubic-bezier(0.34, 1.56, 0.64, 1);
		.indicator-dot {
			width: 24rpx; height: 24rpx; border-radius: 50%;
			border: 4rpx solid #FFF; box-shadow: 0 4rpx 10rpx rgba(0,0,0,0.2);
		}
	}
	.track-labels {
		display: flex; justify-content: space-between; margin-top: 12rpx;
		text { font-size: 20rpx; color: #9AA49D; }
	}
}

.ideal-range {
	background: #F8FAF9; padding: 16rpx 24rpx; border-radius: 16rpx;
	display: flex; align-items: center; gap: 12rpx;
	text { font-size: 24rpx; color: #6F7A6B; }
}

/* 雷达图 */
.chart-container { height: 440rpx; width: 100%; }
.chart-footer { font-size: 22rpx; color: #9AA49D; text-align: center; margin-top: 10rpx; }

/* 标签组 */
.timeline-tags {
	display: flex; flex-direction: column; gap: 30rpx;
}
.tag-group {
	.group-label { font-size: 26rpx; font-weight: 700; color: #3F4A3C; margin-bottom: 16rpx; }
	.tags-flex { display: flex; flex-wrap: wrap; gap: 16rpx; }
}
.tag {
	padding: 10rpx 28rpx; border-radius: 16rpx; font-size: 24rpx; font-weight: 600;
	&.red { background: #FFDAD6; color: #BA1A1A; }
	&.orange { background: #FFEDD5; color: #835500; }
	&.green { background: #E6F1F0; color: #006A63; }
}

/* AI 卡片 */
.ai-insight-card {
	background: #E6F1F0; border-radius: 40rpx; padding: 40rpx;
	border: 1px solid rgba(0, 106, 99, 0.1);
	.ai-header { display: flex; align-items: center; gap: 16rpx; margin-bottom: 20rpx; color: #003734; font-weight: 800; }
	.ai-body { font-size: 28rpx; color: #00504A; line-height: 1.6; }
}

.action-footer {
	margin-top: 60rpx; text-align: center;
	.delete-link { color: #BA1A1A; font-size: 26rpx; opacity: 0.6; }
}
</style>