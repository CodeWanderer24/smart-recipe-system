<template>
	<view class="family-page">
		<!-- 导航栏适配新风格 -->
		<u-navbar title="家庭档案" :safe-area-inset-top="true" bg-color="#F7F8FA" title-color="#333" :title-bold="true" :fixed="true" :placeholder="true" :is-back="false" />

		<!-- 未登录状态 -->
		<view v-if="!userStore.isLoggedIn" class="need-login">
			<view class="icon-wrap">
				<u-icon name="account-fill" size="100" color="#e5e5e5" />
			</view>
			<text class="tip">登录后管理您的专属家庭健康档案</text>
			<u-button shape="circle" text="立即登录" @click="nav.navigate(PAGE_LOGIN)"
				:custom-style="{ 
					background: 'linear-gradient(135deg, #00AF9B, #00C9A7)', 
					color: '#fff',
					border: 'none', 
					width: '380rpx', 
					height: '92rpx', 
					fontSize: '30rpx',
					fontWeight: 'bold',
					boxShadow: '0 12rpx 32rpx rgba(0, 175, 155, 0.25)',
					marginTop: '40rpx'
				}" />
		</view>

		<view v-else class="main-area">
			<view v-if="loading" class="loading-wrap">
				<u-loading-icon mode="circle" size="40" color="#00AF9B" />
				<text class="loading-text">加载健康数据...</text>
			</view>

			<template v-else>
				<!-- 家庭名称卡片 -->
				<view class="styled-card family-card">
					<view class="card-header">
						<view class="icon-box">
							<u-icon name="home-fill" size="44" color="#00AF9B" />
						</view>
						<view class="card-info">
							<!-- 【新增】：标题旁边加一个编辑按钮 -->
							<view style="display: flex; justify-content: space-between; align-items: center;">
								<text class="family-name">{{ familyData.familyName || '陈旭的温馨小屋' }}</text>
								<view @click="openFamilyEdit" style="padding: 10rpx;">
									<u-icon name="edit-pen" color="#00AF9B" size="24" />
								</view>
							</view>
							<text class="family-sub">HOUSEHOLD PROFILE • {{ memberList.length }} MEMBERS</text>
						</view>
					</view>
					
					<view class="appliance-tags" v-if="familyData.kitchenAppliances && familyData.kitchenAppliances.length">
						<text class="tag-title">设备配置：</text>
						<text class="tag-item" v-for="item in familyData.kitchenAppliances" :key="item">{{ applianceLabel(item) }}</text>
					</view>
				</view>

				<!-- 家庭健康风险全景图 -->
				<view class="styled-card risk-overview-card" v-if="memberList.length > 0">
					<view class="overview-header">
						<u-icon name="error-circle-fill" color="#D94A4E" size="36" />
						<text class="overview-title">HEALTH RISK OVERVIEW</text>
					</view>
					
					<view class="overview-content">
						<view class="risk-stat-row">
							<view class="risk-stat-item chronic-theme" v-if="riskSummary.chronicCount > 0">
								<text class="stat-label">慢病/三高患者</text>
								<text class="stat-num">{{ riskSummary.chronicCount }}<text class="unit">位</text></text>
							</view>
							<view class="risk-stat-item allergy-theme" v-if="riskSummary.allergyCount > 0">
								<text class="stat-label">过敏体质</text>
								<text class="stat-num">{{ riskSummary.allergyCount }}<text class="unit">位</text></text>
							</view>
							<view class="risk-stat-item diet-theme" v-if="riskSummary.dietCount > 0">
								<text class="stat-label">减脂/特殊饮食</text>
								<text class="stat-num">{{ riskSummary.dietCount }}<text class="unit">位</text></text>
							</view>
							<view class="risk-stat-item special-theme" v-if="riskSummary.specialCount > 0">
								<text class="stat-label">特殊生理期</text>
								<text class="stat-num">{{ riskSummary.specialCount }}<text class="unit">位</text></text>
							</view>
						</view>

						<view class="risk-tags-row" v-if="riskSummary.allAllergens.length > 0">
							<view class="tags-label-wrap">
								<u-icon name="close-circle-fill" color="#D94A4E" size="28" />
								<text class="risk-tags-label">合并过敏原 (严禁触碰):</text>
							</view>
							<view class="risk-tags">
								<text class="risk-tag" v-for="all in riskSummary.allAllergens" :key="all">{{ all }}</text>
							</view>
						</view>
					</view>
				</view>

				<!-- 成员列表标题 -->
				<view class="section-title">
					<u-icon name="grid-fill" color="#333" size="32" />
					<text class="title-text">FAMILY MEMBERS</text>
				</view>

				<!-- 成员列表 -->
				<view class="member-list">
					<view class="member-list-item" v-for="member in memberList" :key="member.id" @click="goMemberDetail(member.id)">
						<view class="avatar-squircle" :style="{ background: avatarColor(member.gender) }">
							<text class="avatar-text">{{ (member.roleName || '?').charAt(0) }}</text>
						</view>
						<view class="member-info">
							<text class="member-name">{{ member.roleName }}</text>
							<view class="tag-row">
								<text v-for="tag in getHealthTags(member)" :key="tag.text"
									class="health-tag" :class="'health-tag--' + tag.type">
									{{ tag.text }}
								</text>
							</view>
						</view>
						<u-icon name="arrow-right" color="#ccc" size="28" class="arrow-icon" />
					</view>

					<!-- 添加成员卡片 -->
					<view class="member-list-item add-card" @click="goAddMember">
						<view class="add-icon-wrap">
							<u-icon name="plus" color="#00AF9B" size="48" />
						</view>
						<view class="member-info">
							<text class="member-name">添加新成员</text>
						</view>
					</view>
				</view>

				<!-- 底部通栏添加按钮 -->
				<view class="bottom-add-btn" @click="goAddMember">
					<u-icon name="plus" color="#00AF9B" size="32" />
					<text>录入新成员档案</text>
				</view>
			</template>
		</view>

		<!-- 【新增】：家庭信息编辑弹窗 -->
		<u-popup :show="showFamilyEdit" round="30rpx" mode="bottom" @close="showFamilyEdit = false" :closeable="true">
			<view class="edit-family-panel">
				<text class="panel-title">设置家庭档案</text>
				
				<view class="form-item">
					<text class="label">家庭名称</text>
					<u-input v-model="editFamilyForm.familyName" placeholder="给您的家庭起个名字" border="bottom" />
				</view>
				
				<view class="form-item">
					<text class="label">厨房家电配置 <text class="sub-label">(AI会根据设备推荐菜谱)</text></text>
					<view class="appliance-grid">
						<view 
							class="app-tag" 
							v-for="app in KITCHEN_APPLIANCES" :key="app.value"
							:class="{ active: editFamilyForm.kitchenAppliances.includes(app.value) }"
							@click="toggleAppliance(app.value)"
						>
							{{ app.label }}
						</view>
					</view>
				</view>

				<u-button 
					text="保存设置" 
					shape="circle" 
					@click="submitFamilyEdit" 
					:loading="submitLoading" 
					:custom-style="{ background: '#00AF9B', color: '#FFF', marginTop: '60rpx', height: '90rpx', border: 'none', fontWeight: 'bold' }" 
				/>
			</view>
		</u-popup>
	</view>
</template>



<script setup>
import { ref, computed } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { useUserStore } from '@/store/user.js';
import { familyApi } from '@/utils/api.js';
import nav from '@/utils/nav.js';
import { PAGE_LOGIN, PAGE_MEMBER_EDIT, PAGE_MEMBER_DETAIL } from '@/utils/pages.js';
import { getDictLabel, CHRONIC_DISEASES, ALLERGEN_PRESETS, SPECIAL_STAGES, KITCHEN_APPLIANCES } from '@/utils/dict.js';

const userStore = useUserStore();

const loading = ref(false);
const familyData = ref({});
const memberList = ref([]);

// 【新增】：弹窗相关
const showFamilyEdit = ref(false);
const submitLoading = ref(false);
const editFamilyForm = ref({
	familyName: '',
	kitchenAppliances:[]
});

onShow(() => {
	if (userStore.isLoggedIn) {
		loadFamily();
	} else {
		familyData.value = {};
		memberList.value =[];
	}
});

async function loadFamily() {
	loading.value = true;
	try {
		const data = await familyApi.getMyFamily();
		familyData.value = data || {};
		memberList.value = data?.members ||[];
	} catch (err) {
		console.error('加载家庭数据失败', err);
	} finally {
		loading.value = false;
	}
}

function goAddMember() {
	nav.navigate(PAGE_MEMBER_EDIT, { familyId: familyData.value.familyId });
}

function goMemberDetail(memberId) {
	nav.navigate(PAGE_MEMBER_DETAIL, { memberId });
}

function avatarColor(gender) {
	return gender === 1 ? '#4a90d9' : '#e86ca4';
}

function applianceLabel(code) {
	// 使用我们新的字典工具
	return getDictLabel(KITCHEN_APPLIANCES, code) || code;
}

const riskSummary = computed(() => {
	const summary = {
		chronicCount: 0,
		allergyCount: 0,
		dietCount: 0,
		specialCount: 0,
		allAllergens:[]
	};

	memberList.value.forEach(member => {
		if (member.chronicDiseases && member.chronicDiseases.length > 0) {
			summary.chronicCount++;
		}
		if (member.allergens && member.allergens.length > 0) {
			summary.allergyCount++;
			member.allergens.forEach(a => {
				const label = getDictLabel(ALLERGEN_PRESETS, a);
				if (label !== '-' && !summary.allAllergens.includes(label)) {
					summary.allAllergens.push(label);
				}
			});
		}
		if (member.healthGoals && member.healthGoals.length > 0) {
			summary.dietCount++;
		}
		if (member.specialStage && member.specialStage !== 0) {
			summary.specialCount++;
		}
	});

	return summary;
});

function getHealthTags(member) {
	const tags = [];
	if (member.chronicDiseases && member.chronicDiseases.length) {
		member.chronicDiseases.forEach(d => {
			tags.push({ text: getDictLabel(CHRONIC_DISEASES, d), type: 'danger' });
		});
	}
	if (member.allergens && member.allergens.length) {
		member.allergens.forEach(a => {
			tags.push({ text: getDictLabel(ALLERGEN_PRESETS, a), type: 'warning' });
		});
	}

	const displayTags = tags.slice(0, 3);
	if (tags.length > 3) {
		displayTags.push({ text: '...', type: 'info' });
	}

	return displayTags;
}

// 【新增】：弹窗逻辑
function openFamilyEdit() {
	editFamilyForm.value.familyName = familyData.value.familyName || '';
	editFamilyForm.value.kitchenAppliances =[...(familyData.value.kitchenAppliances || [])];
	showFamilyEdit.value = true;
}

function toggleAppliance(val) {
	const idx = editFamilyForm.value.kitchenAppliances.indexOf(val);
	if (idx > -1) {
		editFamilyForm.value.kitchenAppliances.splice(idx, 1);
	} else {
		editFamilyForm.value.kitchenAppliances.push(val);
	}
}

async function submitFamilyEdit() {
	if (!editFamilyForm.value.familyName.trim()) {
		return uni.showToast({ title: '家庭名称不能为空', icon: 'none' });
	}
	submitLoading.value = true;
	try {
		await familyApi.updateMyFamily(editFamilyForm.value);
		uni.showToast({ title: '保存成功', icon: 'success' });
		showFamilyEdit.value = false;
		loadFamily(); // 重新拉取数据刷新页面
	} catch (e) {
		console.error('更新家庭失败', e);
	} finally {
		submitLoading.value = false;
	}
}
</script>



<style lang="scss" scoped>
// @import url('https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@400;500;700;900&display=swap');

.family-page {
	min-height: 100vh;
	background: #F7F8FA;
	font-family: 'Noto Sans SC', sans-serif;
}

@mixin styled-card {
	background: #ffffff;
	border-radius: 24rpx;
	box-shadow: 0 10rpx 40rpx rgba(120, 120, 120, 0.05);
	padding: 32rpx;
}

/* 未登录 & 加载状态 */
.need-login, .loading-wrap {
	display: flex;
	flex-direction: column;
	align-items: center;
	padding-top: 240rpx;
}
.need-login .icon-wrap {
	width: 200rpx;
	height: 200rpx;
	background: #f0f0f0;
	border-radius: 50%;
	display: flex;
	align-items: center;
	justify-content: center;
	margin-bottom: 32rpx;
}
.need-login .tip { 
	font-size: 32rpx; 
	font-weight: 700;
	color: #333; 
}
.loading-wrap .loading-text { 
	font-size: 26rpx; 
	color: #999; 
	margin-top: 24rpx; 
}

.main-area {
	padding: 24rpx;
}

.family-card {
	@include styled-card;
}
.card-header {
	display: flex;
	align-items: center;
	gap: 24rpx;
	margin-bottom: 24rpx;
}
.icon-box {
	width: 88rpx;
	height: 88rpx;
	background: #E6FAF4;
	border-radius: 24rpx;
	display: flex;
	align-items: center;
	justify-content: center;
}
.card-info {
	flex: 1;
	display: flex;
	flex-direction: column;
	gap: 4rpx;
}
.family-name {
	font-size: 40rpx;
	font-weight: 900;
	color: #333;
}
.family-sub {
	font-size: 24rpx;
	font-weight: 500;
	color: #999;
	text-transform: uppercase;
	letter-spacing: 1rpx;
}
.appliance-tags {
	display: flex;
	flex-wrap: wrap;
	align-items: center;
	gap: 16rpx;
	margin-top: 16rpx;
	padding-top: 16rpx;
	border-top: 1rpx solid #F0F0F0;
}
.tag-title {
	font-size: 24rpx;
	color: #aaa;
}
.tag-item {
	font-size: 24rpx;
	font-weight: 500;
	color: #666;
	background: #f5f5f5;
	border-radius: 8rpx;
	padding: 4rpx 16rpx;
}

.risk-overview-card {
	@include styled-card;
	margin-top: 24rpx;
	border-left: 10rpx solid #D94A4E;
}
.overview-header {
	display: flex;
	align-items: center;
	gap: 12rpx;
	margin-bottom: 24rpx;
}
.overview-title {
	font-size: 28rpx;
	font-weight: 900;
	color: #D94A4E;
	letter-spacing: 1rpx;
}
.overview-content {
	display: flex;
	flex-direction: column;
	gap: 24rpx;
}
.risk-stat-row {
	display: grid;
	grid-template-columns: repeat(2, 1fr);
	gap: 16rpx;
}
.risk-stat-item {
	border-radius: 16rpx;
	padding: 24rpx;
	display: flex;
	justify-content: space-between;
	align-items: flex-end;
}
.chronic-theme { background: #FFF1F0; }
.allergy-theme { background: #FFF8E5; }
.diet-theme { background: #E6FAF4; }
.special-theme { background: #EBF5FF; }

.stat-label {
	font-size: 24rpx;
	font-weight: 500;
	color: #666;
}
.stat-num {
	font-size: 44rpx;
	font-weight: 900;
	line-height: 1;
	color: #333;
	.unit {
		font-size: 24rpx;
		font-weight: 500;
		margin-left: 4rpx;
	}
}
.risk-tags-row {
	background: #FFF1F0;
	border-radius: 16rpx;
	padding: 20rpx;
	border: 1rpx dashed #ffc6c6;
}
.tags-label-wrap {
	display: flex;
	align-items: center;
	gap: 8rpx;
	margin-bottom: 12rpx;
}
.risk-tags-label {
	font-size: 24rpx;
	font-weight: 700;
	color: #C0392B;
}
.risk-tags {
	display: flex;
	flex-wrap: wrap;
	gap: 12rpx;
}
.risk-tag {
	font-size: 22rpx;
	font-weight: 700;
	color: #fff;
	background: #D94A4E;
	border-radius: 8rpx;
	padding: 4rpx 14rpx;
}

.section-title {
	margin: 48rpx 0 16rpx;
	display: flex;
	align-items: center;
	gap: 12rpx;
	
	.title-text {
		font-size: 30rpx;
		font-weight: 900;
		color: #333;
		text-transform: uppercase;
		letter-spacing: 1rpx;
	}
}

.member-list {
	display: flex;
	flex-direction: column;
	gap: 16rpx;
}
.member-list-item {
	@include styled-card;
	display: flex;
	align-items: center;
	gap: 24rpx;
	transition: all 0.2s ease;
	&:active {
		transform: scale(0.98);
		background-color: #f8f8f8;
	}
}
.avatar-squircle {
	width: 110rpx;
	height: 110rpx;
	border-radius: 32rpx;
	display: flex;
	align-items: center;
	justify-content: center;
	flex-shrink: 0;
}
.avatar-text {
	font-size: 52rpx;
	font-weight: 900;
	color: #fff;
}
.member-info {
	flex: 1;
	display: flex;
	flex-direction: column;
	gap: 12rpx;
}
.member-name {
	font-size: 32rpx;
	font-weight: 700;
	color: #333;
}
.tag-row {
	display: flex;
	flex-wrap: wrap;
	gap: 10rpx;
}
.health-tag {
	font-size: 22rpx;
	font-weight: 500;
	padding: 4rpx 14rpx;
	border-radius: 8rpx;
	&--danger { background: #FFF1F0; color: #D94A4E; }
	&--warning { background: #FFF8E5; color: #F2994A; }
	&--info { background: #f0f0f0; color: #888; }
}
.arrow-icon {
	flex-shrink: 0;
}

.add-card {
	border: 2rpx dashed #d5d5d5;
	background: #fdfdfd;
	box-shadow: none;
}
.add-icon-wrap {
	width: 110rpx;
	height: 110rpx;
	border-radius: 32rpx;
	background: #E6FAF4;
	display: flex;
	align-items: center;
	justify-content: center;
}
.bottom-add-btn {
	margin-top: 32rpx;
	height: 100rpx;
	background: #E6FAF4;
	border-radius: 20rpx;
	display: flex;
	align-items: center;
	justify-content: center;
	gap: 12rpx;
	font-size: 30rpx;
	font-weight: 700;
	color: #00AF9B;
	transition: all 0.2s ease;
	&:active {
		background-color: #d1f2e9;
	}
}

/* 编辑家庭弹窗样式 */
.edit-family-panel {
	padding: 50rpx 40rpx 60rpx;
	.panel-title { 
		font-size: 36rpx; font-weight: 800; color: #333; 
		margin-bottom: 50rpx; display: block; text-align: center; 
	}
	.form-item {
		margin-bottom: 50rpx;
		.label { 
			font-size: 30rpx; font-weight: 700; color: #333; 
			margin-bottom: 24rpx; display: block; 
		}
		.sub-label { font-size: 22rpx; color: #999; font-weight: 400; margin-left: 10rpx; }
	}
	.appliance-grid {
		display: flex; flex-wrap: wrap; gap: 24rpx;
		.app-tag {
			padding: 14rpx 34rpx; background: #F5F5F5; border-radius: 100rpx; 
			font-size: 26rpx; color: #666; transition: all 0.2s; border: 2rpx solid transparent;
			&.active { 
				background: #E6FAF4; color: #00AF9B; 
				border-color: #00AF9B; font-weight: bold; 
			}
		}
	}
}
</style>