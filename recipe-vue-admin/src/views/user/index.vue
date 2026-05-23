<template>
  <div class="user-container">
    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-box">
      <el-form :inline="true" :model="queryParams" ref="queryFormRef">
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="queryParams.nickname" placeholder="请输入昵称（模糊搜索）" clearable />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="queryParams.phone" placeholder="请输入手机号（精确搜索）" clearable />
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
        <el-table-column prop="id" label="用户ID" width="120" align="center" show-overflow-tooltip />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="phone" label="手机号（脱敏）" width="160" align="center" />
        <el-table-column prop="createTime" label="注册时间" width="180" align="center" />
        <el-table-column label="账号状态" width="120" align="center">
          <template #default="scope">
            <el-tag :type="getDictItem(USER_STATUS, scope.row.status).type" size="small">
              {{ getDictItem(USER_STATUS, scope.row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="scope">
            <el-button
              v-if="scope.row.status === 1"
              link type="warning"
              :disabled="scope.row.id === currentUserId"
              @click="handleChangeStatus(scope.row, 0)"
            >封禁</el-button>
            <el-button
              v-else
              link type="success"
              :disabled="scope.row.id === currentUserId"
              @click="handleChangeStatus(scope.row, 1)"
            >解封</el-button>
            <el-button link type="danger" :disabled="scope.row.id === currentUserId" @click="handleResetPassword(scope.row)">重置密码</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无用户数据" />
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
  </div>
</template>

<script setup lang="ts" name="User">
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox, FormInstance } from 'element-plus';
import { getUserPage, changeUserStatus, resetUserPassword, SysUserVO } from '@/api/user';
import { useTable } from '@/hooks/useTable';
import { USER_STATUS, getDictItem } from '@/utils/dicts';
import { useUserStore } from '@/store/modules/user';

const userStore = useUserStore();
const currentUserId = userStore.userInfo?.id;

// 查询参数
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
} = useTable<SysUserVO>(getUserPage, {
  nickname: undefined,
  phone: undefined
});

/** 重置操作（带表单重置） */
const handleResetQuery = () => {
  resetQuery(queryFormRef);
};

/**
 * 封禁/解封操作
 * @param row 当前行数据
 * @param newStatus 目标状态 (0:封禁, 1:解封)
 */
const handleChangeStatus = (row: SysUserVO, newStatus: number) => {
  const action = newStatus === 0 ? '封禁' : '解封';
  ElMessageBox.confirm(`确认${action}用户 "${row.nickname || row.phone}" 吗？${newStatus === 0 ? '封禁后该用户将被强制下线。' : ''}`, '操作确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await changeUserStatus(row.id, newStatus);
      ElMessage.success(`${action}成功`);
      getList();
    } catch (error) {
      console.error(error);
    }
  }).catch(() => {});
};

/**
 * 重置密码操作
 */
const handleResetPassword = (row: SysUserVO) => {
  ElMessageBox.confirm(`确认重置用户 "${row.nickname || row.phone}" 的密码为默认值（123456）吗？重置后该用户将被强制下线。`, '操作确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await resetUserPassword(row.id);
      ElMessage.success('密码重置成功，新密码为 123456');
    } catch (error) {
      console.error(error);
    }
  }).catch(() => {});
};

onMounted(() => {
  getList();
});
</script>

<style scoped>
.user-container {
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
</style>
