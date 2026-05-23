<template>
  <el-dialog :title="dialogTitle" v-model="visible" width="800px" @close="resetForm" top="5vh">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
      <!-- 基础信息区 -->
      <div class="section-title">基础信息</div>
      <el-row>
        <el-col :span="12">
          <el-form-item label="食谱名称" prop="recipeName">
            <el-input v-model="form.recipeName" placeholder="请输入食谱名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="菜系" prop="cuisineType">
            <el-input v-model="form.cuisineType" placeholder="请输入菜系（如: SICHUAN）" />
          </el-form-item>
        </el-col>
      </el-row>
      
      <el-row>
        <el-col :span="12">
          <el-form-item label="烹饪难度" prop="difficulty">
            <el-select v-model="form.difficulty" placeholder="选择难度" style="width: 100%">
              <el-option label="简单" :value="1" />
              <el-option label="中等" :value="2" />
              <el-option label="困难" :value="3" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="辣度(0-3)" prop="spicinessLevel">
            <el-input-number v-model="form.spicinessLevel" :min="0" :max="3" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row>
        <el-col :span="8">
          <el-form-item label="甜度(1-5)" prop="sweetnessLevel">
            <el-slider v-model="form.sweetnessLevel" :min="1" :max="5" :marks="{1:'极淡',3:'适中',5:'重甜'}" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="咸度(1-5)" prop="saltinessLevel">
            <el-slider v-model="form.saltinessLevel" :min="1" :max="5" :marks="{1:'清淡',3:'适中',5:'重口'}" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="特殊厨具" prop="reqAppliance">
            <el-select v-model="form.reqAppliance" placeholder="选择所需厨具" clearable style="width: 100%">
              <el-option label="无特殊要求" :value="null" />
              <!-- ✅ 这里改为动态加载 applianceList -->
              <el-option
                v-for="item in applianceList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row>
        <el-col :span="12">
          <el-form-item label="总耗时(分)" prop="prepTimeMin">
            <el-input-number v-model="form.prepTimeMin" :min="0" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
             <el-radio-group v-model="form.status">
              <el-radio :label="1">上架</el-radio>
               <el-radio :label="0">下架</el-radio>
             </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="封面图" prop="coverUrl">
        <el-upload
          class="avatar-uploader"
          action="#"
          :show-file-list="false"
          :http-request="handleUpload"
        >
          <img v-if="form.coverUrl" :src="form.coverUrl" class="avatar" />
          <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
        </el-upload>
      </el-form-item>
      


      <el-divider />

      <!-- 食材配置区 -->
      <div class="section-title">
        食材配置
        <el-button type="primary" size="small" @click="showIngredientSelector">添加食材</el-button>
      </div>
      
      <el-table :data="form.ingredientList" border size="small" style="width: 100%; margin-top: 10px;">
        <el-table-column prop="ingredientName" label="食材名称" min-width="120" />
        <el-table-column label="用量描述" width="120">
          <template #default="scope">
            <el-input v-model="scope.row.quantityStr" placeholder="如: 1勺" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="净重(g)" width="100">
          <template #default="scope">
            <el-input-number v-model="scope.row.amountG" :min="0" :precision="2" size="small" style="width: 100%" :controls="false" />
          </template>
        </el-table-column>
        <el-table-column label="处理要求" width="120">
          <template #default="scope">
            <el-input v-model="scope.row.processMethod" placeholder="如: 切块" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="允许平替" width="80" align="center">
          <template #default="scope">
            <el-switch v-model="scope.row.isSubstitutable" :active-value="1" :inactive-value="0" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center">
          <template #default="scope">
            <el-button link type="danger" @click="removeIngredient(scope.$index)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-form>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitForm">确定并保存</el-button>
      </span>
    </template>

    <!-- 内嵌一个简单的食材搜索选择器弹窗 -->
    <el-dialog title="选择食材" v-model="selectorVisible" width="500px" append-to-body>
      <div style="display: flex; margin-bottom: 15px;">
        <el-input v-model="searchKeyword" placeholder="输入食材名称并搜索" @keyup.enter="handleSearch" />
        <el-button type="primary" style="margin-left: 10px;" @click="handleSearch" :loading="searchLoading">搜索</el-button>
      </div>
      <el-table :data="searchList" border size="small" height="300" v-loading="searchLoading">
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column label="操作" width="80" align="center">
          <template #default="scope">
            <el-button 
              type="primary" 
              link 
              @click="selectIngredient(scope.row)" 
              :disabled="isSelected(scope.row.id)"
            >
              {{ isSelected(scope.row.id) ? '已添加' : '选择' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, FormInstance } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import { saveRecipe, updateRecipe, RecipeForm } from '@/api/recipe';
import { searchIngredients } from '@/api/ingredient';
import { uploadFile } from '@/api/common';
// ✅ 新增：导入厨具 API
import { getApplianceList } from '@/api/appliance';

const emit = defineEmits(['success']);

const visible = ref(false);
const dialogTitle = ref('新增食谱');
const submitLoading = ref(false);
const formRef = ref<FormInstance>();

// ✅ 新增：厨具列表
const applianceList = ref<{ id: number; name: string }[]>([]);

const form = reactive<RecipeForm>({
  recipeName: '',
  cuisineType: '',
  difficulty: 1,
  spicinessLevel: 0,
  sweetnessLevel: 3,
  saltinessLevel: 3,
  reqAppliance: null, // ✅ 默认值改为 null
  prepTimeMin: 0,
  status: 1,
  coverUrl: '',
  cookingSteps: [],
  ingredientList: []
});

const rules = {
  recipeName: [{ required: true, message: '请输入食谱名称', trigger: 'blur' }],
  cuisineType: [{ required: true, message: '请输入菜系', trigger: 'blur' }],
};

// ✅ 新增：在组件挂载时获取厨具列表
onMounted(() => {
  loadApplianceList();
});

const loadApplianceList = async () => {
  try {
    const res: any = await getApplianceList();
    applianceList.value = res || [];
  } catch (error) {
    console.error("获取厨具列表失败", error);
  }
};

// 暴露 open 方法给父组件
const open = (row?: any) => {
  visible.value = true;
  if (row) {
    dialogTitle.value = '修改食谱';
    // 拷贝并格式化回显数据
    Object.assign(form, {
      id: row.id,
      recipeName: row.recipeName,
      cuisineType: row.cuisineType,
      difficulty: row.difficulty,
      spicinessLevel: row.spicinessLevel ?? 0,
      sweetnessLevel: row.sweetnessLevel ?? 3,
      saltinessLevel: row.saltinessLevel ?? 3,
      reqAppliance: row.reqAppliance || null, // ✅ 空值处理
      prepTimeMin: row.prepTimeMin,
      status: row.status,
      coverUrl: row.coverUrl,
      cookingSteps: row.cookingSteps || [],
      ingredientList: row.ingredientList ? row.ingredientList.map((item: any) => ({
          ingredientId: item.ingredientId,
          ingredientName: item.ingredientName,
          quantityStr: item.quantityStr,
          amountG: item.amountG,
          processMethod: item.processMethod,
          isSubstitutable: item.isSubstitutable !== undefined ? item.isSubstitutable : 1
        })) : []
    });
  } else {
    dialogTitle.value = '新增食谱';
    Object.assign(form, {
      id: undefined,
      recipeName: '',
      cuisineType: '',
      difficulty: 1,
      spicinessLevel: 0,
      sweetnessLevel: 3,
      saltinessLevel: 3,
      reqAppliance: null, // ✅ 默认值改为 null
      prepTimeMin: 0,
      status: 1,
      coverUrl: '',
      cookingSteps: [],
      ingredientList: []
    });
  }
};

const resetForm = () => {
  formRef.value?.resetFields();
};

const handleUpload = async (options: any) => {
  try {
    const res: any = await uploadFile(options.file);
    form.coverUrl = res;
    ElMessage.success('图片上传成功');
  } catch (error) {
    ElMessage.error('图片上传失败');
  }
};

const submitForm = async () => {
  if (!formRef.value) return;
  await formRef.value.validate(async (valid) => {
    if (valid) {
      if (!form.ingredientList || form.ingredientList.length === 0) {
        ElMessage.warning('请至少添加一种食材');
        return;
      }
      
      // 简单校验下重量
      const invalidItem = form.ingredientList.find(i => !i.amountG || i.amountG <= 0);
      if (invalidItem) {
        ElMessage.warning(`请配置食材 "${invalidItem.ingredientName}" 的重量(必须大于0)`);
        return;
      }

      submitLoading.value = true;
      try {
        // ✅ 核心修复：准备提交的数据，将空字符串转为 null
        const submitData = { ...form };
        if (submitData.reqAppliance === '' || submitData.reqAppliance === undefined) {
          submitData.reqAppliance = null;
        }

        if (form.id) {
          await updateRecipe(submitData);
          ElMessage.success('修改食谱成功，并在后台重新计算了营养值');
        } else {
          await saveRecipe(submitData);
          ElMessage.success('新增食谱成功');
        }
        visible.value = false;
        emit('success');
      } catch (error) {
        console.error(error);
      } finally {
        submitLoading.value = false;
      }
    }
  });
};

// 食材选择逻辑
const selectorVisible = ref(false);
const searchKeyword = ref('');
const searchLoading = ref(false);
const searchList = ref<any[]>([]);

const showIngredientSelector = () => {
  searchKeyword.value = '';
  searchList.value = [];
  selectorVisible.value = true;
};

const handleSearch = async () => {
  if (!searchKeyword.value.trim()) {
    ElMessage.warning('请输入搜索关键字');
    return;
  }
  searchLoading.value = true;
  try {
    const res: any = await searchIngredients(searchKeyword.value);
    if (res) {
      searchList.value = res;
    }
  } catch (error) {
    console.error(error);
  } finally {
    searchLoading.value = false;
  }
};

const isSelected = (id: number) => {
  return form.ingredientList?.some(item => item.ingredientId === id);
};

const selectIngredient = (row: any) => {
  if (!form.ingredientList) form.ingredientList = [];
  form.ingredientList.push({
    ingredientId: row.id,
    ingredientName: row.name,
    amountG: 100,
    processMethod: '',
    isSubstitutable: 1
  });
  ElMessage.success(`添加 "${row.name}" 成功`);
};

const removeIngredient = (index: number) => {
  form.ingredientList?.splice(index, 1);
};

defineExpose({
  open
});
</script>

<style scoped>
.section-title {
  font-size: 15px;
  font-weight: bold;
  margin-bottom: 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.avatar-uploader {
  width: 178px;
  height: 178px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
}

.avatar-uploader:hover {
  border-color: #409EFF;
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  line-height: 178px;
  text-align: center;
}

.avatar {
  width: 178px;
  height: 178px;
  display: block;
}
</style>