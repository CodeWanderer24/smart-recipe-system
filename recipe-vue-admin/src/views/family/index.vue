<template>
  <div class="family-container">
    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-box">
      <el-form :inline="true" :model="queryParams" ref="queryFormRef">
        <el-form-item label="家庭名称" prop="familyName">
          <el-input v-model="queryParams.familyName" placeholder="请输入家庭名称" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="handleResetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 列表区域 -->
    <el-card shadow="never" class="table-box">
      <el-table v-loading="loading" :data="tableData" border style="width: 100%">
        <el-table-column prop="id" label="家庭ID" width="120" align="center" show-overflow-tooltip />
        <el-table-column prop="familyName" label="家庭名称" min-width="150" />
        <el-table-column prop="creatorNickname" label="创建者" width="130" />
        <el-table-column label="厨房设施" min-width="200">
          <template #default="scope">
            <template v-if="parseArray(scope.row.kitchenAppliances).length > 0">
              <el-tag
                v-for="item in parseArray(scope.row.kitchenAppliances)"
                :key="item"
                size="small"
                :type="getDictItem(KITCHEN_APPLIANCE, item).type"
                style="margin-right: 4px; margin-bottom: 4px;"
              >{{ getDictItem(KITCHEN_APPLIANCE, item).label }}</el-tag>
            </template>
            <span v-else style="color: #999;">无特殊厨具</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" align="center" />
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="scope">
            <el-button link type="primary" @click="handleViewDetail(scope.row)">成员详情</el-button>
            <el-button link type="warning" @click="handleViewRestrictions(scope.row)">饮食红线</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无家庭数据" />
        </template>
      </el-table>

      <!-- 分页 -->
      <div class="pagination">
        <el-pagination
          v-model:current-page="queryParams.pageNo"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 家庭详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="家庭详情"
      direction="rtl"
      size="75%"
      @close="currentDetail = null"
    >
      <div v-loading="drawerLoading">
        <template v-if="currentDetail">
          <!-- 基础信息 -->
          <el-descriptions title="基础信息" :column="2" border size="small" style="margin-bottom: 24px;">
            <el-descriptions-item label="家庭ID">{{ currentDetail.id }}</el-descriptions-item>
            <el-descriptions-item label="家庭名称">{{ currentDetail.familyName }}</el-descriptions-item>
            <el-descriptions-item label="创建者">{{ currentDetail.creatorNickname }}</el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ currentDetail.createTime }}</el-descriptions-item>
            <el-descriptions-item label="厨房设施" :span="2">
              <template v-if="parseArray(currentDetail.kitchenAppliances).length > 0">
                <el-tag
                  v-for="item in parseArray(currentDetail.kitchenAppliances)"
                  :key="item"
                  size="small"
                  :type="getDictItem(KITCHEN_APPLIANCE, item).type"
                  style="margin-right: 6px;"
                >{{ getDictItem(KITCHEN_APPLIANCE, item).label }}</el-tag>
              </template>
              <span v-else style="color: #999;">无特殊厨具</span>
            </el-descriptions-item>
          </el-descriptions>

          <!-- 成员列表 -->
          <div class="section-title">家庭成员列表（共 {{ currentDetail.members?.length || 0 }} 人）</div>
          <el-table :data="currentDetail.members" border size="small" style="width: 100%">
            <el-table-column prop="roleName" label="称呼" width="90" />
            <el-table-column label="性别" width="70" align="center">
              <template #default="scope">
                <el-tag :type="scope.row.gender === 1 ? 'primary' : 'danger'" size="small">
                  {{ scope.row.gender === 1 ? '男' : '女' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="birthDate" label="出生日期" width="120" align="center" />
            <el-table-column prop="height" label="身高(cm)" width="95" align="center" />
            <el-table-column prop="weight" label="体重(kg)" width="95" align="center" />
            <el-table-column label="活动强度" width="100" align="center">
              <template #default="scope">
                <el-tag :type="getDictItem(ACTIVITY_LEVEL, scope.row.activityLevel).type" size="small">
                  {{ getDictItem(ACTIVITY_LEVEL, scope.row.activityLevel).label }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="特殊阶段" width="110" align="center">
              <template #default="scope">
                <el-tag :type="getDictItem(SPECIAL_STAGE, scope.row.specialStage).type" size="small">
                  {{ getDictItem(SPECIAL_STAGE, scope.row.specialStage).label }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" align="center" fixed="right">
              <template #default="scope">
                <el-button link type="primary" size="small" @click="handleViewProfile(scope.row)">查看画像</el-button>
                <el-button link type="success" size="small" @click="handleEditProfile(scope.row)">编辑</el-button>
                <el-button link type="danger" size="small" @click="handleDeleteMember(scope.row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </template>
      </div>
    </el-drawer>

    <!-- 饮食红线弹窗 -->
    <el-dialog title="家庭全局饮食红线分析" v-model="restrictionsVisible" width="600px">
      <div v-loading="restrictionsLoading">
        <template v-if="currentRestrictions">
          <el-alert
            :title="`已分析 ${currentRestrictions.analyzedMemberCount} 名家庭成员，以下为各项约束的并集（红线）`"
            type="info"
            :closable="false"
            style="margin-bottom: 20px;"
          />
          <el-descriptions :column="1" border>
            <el-descriptions-item label="🚫 全局过敏原（绝对禁忌）">
              <template v-if="parseArray(currentRestrictions.globalAllergens).length > 0">
                <el-tag
                  v-for="tag in parseArray(currentRestrictions.globalAllergens)"
                  :key="tag"
                  type="danger"
                  size="small"
                  style="margin-right: 6px; margin-bottom: 4px;"
                >{{ tag }}</el-tag>
              </template>
              <span v-else style="color: #67c23a;">✅ 无共同过敏原</span>
            </el-descriptions-item>
            <el-descriptions-item label="⚠️ 全局挑食清单（建议避开）">
              <template v-if="parseArray(currentRestrictions.globalPickyEatingList).length > 0">
                <el-tag
                  v-for="tag in parseArray(currentRestrictions.globalPickyEatingList)"
                  :key="tag"
                  type="warning"
                  size="small"
                  style="margin-right: 6px; margin-bottom: 4px;"
                >{{ tag }}</el-tag>
              </template>
              <span v-else style="color: #67c23a;">✅ 无挑食限制</span>
            </el-descriptions-item>
            <el-descriptions-item label="🏥 全局慢性病约束">
              <template v-if="parseArray(currentRestrictions.globalChronicDiseases).length > 0">
                <el-tag
                  v-for="tag in parseArray(currentRestrictions.globalChronicDiseases)"
                  :key="tag"
                  :type="getDictItem(CHRONIC_DISEASE, tag).type"
                  size="small"
                  style="margin-right: 6px; margin-bottom: 4px;"
                >{{ getDictItem(CHRONIC_DISEASE, tag).label }}</el-tag>
              </template>
              <span v-else style="color: #67c23a;">✅ 无慢性病约束</span>
            </el-descriptions-item>
          </el-descriptions>
        </template>
      </div>
      <template #footer>
        <el-button @click="restrictionsVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 成员画像弹窗 -->
    <el-dialog
      :title="`成员画像 - ${currentProfile?.roleName || ''}`"
      v-model="profileVisible"
      width="700px"
      top="5vh"
    >
      <div v-loading="profileLoading">
        <template v-if="currentProfile">
          <el-tabs v-model="profileTab">
            <!-- Tab 1: 基础生理信息 -->
            <el-tab-pane label="基础生理" name="basic">
              <el-descriptions :column="2" border size="small">
                <el-descriptions-item label="称呼">{{ currentProfile.roleName }}</el-descriptions-item>
                <el-descriptions-item label="性别">
                  <el-tag :type="currentProfile.gender === 1 ? 'primary' : 'danger'" size="small">
                    {{ currentProfile.gender === 1 ? '男' : '女' }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="出生日期">{{ currentProfile.birthDate }}</el-descriptions-item>
                <el-descriptions-item label="活动强度">
                  <el-tag :type="getDictItem(ACTIVITY_LEVEL, currentProfile.activityLevel).type" size="small">
                    {{ getDictItem(ACTIVITY_LEVEL, currentProfile.activityLevel).label }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="身高">{{ currentProfile.height }} cm</el-descriptions-item>
                <el-descriptions-item label="体重">{{ currentProfile.weight }} kg</el-descriptions-item>
                <el-descriptions-item label="特殊生理阶段" :span="2">
                  <el-tag :type="getDictItem(SPECIAL_STAGE, currentProfile.specialStage).type" size="small">
                    {{ getDictItem(SPECIAL_STAGE, currentProfile.specialStage).label }}
                  </el-tag>
                </el-descriptions-item>
              </el-descriptions>
            </el-tab-pane>

            <!-- Tab 2: 健康画像 -->
            <el-tab-pane label="健康画像" name="health">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item label="健康目标">
                  <el-tag
                    v-for="g in parseArray(currentProfile.healthGoals)"
                    :key="g"
                    :type="getDictItem(HEALTH_GOAL, g).type"
                    size="small"
                    style="margin-right: 6px; margin-bottom: 4px;"
                  >{{ getDictItem(HEALTH_GOAL, g).label }}</el-tag>
                  <span v-if="!parseArray(currentProfile.healthGoals).length" style="color: #999;">未设置</span>
                </el-descriptions-item>
                <el-descriptions-item label="慢性病史">
                  <el-tag
                    v-for="d in parseArray(currentProfile.chronicDiseases)"
                    :key="d"
                    :type="getDictItem(CHRONIC_DISEASE, d).type"
                    size="small"
                    style="margin-right: 6px; margin-bottom: 4px;"
                  >{{ getDictItem(CHRONIC_DISEASE, d).label }}</el-tag>
                  <span v-if="!parseArray(currentProfile.chronicDiseases).length" style="color: #67c23a;">✅ 无</span>
                </el-descriptions-item>
                <el-descriptions-item label="过敏原">
                  <el-tag
                    v-for="a in parseArray(currentProfile.allergens)"
                    :key="a"
                    type="warning"
                    size="small"
                    style="margin-right: 6px; margin-bottom: 4px;"
                  >{{ a }}</el-tag>
                  <span v-if="!parseArray(currentProfile.allergens).length" style="color: #67c23a;">✅ 无</span>
                </el-descriptions-item>
                <el-descriptions-item label="宗教/饮食">{{ currentProfile.religiousDiet || 'NONE（无限制）' }}</el-descriptions-item>
              </el-descriptions>

              <div style="margin-top: 16px;">
                <div class="slider-label">辣度偏好（0不辣 ~ 3重辣）</div>
                <el-slider :model-value="currentProfile.spicinessLevel" :min="0" :max="3" disabled :marks="{0:'不辣',1:'微辣',2:'中辣',3:'重辣'}" />
              </div>
              <div style="margin-top: 24px;">
                <div class="slider-label">酸甜度（1极淡 ~ 5重甜）</div>
                <el-slider :model-value="currentProfile.sweetnessLevel" :min="1" :max="5" disabled :marks="{1:'极淡',3:'适中',5:'重甜'}" />
              </div>
              <div style="margin-top: 24px; margin-bottom: 16px;">
                <div class="slider-label">咸淡度（1清淡 ~ 5重口）</div>
                <el-slider :model-value="currentProfile.saltinessLevel" :min="1" :max="5" disabled :marks="{1:'清淡',3:'适中',5:'重口'}" />
              </div>
            </el-tab-pane>

            <!-- Tab 3: 饮食偏好 -->
            <el-tab-pane label="饮食偏好" name="preference">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item label="菜系偏好">
                  <el-tag
                    v-for="c in parseArray(currentProfile.cuisinePrefs)"
                    :key="c"
                    :type="getDictItem(CUISINE_PREFERENCE, c).type"
                    size="small"
                    style="margin-right: 6px; margin-bottom: 4px;"
                  >{{ getDictItem(CUISINE_PREFERENCE, c).label }}</el-tag>
                  <span v-if="!parseArray(currentProfile.cuisinePrefs).length" style="color: #999;">未设置</span>
                </el-descriptions-item>
                <el-descriptions-item label="挑食清单（忌口）">
                  <el-tag
                    v-for="p in parseArray(currentProfile.pickyEatingList)"
                    :key="p"
                    type="info"
                    size="small"
                    style="margin-right: 6px; margin-bottom: 4px;"
                  >{{ p }}</el-tag>
                  <span v-if="!parseArray(currentProfile.pickyEatingList).length" style="color: #67c23a;">✅ 无忌口</span>
                </el-descriptions-item>
              </el-descriptions>

              <div v-if="currentProfile.latestFbg || currentProfile.latestSbp || currentProfile.latestDbp" style="margin-top: 16px;">
                <div class="section-title-sm">近期体检指标</div>
                <el-descriptions :column="3" border size="small">
                  <el-descriptions-item label="空腹血糖">
                    <span :class="currentProfile.latestFbg && currentProfile.latestFbg > 6.1 ? 'warn-text' : ''">
                      {{ currentProfile.latestFbg ? `${currentProfile.latestFbg} mmol/L` : '未录入' }}
                    </span>
                  </el-descriptions-item>
                  <el-descriptions-item label="收缩压（高压）">
                    <span :class="currentProfile.latestSbp && currentProfile.latestSbp > 140 ? 'warn-text' : ''">
                      {{ currentProfile.latestSbp ? `${currentProfile.latestSbp} mmHg` : '未录入' }}
                    </span>
                  </el-descriptions-item>
                  <el-descriptions-item label="舒张压（低压）">
                    <span :class="currentProfile.latestDbp && currentProfile.latestDbp > 90 ? 'warn-text' : ''">
                      {{ currentProfile.latestDbp ? `${currentProfile.latestDbp} mmHg` : '未录入' }}
                    </span>
                  </el-descriptions-item>
                </el-descriptions>
              </div>
              <el-empty v-else description="该成员未录入近期体检指标" :image-size="60" style="margin-top: 16px;" />
            </el-tab-pane>
          </el-tabs>
        </template>
      </div>
      <template #footer>
        <el-button @click="profileVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 成员编辑弹窗 -->
    <el-dialog title="编辑成员信息" v-model="editVisible" width="600px">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="称呼" prop="roleName">
              <el-input v-model="editForm.roleName" placeholder="请输入成员称呼" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="editForm.gender">
                <el-radio :label="1">男</el-radio>
                <el-radio :label="0">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="出生日期" prop="birthDate">
              <el-date-picker
                v-model="editForm.birthDate"
                type="date"
                placeholder="选择出生日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="活动强度" prop="activityLevel">
              <el-select v-model="editForm.activityLevel" placeholder="选择活动强度" style="width: 100%">
                <el-option label="极轻（久坐）" :value="1" />
                <el-option label="轻度" :value="2" />
                <el-option label="中度" :value="3" />
                <el-option label="重度（体力）" :value="4" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="身高(cm)" prop="height">
              <el-input-number v-model="editForm.height" :min="50" :max="250" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="体重(kg)" prop="weight">
              <el-input-number v-model="editForm.weight" :min="20" :max="300" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="特殊阶段" prop="specialStage">
              <el-select v-model="editForm.specialStage" placeholder="选择特殊阶段" style="width: 100%">
                <el-option label="无" :value="0" />
                <el-option label="孕期" :value="1" />
                <el-option label="哺乳期" :value="2" />
                <el-option label="青少年发育期" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="过敏原">
          <el-input v-model="editForm.allergensStr" placeholder="多个用逗号分隔（如：虾，芒果）" />
        </el-form-item>
        <el-form-item label="挑食清单">
          <el-input v-model="editForm.pickyEatingListStr" placeholder="多个用逗号分隔" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editLoading" @click="handleSubmitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="Family">
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox, FormInstance } from 'element-plus';
import {
  getFamilyPage,
  getFamilyDetail,
  getFamilyGlobalRestrictions,
  FamilyVO,
  FamilyDetailVO,
  FamilyGlobalRestrictionVO
} from '@/api/family';
import { getMemberProfile, MemberProfileVO, saveOrUpdateMember, deleteMember } from '@/api/member';
import { useTable } from '@/hooks/useTable';
import { KITCHEN_APPLIANCE, ACTIVITY_LEVEL, SPECIAL_STAGE, HEALTH_GOAL, CHRONIC_DISEASE, CUISINE_PREFERENCE, getDictItem } from '@/utils/dicts';

// ============================
// 查询参数与列表
// ============================
const queryFormRef = ref<FormInstance>();

// 使用 useTable Hook
const {
  queryParams,
  loading,
  tableData,
  total,
  getList,
  handleQuery,
  resetQuery,
  handleSizeChange,
  handleCurrentChange
} = useTable<FamilyVO>(getFamilyPage, {
  familyName: undefined
});

/** 重置操作（带表单重置） */
const handleResetQuery = () => {
  resetQuery(queryFormRef);
};

// ============================
// 家庭详情抽屉
// ============================
const drawerVisible = ref(false);
const drawerLoading = ref(false);
const currentDetail = ref<FamilyDetailVO | null>(null);

const handleViewDetail = async (row: FamilyVO) => {
  drawerVisible.value = true;
  drawerLoading.value = true;
  try {
    const res: any = await getFamilyDetail(row.id);
    if (res) {
      currentDetail.value = res;
    }
  } catch (error) {
    console.error('获取家庭详情失败', error);
  } finally {
    drawerLoading.value = false;
  }
};

// ============================
// 饮食红线弹窗
// ============================
const restrictionsVisible = ref(false);
const restrictionsLoading = ref(false);
const currentRestrictions = ref<FamilyGlobalRestrictionVO | null>(null);

const handleViewRestrictions = async (row: FamilyVO) => {
  restrictionsVisible.value = true;
  restrictionsLoading.value = true;
  try {
    const res: any = await getFamilyGlobalRestrictions(row.id);
    if (res) {
      currentRestrictions.value = res;
    }
  } catch (error) {
    console.error('获取饮食红线失败', error);
  } finally {
    restrictionsLoading.value = false;
  }
};

// ============================
// 成员画像弹窗
// ============================
const profileVisible = ref(false);
const profileLoading = ref(false);
const profileTab = ref('basic');
const currentProfile = ref<MemberProfileVO | null>(null);

const handleViewProfile = async (member: any) => {
  profileVisible.value = true;
  profileLoading.value = true;
  profileTab.value = 'basic';
  try {
    const res: any = await getMemberProfile(member.id);
    if (res) {
      currentProfile.value = res;
    }
  } catch (error) {
    console.error('获取成员画像失败', error);
    ElMessage.error('该成员画像数据暂不存在');
    profileVisible.value = false;
  } finally {
    profileLoading.value = false;
  }
};

// ============================
// 成员编辑弹窗
// ============================
const editVisible = ref(false);
const editLoading = ref(false);
const editFormRef = ref<FormInstance>();
const currentEditMember = ref<any>(null);

const editForm = ref({
  id: 0,
  familyId: 0,
  roleName: '',
  gender: 1,
  birthDate: '',
  height: 170,
  weight: 60,
  activityLevel: 2,
  specialStage: 0,
  allergensStr: '',
  pickyEatingListStr: ''
});

const editRules = {
  roleName: [{ required: true, message: '请输入成员称呼', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  birthDate: [{ required: true, message: '请选择出生日期', trigger: 'change' }],
  height: [{ required: true, message: '请输入身高', trigger: 'blur' }],
  weight: [{ required: true, message: '请输入体重', trigger: 'blur' }]
};

const handleEditProfile = (member: any) => {
  currentEditMember.value = member;
  editForm.value = {
    id: member.id,
    familyId: member.familyId,
    roleName: member.roleName || '',
    gender: member.gender ?? 1,
    birthDate: member.birthDate || '',
    height: member.height || 170,
    weight: member.weight || 60,
    activityLevel: member.activityLevel ?? 2,
    specialStage: member.specialStage ?? 0,
    allergensStr: parseArray(member.allergens).join(','),
    pickyEatingListStr: parseArray(member.pickyEatingList).join(',')
  };
  editVisible.value = true;
};

const handleSubmitEdit = async () => {
  if (!editFormRef.value) return;
  try {
    await editFormRef.value.validate();
  } catch (e) {
    return;
  }

  editLoading.value = true;
  try {
    const data = {
      id: editForm.value.id,
      familyId: editForm.value.familyId,
      roleName: editForm.value.roleName,
      gender: editForm.value.gender,
      birthDate: editForm.value.birthDate,
      height: editForm.value.height,
      weight: editForm.value.weight,
      activityLevel: editForm.value.activityLevel,
      specialStage: editForm.value.specialStage,
      allergens: editForm.value.allergensStr.split(',').map(s => s.trim()).filter(Boolean),
      pickyEatingList: editForm.value.pickyEatingListStr.split(',').map(s => s.trim()).filter(Boolean),
      healthGoals: [],
      chronicDiseases: [],
      religiousDiet: '',
      cuisinePrefs: [],
      spicinessLevel: 0,
      sweetnessLevel: 3,
      saltinessLevel: 3
    };
    await saveOrUpdateMember(data);
    ElMessage.success('成员信息保存成功');
    editVisible.value = false;
    if (currentDetail.value) {
      const res: any = await getFamilyDetail(currentDetail.value.id);
      if (res) {
        currentDetail.value = res;
      }
    }
  } catch (error) {
    console.error('保存成员信息失败', error);
    ElMessage.error('保存失败，请重试');
  } finally {
    editLoading.value = false;
  }
};

// ============================
// 成员删除
// ============================
const handleDeleteMember = async (member: any) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除成员"${member.roleName}"吗？删除后不可恢复。`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    );
    try {
      await deleteMember(member.id);
      ElMessage.success('删除成功');
      if (currentDetail.value) {
        const res: any = await getFamilyDetail(currentDetail.value.id);
        if (res) {
          currentDetail.value = res;
        }
      }
    } catch (error) {
      console.error('删除成员失败', error);
      ElMessage.error('删除失败，请重试');
    }
  } catch {
    // 用户取消
  }
};

// 解析数组数据的通用方法
const parseArray = (data: any) => {
  if (!data) return [];
  if (Array.isArray(data)) return data;
  try {
    return JSON.parse(data);
  } catch (e) {
    return [data];
  }
};



onMounted(() => {
  getList();
});
</script>

<style scoped>
.family-container {
  padding: 20px;
}
.search-box {
  margin-bottom: 20px;
}
.table-box {
  min-height: calc(100vh - 200px);
  display: flex;
  flex-direction: column;
}
.el-table {
  flex: 1;
  overflow: auto;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  min-height: 40px;
}
.section-title {
  font-size: 15px;
  font-weight: bold;
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.section-title-sm {
  font-size: 13px;
  font-weight: bold;
  color: #606266;
  margin-bottom: 10px;
}
.slider-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 20px;
}
.warn-text {
  color: #e6a23c;
  font-weight: bold;
}
</style>
