import { ref, reactive } from 'vue';

// 通用分页查询参数接口
interface QueryParams {
  pageNo: number;
  pageSize: number;
  [key: string]: any;
}

/**
 * 表格通用逻辑 Hook
 * @param apiFn - API 请求函数，接收查询参数并返回分页数据
 * @param initialParams - 初始查询参数（可选）
 */
export function useTable<T = any>(
  apiFn: (params: QueryParams) => Promise<any>,
  initialParams: Partial<QueryParams> = {}
) {
  // 查询参数
  const queryParams = reactive<QueryParams>({
    pageNo: 1,
    pageSize: 10,
    ...initialParams
  });

  // 表格数据和状态
  const loading = ref(false);
  const tableData = ref<T[]>([]);
  const total = ref(0);

  /**
   * 获取列表数据
   */
  const getList = async () => {
    loading.value = true;
    try {
      const res = await apiFn(queryParams);
      if (res) {
        tableData.value = res.records || [];
        total.value = typeof res.total === 'string' ? parseInt(res.total, 10) : (res.total || 0);
      }
    } catch (error) {
      console.error('获取列表数据失败', error);
    } finally {
      loading.value = false;
    }
  };

  /**
   * 搜索操作
   */
  const handleQuery = () => {
    queryParams.pageNo = 1;
    getList();
  };

  /**
   * 重置操作
   */
  const resetQuery = (formRef?: any) => {
    if (formRef && formRef.value) {
      formRef.value.resetFields();
    }
    queryParams.pageNo = 1;
    getList();
  };

  /**
   * 分页大小改变
   */
  const handleSizeChange = (val: number) => {
    queryParams.pageSize = val;
    getList();
  };

  /**
   * 当前页改变
   */
  const handleCurrentChange = (val: number) => {
    queryParams.pageNo = val;
    getList();
  };

  return {
    queryParams,
    loading,
    tableData,
    total,
    getList,
    handleQuery,
    resetQuery,
    handleSizeChange,
    handleCurrentChange
  };
}