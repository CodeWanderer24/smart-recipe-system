<!-- src/views/review/index.vue -->
<template>
  <div class="review-container">
    <!-- 搜索区域 -->
    <el-card shadow="never" class="search-box">
      <el-form :inline="true" :model="queryParams" ref="queryFormRef">
        <el-form-item label="食谱名称" prop="recipeName">
          <el-input v-model="queryParams.recipeName" placeholder="请输入食谱名称进行筛选" clearable />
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
        <el-table-column prop="id" label="评论ID" width="120" align="center" show-overflow-tooltip />
        <el-table-column prop="recipeName" label="食谱名称" min-width="150" />
        <el-table-column prop="userNickname" label="用户昵称" width="120" />
        <el-table-column label="评分" width="160" align="center">
          <template #default="scope">
            <el-rate v-model="scope.row.rating" disabled />
          </template>
        </el-table-column>
        <el-table-column label="评论内容" min-width="200">
          <template #default="scope">
            <div class="content-text" :title="scope.row.content">{{ scope.row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column label="评论配图" width="180" align="center">
          <template #default="scope">
            <div v-if="scope.row.imgUrls && scope.row.imgUrls.length > 0" class="image-list">
              <el-image
                v-for="(image, index) in scope.row.imgUrls.slice(0, 3)"
                :key="index"
                :src="image"
                fit="cover"
                style="width: 40px; height: 40px; margin-right: 5px; cursor: pointer; border-radius: 4px;"
                :preview-src-list="scope.row.imgUrls"
                :initial-index="index"
                preview-teleported
              >
                <template #error>
                  <div style="display: flex; justify-content: center; align-items: center; width: 100%; height: 100%; background: #f5f7fa; color: #909399;">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <span v-if="scope.row.imgUrls.length > 3" class="image-count">+{{ scope.row.imgUrls.length - 3 }}</span>
            </div>
            <span v-else style="color: #999;">无配图</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评论时间" width="180" align="center" />
        <el-table-column label="操作" width="160" fixed="right" align="center">
          <template #default="scope">
            <el-button type="success" size="small" @click="handleApprove(scope.row)">通过</el-button>
            <el-button type="danger" size="small" @click="handleReject(scope.row)">驳回</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无待审核评论" />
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

<script setup lang="ts" name="Review">
import { ref, onMounted } from 'vue';
import { ElMessage, ElMessageBox, FormInstance } from 'element-plus';
import { Picture } from '@element-plus/icons-vue';
import { getReviewAuditPage, updateReviewStatus, Review } from '@/api/review';
import { useTable } from '@/hooks/useTable';

const queryFormRef = ref<FormInstance>();

// 使用 useTable Hook，并默认查询 auditStatus=0（待审核）的数据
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
} = useTable<Review>(getReviewAuditPage, {
  recipeName: undefined,
  auditStatus: 0,
});

/** 重置操作（带表单重置） */
const handleResetQuery = () => {
  resetQuery(queryFormRef);
};

/** 通过审核 */
const handleApprove = (row: Review) => {
  ElMessageBox.confirm(`确认通过评论ID: ${row.id} 的审核吗？`, '操作确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'success'
  }).then(async () => {
    try {
      await updateReviewStatus(row.id as number, 1);
      ElMessage.success('审核通过');
      getList();
    } catch (error) {
      console.error(error);
    }
  }).catch(() => {});
};

/** 驳回审核 */
const handleReject = (row: Review) => {
  ElMessageBox.confirm(`确认驳回评论ID: ${row.id} 的审核吗？`, '操作确认', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await updateReviewStatus(row.id as number, 2);
      ElMessage.success('审核驳回');
      getList();
    } catch (error) {
      console.error(error);
    }
  }).catch(() => {});
};

onMounted(() => {
  getList();
})
</script>

<style scoped>
.review-container {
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
.content-text {
  line-height: 1.4;
  max-height: 40px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.image-list {
  display: flex;
  align-items: center;
}
.image-count {
  font-size: 12px;
  color: #909399;
  margin-left: 5px;
}
</style>
