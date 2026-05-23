<template>
	<view class="edit-profile-container">
		<!-- 1. 自定义导航栏 -->
		<u-navbar 
			:title="isEdit ? '优化健康画像' : '添加家庭成员'" 
			:autoBack="true" 
			placeholder
			bgColor="#FFFFFF"
			titleStyle="font-weight: 800; color: #191C1C; font-family: 'Plus Jakarta Sans', sans-serif;"
		/>

		<!-- 2. 优雅的步骤进度条 -->
		<view class="progress-header">
			<view class="steps-wrapper">
				<view class="step-dot" :class="{ active: currentStep >= 1, done: currentStep > 1 }"></view>
				<view class="step-line" :class="{ active: currentStep > 1 }"></view>
				<view class="step-dot" :class="{ active: currentStep >= 2, done: currentStep > 2 }"></view>
				<view class="step-line" :class="{ active: currentStep > 2 }"></view>
				<view class="step-dot" :class="{ active: currentStep >= 3 }"></view>
			</view>
			<view class="step-text">{{ stepTitles[currentStep - 1] }}</view>
		</view>

		<view class="main-form">
			<!-- ================= 步骤 1: 基础生理 ================= -->
			<view v-if="currentStep === 1" class="animate-fade-in">
				<view class="bento-card">
					<view class="card-label">如何称呼这位成员？</view>
					<u-input 
						v-model="form.roleName" 
						placeholder="例如：爸爸 / 豆豆" 
						border="none" 
						fontSize="36rpx"
						customStyle="background: #F8FAF9; padding: 24rpx; border-radius: 20rpx; font-weight: 700;"
					/>
				</view>

				<view class="bento-card">
					<view class="card-label">生理性别</view>
					<view class="gender-selector">
						<view class="gender-item" :class="{ active: form.gender === 1 }" @click="form.gender = 1">
							<u-icon name="man" :color="form.gender === 1 ? '#FFF' : '#006A63'" size="28"></u-icon>
							<text>男</text>
						</view>
						<view class="gender-item female" :class="{ active: form.gender === 0 }" @click="form.gender = 0">
							<u-icon name="woman" :color="form.gender === 0 ? '#FFF' : '#FF2D55'" size="28"></u-icon>
							<text>女</text>
						</view>
					</view>
				</view>

				<view class="bento-card">
					<view class="card-label">出生日期</view>
					<view class="action-trigger" @click="showDate = true">
						<text :class="{ val: form.birthDate }">{{ form.birthDate || '点击选择日期' }}</text>
						<u-icon name="calendar" color="#9AA49D" size="20"></u-icon>
					</view>
				</view>

				<view class="stats-grid">
					<view class="bento-card mini">
						<view class="card-label">身高 (cm)</view>
						<view class="stepper-row">
							<view class="s-btn" @click="adjustHeight(-1)">-</view>
							<input type="number" v-model="form.height" class="s-input" />
							<view class="s-btn" @click="adjustHeight(1)">+</view>
						</view>
					</view>
					<view class="bento-card mini">
						<view class="card-label">体重 (kg)</view>
						<view class="stepper-row">
							<view class="s-btn" @click="adjustWeight(-0.5)">-</view>
							<input type="number" v-model="form.weight" class="s-input" />
							<view class="s-btn" @click="adjustWeight(0.5)">+</view>
						</view>
					</view>
				</view>

				<view class="bento-card">
					<view class="card-label">日常活动量</view>
					<view class="level-pills">
						<view 
							v-for="item in ACTIVITY_LEVELS" :key="item.value"
							class="level-pill" :class="{ active: form.activityLevel === item.value }"
							@click="form.activityLevel = item.value"
						>
							<text class="l-title">{{ item.label }}</text>
						</view>
					</view>
				</view>
			</view>

			<!-- ================= 步骤 2: 健康风险 ================= -->
			<view v-if="currentStep === 2" class="animate-fade-in">
				<view class="bento-card">
					<view class="card-label">健康目标 <text class="sub">(多选)</text></view>
					<view class="tag-cloud">
						<view 
							v-for="item in HEALTH_GOALS" :key="item.value"
							class="tag-pill" :class="{ active: form.healthGoals.includes(item.value) }"
							@click="toggleList(form.healthGoals, item.value)"
						>
							{{ item.label }}
						</view>
					</view>
				</view>

				<view class="bento-card danger-style">
					<view class="card-label">需避开的过敏原</view>
					<view class="selected-tags" v-if="form.allergens.length">
						<view class="risk-tag" v-for="(tag, index) in form.allergens" :key="index">
							{{ getAllergenLabel(tag) }}
							<u-icon name="close" size="12" @click="form.allergens.splice(index, 1)"></u-icon>
						</view>
					</view>
					<view class="preset-box">
						<text class="p-title">快捷添加：</text>
						<view class="p-tags">
							<text v-for="p in ALLERGEN_PRESETS" :key="p.value" @click="addPresetAllergen(p.value)">{{ p.label }}</text>
						</view>
					</view>
				</view>

				<view class="bento-card warning-style">
					<view class="card-label">慢病防控事项</view>
					<view class="tag-cloud">
						<view 
							v-for="item in CHRONIC_DISEASES" :key="item.value"
							class="tag-pill warning" :class="{ active: form.chronicDiseases.includes(item.value) }"
							@click="toggleList(form.chronicDiseases, item.value)"
						>
							{{ item.label }}
						</view>
					</view>
				</view>
			</view>

			<!-- ================= 步骤 3: 口味偏好 ================= -->
			<view v-if="currentStep === 3" class="animate-fade-in">
				<view class="bento-card slider-card">
					<view class="card-label">嗜辣程度 <text class="sub-val">{{ ['不吃辣', '微辣', '中辣', '重辣'][form.spicinessLevel] }}</text></view>
					<u-slider v-model="form.spicinessLevel" :min="0" :max="3" activeColor="#FF6B35" />
				</view>

				<view class="bento-card slider-card">
					<view class="card-label">重咸程度 <text class="sub-val">{{ form.saltinessLevel }}级</text></view>
					<u-slider v-model="form.saltinessLevel" :min="1" :max="5" activeColor="#006A63" />
				</view>

				<view class="bento-card">
					<view class="card-label">特别不爱吃的 (挑食)</view>
					<view class="input-tag-box">
						<view class="tags-row">
							<text class="i-tag" v-for="(p, i) in form.pickyEatingList" :key="i">
								{{ p }} <u-icon name="close" size="10" @click="form.pickyEatingList.splice(i, 1)"></u-icon>
							</text>
						</view>
						<view class="input-row">
							<u-input v-model="customPickyInput" placeholder="输入食材名称" border="none" />
							<view class="add-btn" @click="addCustomPicky">添加</view>
						</view>
					</view>
				</view>
			</view>
		</view>

		<!-- 3. 固定底部导航 -->
		<view class="footer-actions">
			<view v-if="currentStep > 1" class="btn-secondary" @click="currentStep--">上一步</view>
			<view class="btn-primary" @click="handleNext">
				{{ currentStep < 3 ? '下一步' : (isEdit ? '保存修改' : '立即创建') }}
				<u-loading-icon v-if="submitting" size="18" color="#FFF"></u-loading-icon>
			</view>
		</view>

		<!-- 弹窗组件 -->
		<u-datetime-picker :show="showDate" v-model="tempDate" mode="date" @confirm="confirmDate" @cancel="showDate = false" :maxDate="Number(new Date())" />
	</view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { memberApi } from '@/utils/api.js';
import nav from '@/utils/nav.js';
import {
	HEALTH_GOALS, CHRONIC_DISEASES, ALLERGEN_PRESETS, ACTIVITY_LEVELS,
	getDictLabel
} from '@/utils/dict.js';

const stepTitles = ['基础生理背景', '识别健康风险', '定义你的口味'];
const currentStep = ref(1);
const submitting = ref(false);
const isEdit = ref(false);
const showDate = ref(false);
const tempDate = ref(Number(new Date('1990-01-01')));
const customPickyInput = ref('');

const form = reactive({
	id: null, familyId: null, roleName: '', gender: 1, birthDate: '',
	height: 170, weight: 65, activityLevel: 2,
	healthGoals: [], chronicDiseases: [], allergens: [],
	spicinessLevel: 0, saltinessLevel: 3, sweetnessLevel: 3,
	pickyEatingList: []
});

onLoad(async (opt) => {
	if (opt.familyId) form.familyId = opt.familyId;
	
	// 【新增判断】：如果是首次完善自己，默认称呼填“本人”
	if (opt.isSelf === '1') {
		form.roleName = '本人';
	}
	
	if (opt.memberId) {
		isEdit.value = true;
		form.id = opt.memberId;
		loadDetail();
	}
});

const loadDetail = async () => {
	const res = await memberApi.getProfile(form.id);
	Object.assign(form, res);
};

const handleNext = () => {
	if (currentStep.value < 3) {
		if (currentStep.value === 1 && !form.roleName) return uni.showToast({ title: '请填写称呼', icon: 'none' });
		currentStep.value++;
	} else {
		submit();
	}
};

const submit = async () => {
	submitting.value = true;
	try {
		await memberApi.save(form);
		uni.showToast({ title: '保存成功' });
		setTimeout(() => nav.back(), 1000);
	} finally {
		submitting.value = false;
	}
};

// 交互逻辑
const toggleList = (list, val) => {
	const idx = list.indexOf(val);
	idx > -1 ? list.splice(idx, 1) : list.push(val);
};

const addPresetAllergen = (val) => {
	if (form.allergens.length < 5 && !form.allergens.includes(val)) form.allergens.push(val);
};

const addCustomPicky = () => {
	if (customPickyInput.value && !form.pickyEatingList.includes(customPickyInput.value)) {
		form.pickyEatingList.push(customPickyInput.value);
		customPickyInput.value = '';
	}
};

const adjustHeight = (v) => form.height = Math.max(50, Math.min(230, form.height + v));
const adjustWeight = (v) => form.weight = Math.max(10, Math.min(200, form.weight + v));
const confirmDate = (e) => {
	const d = new Date(e.value);
	form.birthDate = `${d.getFullYear()}-${(d.getMonth()+1).toString().padStart(2,'0')}-${d.getDate().toString().padStart(2,'0')}`;
	showDate.value = false;
};
const getAllergenLabel = (v) => getDictLabel(ALLERGEN_PRESETS, v);
</script>

<style lang="scss" scoped>
.edit-profile-container {
	min-height: 100vh;
	background: #F8FAF9;
	padding-bottom: 180rpx;
}

/* 步骤进度条 */
.progress-header {
	padding: 40rpx 80rpx;
	display: flex; flex-direction: column; align-items: center;
	.steps-wrapper {
		display: flex; align-items: center; width: 100%; margin-bottom: 20rpx;
		.step-dot { 
			width: 20rpx; height: 20rpx; border-radius: 50%; background: #E1E3E2; 
			&.active { background: #006A63; box-shadow: 0 0 15rpx rgba(0,106,99,0.3); }
			&.done { background: #abf4ac; }
		}
		.step-line { 
			flex: 1; height: 4rpx; background: #E1E3E2; margin: 0 10rpx;
			&.active { background: #006A63; }
		}
	}
	.step-text { font-size: 32rpx; font-weight: 800; color: #191C1C; font-family: 'Plus Jakarta Sans'; }
}

.main-form { padding: 0 32rpx; }

/* Bento 卡片 */
.bento-card {
	background: #FFFFFF; border-radius: 40rpx; padding: 40rpx; margin-bottom: 24rpx;
	box-shadow: 0 4rpx 20rpx rgba(25, 28, 28, 0.03);
	.card-label { font-size: 28rpx; font-weight: 800; color: #3F4A3C; margin-bottom: 24rpx; 
		.sub { color: #9AA49D; font-size: 22rpx; font-weight: 400; margin-left: 10rpx; }
		.sub-val { color: #006A63; float: right; }
	}
}

.stats-grid { display: flex; gap: 24rpx; .mini { flex: 1; } }

/* 性别选择器 */
.gender-selector {
	display: flex; gap: 24rpx;
	.gender-item {
		flex: 1; height: 120rpx; border-radius: 30rpx; background: #F8FAF9;
		display: flex; align-items: center; justify-content: center; gap: 16rpx;
		font-weight: 800; transition: all 0.3s;
		&.active { background: #006A63; color: #FFF; transform: scale(1.02); }
		&.female.active { background: #FF2D55; }
	}
}

/* 动作触发器 */
.action-trigger {
	background: #F8FAF9; padding: 30rpx; border-radius: 24rpx;
	display: flex; justify-content: space-between; align-items: center;
	color: #9AA49D; font-weight: 600;
	.val { color: #191C1C; }
}

/* 步进数值 */
.stepper-row {
	display: flex; align-items: center; justify-content: space-between;
	background: #F8FAF9; border-radius: 20rpx; padding: 10rpx;
	.s-btn { width: 60rpx; height: 60rpx; display: flex; align-items: center; justify-content: center; font-size: 40rpx; color: #006A63; font-weight: bold; }
	.s-input { flex: 1; text-align: center; font-size: 32rpx; font-weight: 800; color: #191C1C; }
}

/* 活跃度 Pill */
.level-pills {
	display: flex; flex-wrap: wrap; gap: 16rpx;
	.level-pill {
		padding: 20rpx 30rpx; border-radius: 20rpx; background: #F8FAF9;
		&.active { background: #E6F1F0; border: 2rpx solid #006A63; .l-title { color: #006A63; } }
		.l-title { font-size: 26rpx; font-weight: 700; color: #6F7A6B; }
	}
}

/* 标签云 */
.tag-cloud {
	display: flex; flex-wrap: wrap; gap: 16rpx;
	.tag-pill {
		padding: 14rpx 30rpx; border-radius: 100rpx; background: #F8FAF9;
		font-size: 24rpx; font-weight: 700; color: #6F7A6B; transition: all 0.2s;
		&.active { background: #006A63; color: #FFF; }
		&.warning.active { background: #835500; }
	}
}

/* 过敏原 & 风险样式 */
.risk-tag {
	display: inline-flex; align-items: center; gap: 10rpx;
	background: #FFDAD6; color: #BA1A1A; padding: 8rpx 20rpx; border-radius: 12rpx; font-size: 24rpx; font-weight: 700; margin: 0 10rpx 10rpx 0;
}
.preset-box {
	margin-top: 30rpx; border-top: 1rpx solid #F2F4F3; padding-top: 20rpx;
	.p-title { font-size: 22rpx; color: #9AA49D; }
	.p-tags { display: flex; flex-wrap: wrap; gap: 15rpx; margin-top: 10rpx; 
		text { font-size: 22rpx; color: #006A63; font-weight: 600; background: #E6F1F0; padding: 4rpx 16rpx; border-radius: 8rpx; }
	}
}

/* 挑食输入 */
.input-tag-box {
	background: #F8FAF9; padding: 20rpx; border-radius: 24rpx;
	.tags-row { display: flex; flex-wrap: wrap; gap: 10rpx; margin-bottom: 10rpx; }
	.i-tag { font-size: 22rpx; background: #E1E3E2; padding: 6rpx 16rpx; border-radius: 8rpx; display: flex; align-items: center; gap: 8rpx; }
	.input-row { display: flex; align-items: center; .add-btn { color: #006A63; font-weight: 800; padding: 0 20rpx; } }
}

/* 底部操作 */
.footer-actions {
	position: fixed; bottom: 0; left: 0; right: 0; padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	background: rgba(248, 250, 249, 0.8); backdrop-filter: blur(10px);
	display: flex; gap: 24rpx;
	.btn-secondary { 
		flex: 1; height: 100rpx; border-radius: 50rpx; background: #E1E3E2;
		display: flex; align-items: center; justify-content: center; font-weight: 800; color: #3F4A3C;
	}
	.btn-primary { 
		flex: 2; height: 100rpx; border-radius: 50rpx; background: #006A63;
		display: flex; align-items: center; justify-content: center; gap: 16rpx;
		font-weight: 800; color: #FFF; box-shadow: 0 10rpx 30rpx rgba(0,106,99,0.25);
	}
}

.animate-fade-in { animation: fadeIn 0.4s ease-out; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: translateY(0); } }
</style>