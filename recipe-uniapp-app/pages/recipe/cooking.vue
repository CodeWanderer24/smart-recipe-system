<template>
	<view class="immersive-cooking-page">
		<!-- 1. 磨砂玻璃导航栏 (已适配安全区域) -->
		<view class="glass-header" :style="{ paddingTop: safeAreaInsets.top + 'px' }">
			<view class="header-action" @click="exitCooking">
				<u-icon name="close" color="#FFFFFF" size="24"></u-icon>
			</view>
			<view class="recipe-identity">
				<text class="recipe-name">{{ recipeName }}</text>
				<text class="step-indicator">STEP {{ currentStepIndex + 1 }} OF {{ steps.length }}</text>
			</view>
			<view class="header-action">
				<!-- 占位，保持平衡 -->
			</view>
		</view>

		<!-- 2. 主体烹饪区域 (Swiper，已撑开并增加内边距) -->
		<swiper 
			class="cooking-canvas"
			:class="{ 'swiper-disabled': showCheckin || showComplete }"
			:current="currentStepIndex" 
			@change="onSwiperChange"
			:style="{ paddingTop: (safeAreaInsets.top + 44) + 'px', paddingBottom: (safeAreaInsets.bottom + 110) + 'px' }"
		>
			<swiper-item v-for="(step, index) in steps" :key="index">
				<view class="step-bento-box">
					<!-- 步骤数字标签 -->
					<view class="step-index-pill">STEP {{ index + 1 }}</view>
					
					<!-- 步骤配图 (Bento风格) -->
					<view class="step-media" v-if="step.img_url">
						<image class="media-content" :src="step.img_url" mode="aspectFill"></image>
						<view class="media-overlay"></view>
					</view>

					<!-- 核心操作指令 -->
					<view class="instruction-card">
						<text class="instruction-text">{{ step.desc }}</text>
						
						<!-- 计时器中控台 (Timer Console) -->
						<view class="timer-console" v-if="step.timer_sec > 0">
							<view class="timer-display" :class="timerStateClass">
								<view class="timer-glow"></view>
								<text class="digits">{{ formatTime(timerSeconds) }}</text>
							</view>
							
							<view class="timer-actions">
								<view class="t-btn reset" @click="resetTimer">
									<u-icon name="reload" color="#9AA49D" size="18"></u-icon>
								</view>
								<view class="t-btn primary" @click="toggleTimer">
									<u-icon :name="timerRunning ? 'pause' : 'play-right-fill'" color="#FFFFFF" size="24"></u-icon>
								</view>
							</view>
						</view>
					</view>
				</view>
			</swiper-item>
		</swiper>

		<!-- 3. 底部进度导航栏 (已适配安全区域) -->
		<view class="floating-controls" :style="{ paddingBottom: safeAreaInsets.bottom + 'px' }">
			<view class="progress-bar-wrap">
				<view class="progress-track">
					<view class="progress-active" :style="{ width: ((currentStepIndex + 1) / steps.length * 100) + '%' }"></view>
				</view>
			</view>
			
			<view class="nav-buttons">
				<view class="nav-btn secondary" :class="{ disabled: currentStepIndex === 0 }" @click="prevStep">
					<u-icon name="arrow-left" color="#FFFFFF" size="20"></u-icon>
				</view>
				
				<view class="nav-btn primary" @click="nextStep">
					<text class="btn-label">{{ currentStepIndex === steps.length - 1 ? '完成烹饪' : '下一环节' }}</text>
					<u-icon name="arrow-right" color="#FFFFFF" size="20"></u-icon>
				</view>
			</view>
		</view>

		<!-- 4. 打卡弹窗 (可视化改造) -->
		<u-popup :show="showCheckin" round="40rpx" mode="bottom" @close="showCheckin = false">
			<view class="checkin-panel">
				<view class="panel-handle"></view>
				<text class="panel-title">这道菜你吃了多少？</text>
				<text class="panel-sub">系统将根据摄入比例扣除预算并同步积分</text>

				<!-- 视觉占比选择器 -->
				<view class="portion-viz">
					<view class="plate-base">
						<view class="plate-fill" :style="{ height: intakePortion + '%' }">
							<text class="fill-val">{{ intakePortion }}%</text>
						</view>
					</view>
				</view>

				<!-- 【核心修复点】替换为原生 slider，严格保证左右水平滑动，不再有渲染冲突 -->
				<view class="portion-slider">
					<slider 
						class="native-slider"
						:value="intakePortion" 
						:min="10" 
						:max="100" 
						:step="10" 
						activeColor="#006A63" 
						backgroundColor="#E1E3E2" 
						block-color="#FFFFFF"
						:block-size="24"
						@changing="onSliderChange"
						@change="onSliderChange"
					/>
				</view>

				<view class="kcal-stat">
					<view class="stat-box">
						<text class="label">预计摄入</text>
						<text class="value">{{ estimatedKcal }} <text class="unit">kcal</text></text>
					</view>
				</view>

				<u-button 
					text="确认打卡 · 记录健康" 
					shape="circle" 
					:loading="checkinLoading"
					@click="doCheckin"
					:custom-style="{ background: '#006A63', color: '#FFF', height: '110rpx', fontWeight: '800', marginTop: '40rpx', border: 'none' }"
				/>
			</view>
		</u-popup>
		
		<!-- 烹饪完成引导 (Bento风格) -->
		<u-popup :show="showComplete" round="40rpx" mode="center" @close="showComplete = false">
			<view class="success-bento">
				<view class="success-icon">🥘</view>
				<text class="s-title">美味大功告成！</text>
				<text class="s-desc">这道菜符合您的「低盐/控脂」健康目标</text>
				<view class="s-actions">
					<u-button text="打卡记录" shape="circle" @click="openCheckin" :custom-style="{ background: '#006A63', color: '#FFF', border: 'none' }"></u-button>
					<u-button text="直接返回" shape="circle" @click="goBack" plain :custom-style="{ marginTop: '20rpx', color: '#6F7A6B' }"></u-button>
				</view>
			</view>
		</u-popup>
	</view>
</template>

<script setup>
import { ref, computed } from 'vue';
import { onLoad, onUnload } from '@dcloudio/uni-app';
import { recordApi } from '@/utils/api.js';

const recipeName = ref('');
const recipeId = ref(null);
const totalKcal = ref(0);
const steps = ref([]);
const currentStepIndex = ref(0);
const timerSeconds = ref(0);
const timerRunning = ref(false);

const showCheckin = ref(false);
const showComplete = ref(false);

const intakePortion = ref(100);
const checkinLoading = ref(false);
const safeAreaInsets = ref({ top: 0, bottom: 0 });

let timerInterval = null;

onLoad((opt) => {
	const systemInfo = uni.getSystemInfoSync();
	safeAreaInsets.value = systemInfo.safeAreaInsets || { top: 0, bottom: 0 };
	
	recipeName.value = opt.recipeName || '烹饪中心';
	recipeId.value = opt.recipeId;
	totalKcal.value = Number(opt.totalKcal) || 0;
	steps.value = uni.getStorageSync('temp_cooking_steps') || [];
	uni.removeStorageSync('temp_cooking_steps');
	initStepTimer();
});

onUnload(() => {
	if (timerInterval) {
		clearInterval(timerInterval);
		timerInterval = null;
	}
	timerRunning.value = false;
});

const timerStateClass = computed(() => {
	if (!timerRunning.value && timerSeconds.value > 0) return 'paused';
	if (timerSeconds.value <= 10 && timerSeconds.value > 0) return 'urgent';
	return '';
});

const estimatedKcal = computed(() => Math.round(totalKcal.value * (intakePortion.value / 100)));

const formatTime = (s) => `${Math.floor(s / 60).toString().padStart(2, '0')}:${(s % 60).toString().padStart(2, '0')}`;

function initStepTimer() {
	if(steps.value.length === 0) return;
	const s = steps.value[currentStepIndex.value];
	timerSeconds.value = s?.timer_sec || 0;
}

function toggleTimer() {
	if (timerRunning.value) {
		clearInterval(timerInterval);
		timerRunning.value = false;
	} else {
		if (timerSeconds.value <= 0) return;
		timerRunning.value = true;
		timerInterval = setInterval(() => {
			if (timerSeconds.value > 0) {
				timerSeconds.value--;
				if (timerSeconds.value === 0) {
					clearInterval(timerInterval);
					timerRunning.value = false;
					uni.vibrateLong();
				}
			}
		}, 1000);
	}
}

function resetTimer() {
	clearInterval(timerInterval);
	timerRunning.value = false;
	initStepTimer();
}

function nextStep() {
	if (currentStepIndex.value < steps.value.length - 1) {
		currentStepIndex.value++;
		resetTimer();
	} else {
		showComplete.value = true;
	}
}

function prevStep() {
	if (currentStepIndex.value > 0) {
		currentStepIndex.value--;
		resetTimer();
	}
}

function onSwiperChange(e) { 
	currentStepIndex.value = e.detail.current;
	resetTimer(); 
}

function openCheckin() { 
	showComplete.value = false; 
	showCheckin.value = true; 
}

// 监听原生slider的值改变
function onSliderChange(e) {
	intakePortion.value = e.detail.value;
}

function exitCooking() { uni.navigateBack(); }
function goBack() { uni.navigateBack(); }

async function doCheckin() {
	checkinLoading.value = true;
	try {
		await recordApi.checkin({
			mealType: 3,
			recipeId: recipeId.value,
			intakePortion: intakePortion.value / 100
		});
		uni.showToast({ title: '记录成功', icon: 'success' });
		setTimeout(() => uni.navigateBack(), 1500);
	} finally {
		checkinLoading.value = false;
	}
}
</script>

<style lang="scss" scoped>
.immersive-cooking-page {
	height: 100vh;
	background: #0D1110;
	display: flex;
	flex-direction: column;
	font-family: 'Plus Jakarta Sans', sans-serif;
	overflow: hidden;
}

.glass-header {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	display: flex;
	align-items: center;
	justify-content: space-between;
	background: rgba(13, 17, 16, 0.8);
	backdrop-filter: blur(20px);
	border-bottom: 1px solid rgba(255, 255, 255, 0.05);
	z-index: 100;
	height: 44px;
	padding: 0 40rpx;

	.recipe-identity {
		text-align: center;
		.recipe-name { display: block; color: #FFF; font-size: 32rpx; font-weight: 800; }
		.step-indicator { font-size: 20rpx; color: #006A63; font-weight: 800; letter-spacing: 2rpx; margin-top: 4rpx; }
	}
	.header-action { width: 64rpx; }
}

.cooking-canvas {
	width: 100%;
	height: 100vh;
	box-sizing: border-box;
}

.swiper-disabled {
	pointer-events: none;
}

.step-bento-box {
	height: 100%;
	padding: 40rpx;
	display: flex;
	flex-direction: column;
	box-sizing: border-box;
}

.step-index-pill {
	align-self: flex-start; background: #006A63; color: #FFF; font-size: 22rpx; 
	font-weight: 800; padding: 8rpx 24rpx; border-radius: 100rpx; margin-bottom: 30rpx;
}

.step-media {
	width: 100%; height: 480rpx; border-radius: 48rpx; overflow: hidden; position: relative;
	margin-bottom: 40rpx; border: 1px solid rgba(255,255,255,0.1);
	.media-content { width: 100%; height: 100%; }
	.media-overlay { position: absolute; inset: 0; background: linear-gradient(180deg, transparent 60%, rgba(0,0,0,0.4)); }
}

.instruction-card {
	flex: 1; background: rgba(255,255,255,0.03); border-radius: 48rpx; 
	padding: 48rpx; border: 1px solid rgba(255,255,255,0.05);
	display: flex; flex-direction: column; justify-content: space-between;
	
	.instruction-text { font-size: 44rpx; color: #FFFFFF; font-weight: 700; line-height: 1.5; }
}

.timer-console {
	margin-top: 40rpx; display: flex; align-items: center; gap: 30rpx;
	.timer-display {
		flex: 1; height: 140rpx; background: #000; border-radius: 32rpx;
		display: flex; align-items: center; justify-content: center; position: relative;
		overflow: hidden; border: 1px solid #1A1C1C;
		
		.digits { font-size: 72rpx; font-weight: 800; color: #006A63; font-family: 'Courier New', monospace; z-index: 2; }
		.timer-glow { position: absolute; inset: 0; background: radial-gradient(circle, rgba(0,106,99,0.15) 0%, transparent 70%); }
		
		&.paused .digits { color: #9AA49D; }
		&.urgent {
			animation: pulse-danger 1s infinite;
			.digits { color: #FF2D55; }
		}
	}
	.timer-actions {
		display: flex; gap: 16rpx;
		.t-btn { 
			width: 110rpx; height: 110rpx; border-radius: 32rpx; 
			display: flex; align-items: center; justify-content: center;
			&.primary { background: #006A63; box-shadow: 0 8rpx 24rpx rgba(0,106,99,0.3); }
			&.reset { background: rgba(255,255,255,0.05); }
		}
	}
}

.floating-controls {
	position: fixed;
	bottom: 0;
	left: 0;
	right: 0;
	padding: 40rpx;
	background: linear-gradient(180deg, transparent, rgba(13, 17, 16, 0.8));
	z-index: 99;
	
	.progress-bar-wrap {
		margin-bottom: 40rpx;
		.progress-track { height: 8rpx; background: rgba(255,255,255,0.1); border-radius: 4rpx; overflow: hidden; }
		.progress-active { height: 100%; background: #006A63; border-radius: 4rpx; transition: width 0.4s cubic-bezier(0.4, 0, 0.2, 1); }
	}
	
	.nav-buttons {
		display: flex; gap: 24rpx;
		.nav-btn {
			height: 110rpx; border-radius: 55rpx; display: flex; align-items: center; justify-content: center;
			&.primary { flex: 2; background: #006A63; color: #FFF; font-weight: 800; gap: 12rpx; box-shadow: 0 10rpx 30rpx rgba(0,106,99,0.3); }
			&.secondary { flex: 1; background: rgba(255,255,255,0.05); border: 1px solid rgba(255,255,255,0.1); }
			&.disabled { opacity: 0.3; pointer-events: none; }
		}
	}
}

.checkin-panel {
	padding: 40rpx; background: #FFF;
	.panel-handle { width: 80rpx; height: 8rpx; background: #E1E3E2; border-radius: 4rpx; margin: 0 auto 40rpx; }
	.panel-title { font-size: 36rpx; font-weight: 800; color: #191C1C; text-align: center; display: block; }
	.panel-sub { font-size: 24rpx; color: #6F7A6B; text-align: center; display: block; margin-top: 10rpx; }
	
	.portion-viz {
		height: 300rpx; display: flex; align-items: center; justify-content: center; margin: 40rpx 0;
		.plate-base {
			width: 240rpx; height: 240rpx; border-radius: 50%; background: #F8FAF9; 
			border: 8rpx solid #E6F1F0; overflow: hidden; position: relative;
			.plate-fill {
				position: absolute; bottom: 0; width: 100%; background: #E6F1F0;
				display: flex; align-items: center; justify-content: center; transition: height 0.3s;
				.fill-val { font-size: 40rpx; font-weight: 800; color: #006A63; }
			}
		}
	}
	
	.portion-slider {
		display: flex;
		align-items: center;
		padding: 20rpx 10rpx;
		
		/* 确保原生slider占满且样式居中正常 */
		.native-slider {
			flex: 1;
			margin: 0; 
		}
	}
	
	.kcal-stat {
		background: #F8FAF9; padding: 30rpx; border-radius: 32rpx; margin-top: 40rpx;
		.stat-box { display: flex; justify-content: space-between; align-items: center; }
		.label { font-size: 26rpx; color: #6F7A6B; font-weight: 700; }
		.value { font-size: 40rpx; font-weight: 800; color: #191C1C; .unit { font-size: 22rpx; color: #9AA49D; } }
	}
}

.success-bento {
	padding: 60rpx; text-align: center; width: 560rpx;
	.success-icon { font-size: 100rpx; margin-bottom: 30rpx; }
	.s-title { font-size: 40rpx; font-weight: 800; color: #191C1C; display: block; }
	.s-desc { font-size: 26rpx; color: #6F7A6B; margin: 20rpx 0 40rpx; display: block; }
}

@keyframes pulse-danger {
	0% { opacity: 1; }
	50% { opacity: 0.6; transform: scale(1.02); }
	100% { opacity: 1; }
	
	
	
}
</style>