<template>
  <div class="ingredient-page-container">
    <!-- 1. 顶部搜索区域：更加紧凑和现代 -->
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="queryParams" ref="queryFormRef" class="search-form">
        <el-form-item label="食材名称" prop="keyword">
          <el-input 
            v-model="queryParams.keyword" 
            placeholder="输入名称搜索..." 
            clearable 
            @keyup.enter="handleQuery"
            :prefix-icon="Search"
          />
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="queryParams.category" placeholder="全部分类" clearable style="width: 160px">
            <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item class="search-btns">
          <el-button type="primary" :icon="Search" @click="handleQuery">查询</el-button>
          <el-button :icon="Refresh" @click="handleResetQuery">重置</el-button>
          <el-button type="success" :icon="Plus" @click="handleAdd">新增食材</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 2. 列表区域：修复高度塌陷，确保分页可见 -->
    <el-card shadow="never" class="table-card">
      <div class="table-content-wrapper">
        <el-table 
          v-loading="loading" 
          :data="tableData" 
          border 
          stripe
          height="100%"
          highlight-current-row
          style="width: 100%"
        >
          <el-table-column prop="id" label="ID" width="70" align="center" show-overflow-tooltip />
          <el-table-column prop="name" label="食材名称" min-width="140">
            <template #default="{row}">
              <span class="ingredient-name">{{ row.name }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="category" label="分类" width="100" align="center">
            <template #default="{row}">
              <el-tag effect="light" round size="small">{{ row.category }}</el-tag>
            </template>
          </el-table-column>
          
          <!-- 营养成分多级表头 -->
          <el-table-column label="营养成分 (每100g计)" align="center">
            <el-table-column prop="energyKcal" label="能量(kcal)" width="95" align="right" />
            <el-table-column prop="proteinG" label="蛋白质(g)" width="85" align="right" />
            <el-table-column prop="fatG" label="脂肪(g)" width="85" align="right" />
            <el-table-column prop="carbsG" label="碳水(g)" width="85" align="right" />
          </el-table-column>

          <el-table-column prop="giValue" label="GI值" width="80" align="center">
            <template #default="{row}">
              <span :class="getGiClass(row.giValue)">{{ row.giValue || '-' }}</span>
            </template>
          </el-table-column>
          
          <el-table-column label="风险标签" min-width="180">
            <template #default="scope">
              <div class="tag-cell">
                <el-tag 
                  v-for="tag in parseTags(scope.row.allergenTags)" 
                  :key="tag" 
                  size="small" 
                  type="danger" 
                  effect="dark"
                  class="inner-tag"
                >{{ tag }}</el-tag>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="scope">
              <el-button link type="primary" @click="handleEdit(scope.row)">编辑</el-button>
              <el-divider direction="vertical" />
              <el-button link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>

          <template #empty>
            <el-empty description="未找到相关食材数据" />
          </template>
        </el-table>
      </div>

      <!-- 底部固定分页区域 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.pageNo"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[15, 30, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 3. 新增/编辑对话框：板块化设计 -->
    <el-dialog 
      :title="dialogTitle" 
      v-model="dialogVisible" 
      width="680px" 
      top="8vh"
      class="custom-dialog"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="dialog-section-title">基础资料</div>
        <el-row :gutter="20">
          <el-col :span="14">
            <el-form-item label="食材全称" prop="name">
              <el-input v-model="form.name" placeholder="请输入食材名称" />
            </el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="所属分类" prop="category">
              <el-select v-model="form.category" filterable allow-create style="width: 100%">
                <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <div class="dialog-section-title">核心营养成分 (每100克)</div>
        <div class="nutrition-grid">
          <el-row :gutter="15">
            <el-col :span="6">
              <el-form-item label="能量(kcal)" prop="energyKcal">
                <el-input-number v-model="form.energyKcal" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="蛋白质(g)" prop="proteinG">
                <el-input-number v-model="form.proteinG" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="脂肪(g)" prop="fatG">
                <el-input-number v-model="form.fatG" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="碳水(g)" prop="carbsG">
                <el-input-number v-model="form.carbsG" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="15" style="margin-top: 10px;">
            <el-col :span="6">
              <el-form-item label="钠(mg)" prop="sodiumMg">
                <el-input-number v-model="form.sodiumMg" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="GI值" prop="giValue">
                <el-input-number v-model="form.giValue" :precision="0" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="嘌呤(mg)" prop="purineMg">
                <el-input-number v-model="form.purineMg" :precision="1" :controls="false" style="width: 100%" />
              </el-form-item>
            </el-col>
          </el-row>
        </div>

        <div class="dialog-section-title">安全与特膳标签</div>
        <el-form-item label="过敏原提醒" prop="allergenTags">
          <el-select v-model="form.allergenTags" multiple filterable allow-create placeholder="请选择或输入过敏原" style="width: 100%">
            <el-option label="花生" value="PEANUT" /><el-option label="海鲜" value="SEAFOOD" />
            <el-option label="大豆" value="SOY" /><el-option label="麸质" value="GLUTEN" />
            <el-option label="乳糖" value="LACTOSE" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="submitLoading" class="submit-btn" @click="submitForm">确 定 保 存</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="Ingredient">
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox, FormInstance } from 'element-plus';
import { Search, Refresh, Plus } from '@element-plus/icons-vue';
import {
  getIngredientPage,
  getIngredientCategories,
  addIngredient,
  updateIngredient,
  deleteIngredient,
  Ingredient
} from '@/api/ingredient';
import { useTable } from '@/hooks/useTable';

// --- 数据查询逻辑 ---
const queryFormRef = ref<FormInstance>();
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
} = useTable<Ingredient>(getIngredientPage, {
  keyword: undefined,
  category: undefined,
  pageSize: 15
});

const categoryOptions = ref<string[]>([]);
const getCategories = async () => {
  try {
    const res: any = await getIngredientCategories();
    if (res) categoryOptions.value = res;
  } catch (error) {
    console.error('获取分类失败', error);
  }
};

const handleResetQuery = () => {
  resetQuery(queryFormRef);
};

// --- 对话框逻辑 ---
const dialogVisible = ref(false);
const dialogTitle = ref('新增食材');
const submitLoading = ref(false);
const formRef = ref<FormInstance>();
const form = reactive<Ingredient>({
  name: '',
  category: '',
  energyKcal: 0,
  proteinG: 0,
  fatG: 0,
  carbsG: 0,
  sodiumMg: 0,
  purineMg: 0,
  giValue: 0,
  allergenTags: [],
  religiousTags: [],
  substituteTags: []
});

const rules = {
  name: [{ required: true, message: '请输入食材名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择或输入分类', trigger: 'change' }],
  energyKcal: [{ required: true, message: '必填', trigger: 'blur' }],
  proteinG: [{ required: true, message: '必填', trigger: 'blur' }],
  fatG: [{ required: true, message: '必填', trigger: 'blur' }],
  carbsG: [{ required: true, message: '必填', trigger: 'blur' }],
  sodiumMg: [{ required: true, message: '必填', trigger: 'blur' }]
};

const handleAdd = () => {
  dialogTitle.value = '新增食材资料';
  dialogVisible.value = true;
  Object.assign(form, {
    id: undefined, name: '', category: '', energyKcal: 0, proteinG: 0, fatG: 0, carbsG: 0,
    sodiumMg: 0, purineMg: 0, giValue: 0, allergenTags: [], religiousTags: [], substituteTags: []
  });
};

const handleEdit = (row: Ingredient) => {
  dialogTitle.value = '修改食材资料';
  dialogVisible.value = true;
  Object.assign(form, {
    ...row,
    allergenTags: parseTags(row.allergenTags),
    religiousTags: parseTags(row.religiousTags),
    substituteTags: parseTags(row.substituteTags)
  });
};

const submitForm = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        if (form.id) {
          await updateIngredient(form);
          ElMessage.success('更新成功');
        } else {
          await addIngredient(form);
          ElMessage.success('录入成功');
        }
        dialogVisible.value = false;
        getList();
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

const handleDelete = (row: Ingredient) => {
  ElMessageBox.confirm(`确定要从库中彻底移除 "${row.name}" 吗？`, '安全警告', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    await deleteIngredient(row.id as number);
    ElMessage.success('已删除');
    getList();
  }).catch(() => {});
};

const resetForm = () => {
  formRef.value?.resetFields();
};

// --- 工具函数 ---
const parseTags = (tagsStr: any) => {
  if (!tagsStr) return [];
  if (Array.isArray(tagsStr)) return tagsStr;
  try { return JSON.parse(tagsStr); } catch (e) { return [tagsStr]; }
};

const getGiClass = (val: number | undefined) => {
  if (!val) return '';
  if (val >= 70) return 'gi-high';
  if (val <= 55) return 'gi-low';
  return 'gi-mid';
};

onMounted(() => {
  getList();
  getCategories();
});
</script>

<style scoped lang="scss">
/* 布局核心：固定高度防溢出 */
.ingredient-page-container {
  height: calc(100vh - 100px); /* 100px 是 layout 的 header + padding */
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: hidden;
}

.search-card {
  flex-shrink: 0;
  :deep(.el-card__body) { padding: 18px 20px 2px; }
}

.table-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; /* 极其重要：强制 flex 子项不撑开 */
  
  :deep(.el-card__body) {
    flex: 1;
    display: flex;
    flex-direction: column;
    min-height: 0;
    padding: 0;
  }
}

.table-content-wrapper {
  flex: 1;
  min-height: 0;
}

.pagination-container {
  padding: 12px 20px;
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid #f0f2f5;
  background-color: #fff;
}

/* 视觉美化样式 */
.ingredient-name {
  font-weight: 600;
  color: #303133;
}

.tag-cell {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.gi-high { color: #f56c6c; font-weight: bold; }
.gi-low { color: #67c23a; font-weight: bold; }
.gi-mid { color: #e6a23c; font-weight: bold; }

/* 弹窗内部样式 */
.dialog-section-title {
  font-size: 14px;
  font-weight: bold;
  color: #606266;
  margin: 20px 0 12px;
  padding-left: 8px;
  border-left: 3px solid #409eff;
  &:first-child { margin-top: 0; }
}

.nutrition-grid {
  background-color: #f8f9fb;
  padding: 16px;
  border-radius: 8px;
  margin-bottom: 10px;
  :deep(.el-form-item) { margin-bottom: 0; }
}

.submit-btn {
  padding: 12px 28px;
  font-weight: bold;
}
</style>