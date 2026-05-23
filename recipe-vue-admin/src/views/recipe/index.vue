<template>
  <div class="recipe-container">
    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-box">
      <el-form :inline="true" :model="queryParams" ref="queryFormRef">
        <el-form-item label="食谱名称" prop="keyword">
          <el-input v-model="queryParams.keyword" placeholder="请输入菜名关键字" clearable />
        </el-form-item>
        <el-form-item label="菜系" prop="cuisineType">
          <el-select v-model="queryParams.cuisineType" placeholder="请选择菜系" clearable>
            <el-option v-for="item in cuisineOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="handleResetQuery">重置</el-button>
          <el-button type="success" @click="handleAdd">新增食谱</el-button>
          <el-button @click="advancedSearchVisible = !advancedSearchVisible">
            {{ advancedSearchVisible ? '收起' : '展开' }}高级搜索
          </el-button>
        </el-form-item>
      </el-form>
      
      <!-- 高级搜索选项 -->
      <div v-if="advancedSearchVisible" class="advanced-search">
        <el-form :inline="true" :model="queryParams">
          <el-form-item label="难度" prop="difficulty">
            <el-select v-model="queryParams.difficulty" placeholder="请选择难度" clearable>
              <el-option label="简单" :value="1" />
              <el-option label="中等" :value="2" />
              <el-option label="困难" :value="3" />
            </el-select>
          </el-form-item>
          <el-form-item label="热量区间" prop="minKcal">
            <el-input-number v-model="queryParams.minKcal" :min="0" placeholder="最低热量" style="width: 100px" />
            <span style="margin: 0 10px;">-</span>
            <el-input-number v-model="queryParams.maxKcal" :min="0" placeholder="最高热量" style="width: 100px" />
          </el-form-item>
          <el-form-item label="高GI" prop="isHighGi">
            <el-switch v-model="queryParams.isHighGi" :active-value="1" :inactive-value="0" />
          </el-form-item>
          <el-form-item label="高钠" prop="isHighSodium">
            <el-switch v-model="queryParams.isHighSodium" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-form>
      </div>
    </el-card>

    <!-- 列表区域 -->
    <el-card shadow="never" class="table-box">
      <el-table v-loading="loading" :data="tableData" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column label="封面" width="100" align="center">
          <template #default="scope">
            <el-image 
              v-if="scope.row.coverUrl"
              style="width: 50px; height: 50px; border-radius: 4px;" 
              :src="getFullImageUrl(scope.row.coverUrl)" 
              fit="cover">
              <template #error>
                <div style="display: flex; justify-content: center; align-items: center; width: 100%; height: 100%; background: #f5f7fa; color: #909399;">
                  <el-icon><Picture /></el-icon>
                </div>
              </template>
            </el-image>
            <span v-else>暂无</span>
          </template>
        </el-table-column>
        <el-table-column prop="recipeName" label="食谱名称" min-width="150" />
        <el-table-column prop="cuisineType" label="菜系" width="120" align="center">
          <template #default="scope">
            <el-tag :type="getDictItem(CUISINE_TYPE, scope.row.cuisineType).type" size="small">
              {{ getDictItem(CUISINE_TYPE, scope.row.cuisineType).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="100" align="center">
          <template #default="scope">
            <el-tag :type="getDictItem(DIFFICULTY_LEVEL, scope.row.difficulty).type" size="small">
              {{ getDictItem(DIFFICULTY_LEVEL, scope.row.difficulty).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="prepTimeMin" label="烹饪时间(分)" width="120" align="center" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="scope">
            <el-switch
              v-model="scope.row.status"
              :active-value="1"
              :inactive-value="0"
              active-text="上架"
              inactive-text="下架"
              inline-prompt
              @change="handleStatusChange(scope.row)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right" align="center">
          <template #default="scope">
            <el-button link type="primary" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button link type="success" @click="handleView(scope.row)">详情</el-button>
            <el-button link type="danger" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无食谱数据" />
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

    <!-- 新增/编辑对话框组件 -->
    <RecipeFormDialog ref="formDialogRef" @success="getList" />

    <!-- 详情查看弹窗 -->
    <el-dialog title="食谱详情" v-model="detailVisible" width="800px">
      <div v-loading="detailLoading" v-if="currentDetail">
        <el-descriptions title="基础信息" :column="2" border>
          <el-descriptions-item label="食谱名称">{{ currentDetail.recipeName }}</el-descriptions-item>
          <el-descriptions-item label="菜系">{{ currentDetail.cuisineType }}</el-descriptions-item>
          <el-descriptions-item label="难度">{{ currentDetail.difficulty === 1 ? '简单' : (currentDetail.difficulty === 2 ? '中等' : '困难') }}</el-descriptions-item>
          <el-descriptions-item label="辣度">{{ currentDetail.spicinessLevel }}</el-descriptions-item>
          <el-descriptions-item label="准备时间">{{ currentDetail.prepTimeMin }} 分钟</el-descriptions-item>
          <el-descriptions-item label="状态">{{ currentDetail.status === 1 ? '已上架' : '已下架' }}</el-descriptions-item>
        </el-descriptions>

        <h3 style="margin-top: 20px; font-size: 16px; font-weight: bold;">营养面板（自动计算）</h3>
        <el-descriptions :column="4" border size="small">
          <el-descriptions-item label="总热量">{{ currentDetail.totalKcal || currentDetail.totalEnergyKcal || 0 }} kcal</el-descriptions-item>
          <el-descriptions-item label="总蛋白">{{ currentDetail.totalProteinG }} g</el-descriptions-item>
          <el-descriptions-item label="总脂肪">{{ currentDetail.totalFatG }} g</el-descriptions-item>
          <el-descriptions-item label="总碳水">{{ currentDetail.totalCarbsG }} g</el-descriptions-item>
          <el-descriptions-item label="总钠量">{{ currentDetail.totalSodiumMg }} mg</el-descriptions-item>
          <el-descriptions-item label="高GI标记">
            <el-tag :type="currentDetail.isHighGi === 1 ? 'danger' : 'success'" size="small">
              {{ currentDetail.isHighGi === 1 ? '高GI' : '正常' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="高钠标记">
            <el-tag :type="currentDetail.isHighSodium === 1 ? 'danger' : 'success'" size="small">
              {{ currentDetail.isHighSodium === 1 ? '高钠' : '正常' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <h3 style="margin-top: 20px; font-size: 16px; font-weight: bold;">所需食材</h3>
        <el-table :data="currentDetail.ingredientList" border size="small" style="width: 100%">
          <el-table-column prop="ingredientName" label="食材名称" />
          <el-table-column prop="amountG" label="重量(g)" width="100" />
          <el-table-column prop="processMethod" label="处理方式" />
          <el-table-column prop="isSubstitutable" label="允许平替" width="100">
            <template #default="scope">
              {{ scope.row.isSubstitutable === 1 ? '是' : '否' }}
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 20px;">
          <strong>烹饪步骤: </strong>
          <div v-for="step in currentDetail.cookingSteps" :key="step.step" style="margin-top: 10px; color: #666; line-height: 1.6;">
            步骤 {{ step.step }}: {{ step.desc }} (耗时: {{ step.timer_sec || 0 }}秒)
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts" name="Recipe">
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox, FormInstance } from 'element-plus';
import { Picture } from '@element-plus/icons-vue';
import {
  getRecipeQueryPage,
  getRecipeDetail,
  getCuisineTypes,
  deleteRecipe,
  updateRecipeStatus
} from '@/api/recipe';
import RecipeFormDialog from './components/RecipeFormDialog.vue';
import { useMinioUrl } from '@/hooks/useMinioUrl';
import { useTable } from '@/hooks/useTable';
import { CUISINE_TYPE, DIFFICULTY_LEVEL, getDictItem } from '@/utils/dicts';

const { getFullImageUrl } = useMinioUrl();

const queryFormRef = ref<FormInstance>();
const advancedSearchVisible = ref(false);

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
} = useTable<any>(getRecipeQueryPage, {
  keyword: undefined,
  cuisineType: undefined,
  difficulty: undefined,
  minKcal: undefined,
  maxKcal: undefined,
  isHighGi: undefined,
  isHighSodium: undefined
});

const cuisineOptions = ref<string[]>([]);

const formDialogRef = ref<InstanceType<typeof RecipeFormDialog>>();

// 详情查看
const detailVisible = ref(false);
const detailLoading = ref(false);
const currentDetail = ref<any>(null);

const getCuisines = async () => {
  try {
    const res: any = await getCuisineTypes();
    if (res) {
      cuisineOptions.value = res;
    }
  } catch (error) {
    console.error('获取菜系失败', error);
  }
};

/** 重置操作（带表单重置） */
const handleResetQuery = () => {
  resetQuery(queryFormRef);
};

const handleAdd = () => {
  formDialogRef.value?.open();
};

const handleEdit = async (row: any) => {
  // 先获取完整详情以填充编辑表单（尤其是关联的食材）
  try {
    const res: any = await getRecipeDetail(row.id);
    if (res) {
      formDialogRef.value?.open(res);
    }
  } catch (error) {
    console.error(error);
  }
};

const handleView = async (row: any) => {
  detailVisible.value = true;
  detailLoading.value = true;
  try {
    const res: any = await getRecipeDetail(row.id);
    if (res) {
      currentDetail.value = res;
    }
  } catch (error) {
    console.error(error);
  } finally {
    detailLoading.value = false;
  }
};

const handleDelete = (row: any) => {
  ElMessageBox.confirm(`确认删除名为"${row.recipeName}"的食谱吗？包含其食材关联都会一并删除！`, '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deleteRecipe(row.id as number);
      ElMessage.success('删除成功');
      getList();
    } catch (error) {
      console.error(error);
    }
  }).catch(() => {});
};

const handleStatusChange = async (row: any) => {
  try {
    await updateRecipeStatus(row.id, row.status);
    ElMessage.success(row.status === 1 ? '已成功上架' : '已成功下架');
  } catch (error) {
    row.status = row.status === 1 ? 0 : 1;
    console.error(error);
  }
};

onMounted(() => {
  getList();
  getCuisines();
});
</script>


<style scoped>
/* 1. 最外层容器：精确计算高度，防止出现外层滚动条 */
.ingredient-container {
  /* 100vh(屏幕高度) - 60px(顶部导航栏) - 40px(layout的上下padding) = 100px */
  height: calc(100vh - 100px); 
  display: flex;
  flex-direction: column;
}

/* 2. 搜索区域：固定自身高度，不允许压缩 */
.search-box {
  margin-bottom: 20px;
  flex-shrink: 0; 
}

/* 3. 卡片外壳：占据剩余所有空间 */
.table-box {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; /* 极其关键：打破Flex弹性盒默认的无限撑开行为 */
}

/* 4. 卡片内体：继续传递 Flex 布局 */
.table-box :deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; 
  padding: 15px; /* 适度调整卡片内边距，让视图更紧凑 */
}

/* 5. 表格：霸占中间部分，溢出时自动出现内部滚动条 */
.el-table {
  flex: 1;
}

/* 6. 分页栏：固定在底部，不允许压缩 */
.pagination {
  margin-top: 15px;
  flex-shrink: 0; 
  display: flex;
  justify-content: flex-end;
}
</style>