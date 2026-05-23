<template>
	<view class="modern-recipe-detail">
		<!-- 1. 沉浸式导航栏 -->
		<u-navbar 
			:title="recipeName" 
			autoBack 
			placeholder 
			bgColor="transparent" 
			titleStyle="color: #FFFFFF; font-weight: 800; font-family: 'Plus Jakarta Sans';"
			leftIconColor="#FFFFFF"
		/>

		<!-- 2. 头图区域 -->
		<view class="hero-section" v-if="recipeDetail">
			<image :src="recipeDetail.coverUrl || '/static/default-recipe.jpg'" mode="aspectFill" class="hero-image" />
			<view class="hero-overlay"></view>
		</view>

		<view class="content-body" v-if="recipeDetail">
			<!-- 3. 核心信息卡片 -->
			<view class="bento-card recipe-header-card">
				<view class="title-row">
					<text class="main-title">{{ recipeDetail.recipeName }}</text>
					<view class="fav-btn" @click="toggleFavorite">
						<u-icon :name="isFavorite ? 'heart-fill' : 'heart'" :color="isFavorite ? '#BA1A1A' : '#9AA49D'" size="28"></u-icon>
					</view>
				</view>
				<view class="taste-tags">
					<u-tag v-if="recipeDetail.cuisineType" :text="getCuisineLabel(recipeDetail.cuisineType)" size="mini" bg-color="#E6F1F0" color="#006A63" border-color="transparent" />
					<u-tag v-if="recipeDetail.spicinessLevel > 0" :text="recipeDetail.spicinessLevel + '级辣'" size="mini" bg-color="#FFF1F0" color="#BA1A1A" border-color="transparent" />
					<u-tag v-if="recipeDetail.reqAppliance" :text="recipeDetail.reqAppliance" size="mini" bg-color="#F4F4F5" color="#909399" border-color="transparent" />
				</view>
				<view class="quick-stats">
					<view class="q-item">
						<text class="q-val">{{ recipeDetail.totalKcal || 0 }}</text>
						<text class="q-lab">Kcal</text>
					</view>
					<view class="q-divider"></view>
					<view class="q-item">
						<text class="q-val">{{ recipeDetail.prepTimeMin || 0 }}</text>
						<text class="q-lab">MINS</text>
					</view>
					<view class="q-divider"></view>
					<view class="q-item">
						<text class="q-val">{{ difficultyMap[recipeDetail.difficulty] || '适中' }}</text>
						<text class="q-lab">难度</text>
					</view>
				</view>
			</view>

			<!-- 4. 营养全景看板 -->
			<view class="bento-card nutrition-dashboard">
				<view class="section-header">
					<text class="section-title">营养全景面板</text>
				</view>
				<view class="macro-nutrients">
					<view class="macro-item pro">
						<text class="v">{{ recipeDetail.totalProteinG || 0 }}g</text>
						<text class="l">蛋白质</text>
					</view>
					<view class="macro-item fat">
						<text class="v">{{ recipeDetail.totalFatG || 0 }}g</text>
						<text class="l">脂肪</text>
					</view>
					<view class="macro-item carb">
						<text class="v">{{ recipeDetail.totalCarbsG || 0 }}g</text>
						<text class="l">碳水</text>
					</view>
				</view>
				<view class="micro-stats-grid">
					<view class="micro-item">
						<text class="mv">{{ recipeDetail.totalSodiumMg || 0 }}mg</text>
						<text class="ml">钠含量</text>
					</view>
					<view class="micro-item">
						<text class="mv">{{ recipeDetail.maxGiValue || 0 }}</text>
						<text class="ml">GI值</text>
					</view>
					<view class="micro-item">
						<text class="mv">{{ recipeDetail.totalPurineMg || 0 }}mg</text>
						<text class="ml">嘌呤</text>
					</view>
				</view>
			</view>

			<!-- 5. 健康适配与 AI 预警 -->
			<view class="bento-card health-match-card">
				<view class="section-header">
					<text class="section-title">健康决策建议</text>
				</view>
				<view class="match-tags" v-if="recipeDetail.suitSpecialStage">
					<view class="m-tag" v-for="stage in recipeDetail.suitSpecialStage" :key="stage">
						{{ getSpecialStageLabel(stage) }}
					</view>
				</view>
				<view class="simple-tags">
					<text class="s-tag" :class="recipeDetail.isHighGi === 1 ? 'red' : 'green'">
						{{ recipeDetail.isHighGi === 1 ? '高GI食物' : '低GI推荐' }}
					</text>
					<text class="s-tag" :class="recipeDetail.isHighSodium === 1 ? 'red' : 'green'">
						{{ recipeDetail.isHighSodium === 1 ? '高盐警告' : '清淡控盐' }}
					</text>
				</view>
				<view class="ai-warning-section" v-if="recipeDetail.warningTags && recipeDetail.warningTags.length > 0">
					<view class="warning-header">
						<u-icon name="info-circle-fill" color="#006A63" size="20"></u-icon>
						<text class="warning-title">家庭成员适配度</text>
					</view>
					<view class="warning-list">
						<view class="warning-item" v-for="(warn, wIndex) in recipeDetail.warningTags" :key="wIndex">
							<view class="warning-left">
								<view class="warning-indicator" :class="warn.color.toLowerCase()"></view>
								<text class="warning-member">{{ warn.roleName || warn.role_name }}</text>
							</view>
							<text class="warning-reason" :class="warn.color.toLowerCase() + '-text'">
								{{ warn.color === 'GREEN' ? '适合食用' : warn.reason }}
							</text>
						</view>
					</view>
				</view>
			</view>

			<!-- 6. 食材清单 -->
			<view class="bento-card ingredients-card">
				<view class="section-header">
					<text class="section-title">食材明细</text>
					<text class="section-sub">INGREDIENTS</text>
				</view>
				<view class="ing-list">
					<view class="ing-item" v-for="(item, index) in recipeDetail.ingredientList" :key="index">
						<view class="ing-info">
							<text class="ing-name">{{ item.ingredientName }}</text>
							<text class="ing-method" v-if="item.processMethod">({{ item.processMethod }})</text>
						</view>
						<text class="ing-weight">{{ item.amountG }}g</text>
					</view>
				</view>
			</view>

			<!-- 7. 烹饪步骤 -->
			<view class="bento-card steps-card">
				<view class="section-header">
					<text class="section-title">烹饪流程</text>
				</view>
				<view class="step-timeline" v-if="recipeDetail.cookingSteps && recipeDetail.cookingSteps.length > 0">
					<view class="step-node" v-for="(step, index) in recipeDetail.cookingSteps" :key="index">
						<view class="step-num">{{ step.step || (index + 1) }}</view>
						<view class="step-content">
							<text class="step-desc">{{ step.desc }}</text>
							<view class="step-timer" v-if="step.timer_sec > 0">
								<u-icon name="clock" size="14" color="#006A63"></u-icon>
								<text>{{ formatTimer(step.timer_sec) }}</text>
							</view>
						</view>
					</view>
				</view>
				<u-empty v-else mode="list" text="暂无烹饪步骤" icon-size="40"></u-empty>
			</view>
			
			<!-- 【新增】8. 社区评价 (买家秀) -->
			<view class="bento-card reviews-card">
				<view class="section-header">
					<text class="section-title">大家的评价</text>
				</view>
				<view v-if="reviews.length > 0" class="review-list">
					<view class="review-item" v-for="review in reviews" :key="review.id">
						<view class="review-header">
							<view class="user-avatar">
								<text>{{ (review.userNickname || '匿').charAt(0) }}</text>
							</view>
							<view class="user-meta">
								<text class="nickname">{{ review.userNickname || '匿名用户' }}</text>
								<u-rate :value="review.rating" readonly size="14"></u-rate>
							</view>
						</view>
						<text class="review-content">{{ review.content }}</text>
						<u-album v-if="review.imgUrls && review.imgUrls.length" :urls="review.imgUrls" singleSize="180rpx" space="10rpx"></u-album>
					</view>
				</view>
				<u-empty v-else mode="message" text="还没有人评价，快来抢沙发吧！"></u-empty>
			</view>

		</view>

		<!-- 9. 悬浮操作栏 -->
		<view class="fixed-footer" v-if="recipeDetail">
			<view class="footer-inner">
				<view class="log-btn" @click="openReviewPanel">
					<u-icon name="chat" color="#006A63" size="24"></u-icon>
					<text>写评价</text>
				</view>
				<view class="cook-btn" @click="startCooking">
					<text>开始烹饪</text>
					<u-icon name="play-right-fill" color="#FFF" size="20"></u-icon>
				</view>
			</view>
		</view>
		
		<!-- 【新增】评价弹窗 -->
		<u-popup :show="showReviewPanel" round="30rpx" mode="bottom" @close="showReviewPanel = false" :closeable="true">
			<view class="review-panel">
				<text class="panel-title">分享你的厨艺</text>
				<view class="form-item">
					<text class="label">星级评分</text>
					<u-rate v-model="reviewForm.rating" size="28" activeColor="#FF6B35"></u-rate>
				</view>
				<view class="form-item">
					<text class="label">评价内容</text>
					<u-textarea v-model="reviewForm.content" placeholder="分享一下味道、难度或者改良建议吧~" border="none" customStyle="background: #F8FAF9; padding: 20rpx; border-radius: 20rpx;"></u-textarea>
				</view>
				<view class="form-item">
					<text class="label">上传成品图 (选填)</text>
					<u-upload
						:fileList="fileList"
						@afterRead="afterRead"
						@delete="deletePic"
						name="file"
						multiple
						:maxCount="3"
						:previewImage="true"
					></u-upload>
				</view>
				<u-button 
					text="提交评价" 
					shape="circle" 
					@click="submitReview" 
					:loading="reviewSubmitting" 
					:custom-style="{ background: '#006A63', color: '#FFF', marginTop: '40rpx', height: '90rpx', border: 'none', fontWeight: 'bold' }" 
				/>
			</view>
		</u-popup>

	</view>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { onLoad } from '@dcloudio/uni-app';
import { recipeApi, commonApi, reviewApi } from '@/utils/api.js'; // 引入新增的API
import { CUISINE_PREFS, SPECIAL_STAGES, getDictLabel } from '@/utils/dict.js';

const recipeId = ref('');
const recipeName = ref('食谱详情');
const recipeDetail = ref(null);
const isFavorite = ref(false);
const difficultyMap = { 1: '简易', 2: '适中', 3: '挑战' };

// 【新增】评价相关
const reviews = ref([]);
const showReviewPanel = ref(false);
const reviewSubmitting = ref(false);
const reviewForm = reactive({
	rating: 5,
	content: '',
	imgUrls: [],
});
const fileList = ref([]); // u-upload 组件需要的数据结构

onLoad((options) => {
	recipeId.value = options.recipeId;
	loadData();
	loadReviews(); // 加载评论
});

async function loadData() {
	try {
		const res = await recipeApi.getDetail(recipeId.value);
		recipeDetail.value = res;
		recipeName.value = res.recipeName;
	} catch (e) {
		uni.showToast({ title: '食谱详情拉取失败', icon: 'none' });
	}
}

// 【新增】加载评论列表
async function loadReviews() {
	try {
		const res = await reviewApi.getList(recipeId.value);
		reviews.value = res || [];
	} catch (e) {
		console.error('加载评论失败', e);
	}
}

const getCuisineLabel = (val) => getDictLabel(CUISINE_PREFS, val);
const getSpecialStageLabel = (val) => getDictLabel(SPECIAL_STAGES, val);
const formatTimer = (s) => s >= 60 ? Math.floor(s/60) + '分钟' : s + '秒';

const toggleFavorite = () => { isFavorite.value = !isFavorite.value; };

const startCooking = () => {
	if (!recipeDetail.value.cookingSteps || recipeDetail.value.cookingSteps.length === 0) {
		return uni.showToast({ title: '该食谱暂无烹饪步骤', icon: 'none' });
	}
	uni.setStorageSync('temp_cooking_steps', recipeDetail.value.cookingSteps);
	uni.navigateTo({
		url: `/pages/recipe/cooking?recipeId=${recipeDetail.value.id}&recipeName=${recipeDetail.value.recipeName}&totalKcal=${recipeDetail.value.totalKcal}`
	});
};

// 【新增】评价相关方法
function openReviewPanel() {
	showReviewPanel.value = true;
}

async function afterRead(event) {
	const { file } = event;
	uni.showLoading({ title: '上传中...' });
	for (let i = 0; i < file.length; i++) {
		try {
			const result = await commonApi.uploadFile(file[i].url);
			fileList.value.push({ url: result });
		} catch (e) {
			uni.showToast({ title: '有图片上传失败', icon: 'none' });
		}
	}
	uni.hideLoading();
}

function deletePic(event) {
	fileList.value.splice(event.index, 1);
}

async function submitReview() {
	if (!reviewForm.content.trim()) {
		return uni.showToast({ title: '评价内容不能为空哦', icon: 'none' });
	}
	reviewSubmitting.value = true;
	try {
		reviewForm.imgUrls = fileList.value.map(f => f.url);
		await reviewApi.submit({
			recipeId: recipeId.value,
			...reviewForm
		});
		uni.showToast({ title: '评价成功，等待审核', icon: 'success' });
		showReviewPanel.value = false;
		// 重置表单
		reviewForm.rating = 5;
		reviewForm.content = '';
		reviewForm.imgUrls = [];
		fileList.value = [];
		loadReviews(); // 重新加载评论（虽然要审核，但可以先刷新一下）
	} catch (e) {
		console.error('提交评价失败', e);
	} finally {
		reviewSubmitting.value = false;
	}
}
</script>

<style lang="scss" scoped>
.modern-recipe-detail {
	min-height: 100vh;
	background: #F8FAF9;
	padding-bottom: 220rpx;
}

.hero-section {
	position: absolute; top: 0; left: 0; right: 0; height: 560rpx;
	.hero-image { width: 100%; height: 100%; }
	.hero-overlay {
		position: absolute; inset: 0;
		background: linear-gradient(180deg, rgba(0,0,0,0.4) 0%, transparent 40%, #F8FAF9 100%);
	}
}

.content-body { position: relative; z-index: 10; margin-top: 420rpx; padding: 0 32rpx; }

.bento-card {
	background: #FFFFFF; border-radius: 40rpx; padding: 40rpx; margin-bottom: 24rpx;
	box-shadow: 0 4rpx 24rpx rgba(25, 28, 28, 0.04);
}

.section-header {
	display: flex; align-items: baseline; gap: 12rpx; margin-bottom: 24rpx;
	.section-title { font-size: 32rpx; font-weight: 800; color: #191C1C; }
	.section-sub { font-size: 20rpx; color: #9AA49D; font-weight: 700; letter-spacing: 2rpx; }
}

.recipe-header-card {
	.title-row { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 20rpx;
		.main-title { font-size: 44rpx; font-weight: 800; color: #191C1C; flex: 1; }
	}
	.taste-tags { display: flex; flex-wrap: wrap; gap: 12rpx; margin-bottom: 32rpx; }
	.quick-stats {
		display: flex; align-items: center; justify-content: space-around;
		.q-item { text-align: center; .q-val { font-size: 36rpx; font-weight: 800; color: #006A63; display: block; } .q-lab { font-size: 20rpx; color: #9AA49D; font-weight: 700; } }
		.q-divider { width: 2rpx; height: 40rpx; background: #E1E3E2; }
	}
}

.macro-nutrients {
	display: flex; gap: 20rpx; margin-bottom: 30rpx;
	.macro-item {
		flex: 1; padding: 24rpx; border-radius: 24rpx; display: flex; flex-direction: column;
		.v { font-size: 32rpx; font-weight: 800; color: #191C1C; }
		.l { font-size: 20rpx; font-weight: 700; color: #6F7A6B; }
		&.pro { background: #E6F1F0; } &.fat { background: #FFF1F0; } &.carb { background: #FFF8E5; }
	}
}

.micro-stats-grid {
	display: grid; grid-template-columns: repeat(3, 1fr); gap: 16rpx;
	.micro-item { text-align: center; background: #F8FAF9; padding: 20rpx; border-radius: 16rpx;
		.mv { font-size: 24rpx; font-weight: 800; color: #191C1C; display: block; }
		.ml { font-size: 18rpx; color: #9AA49D; font-weight: 700; }
	}
}

.match-tags { display: flex; flex-wrap: wrap; gap: 16rpx; margin-bottom: 20rpx;
	.m-tag { background: #E6F1F0; color: #006A63; padding: 8rpx 24rpx; border-radius: 12rpx; font-size: 24rpx; font-weight: 700; }
}

.simple-tags { display: flex; gap: 16rpx; margin-bottom: 24rpx;
	.s-tag { font-size: 22rpx; font-weight: 800; padding: 6rpx 16rpx; border-radius: 8rpx;
		&.green { background: #E6F1F0; color: #006A63; }
		&.red { background: #FFF1F0; color: #BA1A1A; }
	}
}

.ai-warning-section {
	margin-top: 32rpx; padding-top: 32rpx; border-top: 1rpx solid #F2F4F3;
	.warning-header { display: flex; align-items: center; gap: 12rpx; margin-bottom: 20rpx; 
		.warning-title { font-size: 28rpx; font-weight: 800; color: #006A63; }
	}
	.warning-list { display: flex; flex-direction: column; gap: 16rpx; }
	.warning-item { display: flex; justify-content: space-between; align-items: center;
		.warning-left { display: flex; align-items: center; gap: 12rpx;
			.warning-indicator { width: 12rpx; height: 12rpx; border-radius: 50%; 
				&.red { background: #BA1A1A; } &.yellow { background: #E6A23C; } &.green { background: #67C23A; }
			}
			.warning-member { font-size: 26rpx; color: #3F4A3C; font-weight: 700; }
		}
		.warning-reason { font-size: 24rpx; 
			&.red-text { color: #BA1A1A; font-weight: bold; }
			&.yellow-text { color: #E6A23C; }
			&.green-text { color: #67C23A; }
		}
	}
}

.ing-list {
	.ing-item { display: flex; justify-content: space-between; padding: 24rpx 0; border-bottom: 1rpx solid #F2F4F3;
		.ing-info { display: flex; align-items: center; gap: 12rpx; .ing-name { font-size: 28rpx; color: #191C1C; font-weight: 700; } .ing-method { font-size: 24rpx; color: #9AA49D; } }
		.ing-weight { font-size: 28rpx; color: #191C1C; font-weight: 800; }
	}
}

.step-timeline {
	.step-node { display: flex; gap: 24rpx; margin-bottom: 40rpx;
		.step-num { width: 48rpx; height: 48rpx; background: #006A63; color: #FFF; border-radius: 16rpx; display: flex; align-items: center; justify-content: center; font-size: 24rpx; font-weight: 800; flex-shrink: 0; }
		.step-content { flex: 1; .step-desc { font-size: 30rpx; color: #3F4A3C; line-height: 1.6; font-weight: 600; display: block; } 
			.step-timer { display: flex; align-items: center; gap: 8rpx; margin-top: 12rpx; font-size: 24rpx; color: #006A63; font-weight: 700; }
		}
	}
}

/* 【新增】评价卡片 */
.reviews-card {
	.review-list {
		display: flex; flex-direction: column; gap: 40rpx;
		.review-item {
			border-bottom: 1rpx solid #F2F4F3; padding-bottom: 30rpx;
			&:last-child { border: none; padding-bottom: 0; }
			.review-header { display: flex; align-items: center; gap: 20rpx; margin-bottom: 16rpx;
				.user-avatar { width: 64rpx; height: 64rpx; background: #E6F1F0; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-weight: 800; color: #006A63; }
				.user-meta { .nickname { font-size: 26rpx; font-weight: 700; color: #191C1C; } }
			}
			.review-content { font-size: 28rpx; color: #3F4A3C; line-height: 1.6; display: block; margin-bottom: 20rpx; }
		}
	}
}

.fixed-footer {
	position: fixed; bottom: 0; left: 0; right: 0; padding: 40rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
	background: rgba(248, 250, 249, 0.8); backdrop-filter: blur(15px); z-index: 100;
	.footer-inner { display: flex; gap: 24rpx; }
	.log-btn { flex: 1; height: 100rpx; border-radius: 50rpx; background: #FFF; border: 2rpx solid #E1E3E2; display: flex; align-items: center; justify-content: center; gap: 10rpx; font-weight: 800; color: #006A63; }
	.cook-btn { flex: 2; height: 100rpx; border-radius: 50rpx; background: #006A63; display: flex; align-items: center; justify-content: center; gap: 12rpx; color: #FFF; font-weight: 800; box-shadow: 0 8rpx 24rpx rgba(0,106,99,0.3); }
}

/* 【新增】评价弹窗 */
.review-panel {
	padding: 40rpx;
	.panel-title { font-size: 36rpx; font-weight: 800; color: #191C1C; text-align: center; display: block; margin-bottom: 40rpx; }
	.form-item {
		margin-bottom: 40rpx;
		.label { font-size: 30rpx; font-weight: 700; color: #3F4A3C; margin-bottom: 20rpx; display: block; }
	}
}
</style>