<script setup lang="ts" generic="T extends Record<string, unknown>">
import { ref, watch, onMounted, type Ref } from 'vue'
import type { PageData } from '@/utils/request'

export interface Column<T> {
  label: string
  prop?: keyof T & string
  width?: number | string
  minWidth?: number | string
  slot?: string
  align?: 'left' | 'center' | 'right'
}

const props = withDefaults(defineProps<{
  columns: Column<T>[]
  api: (page: number, size: number) => Promise<PageData<T>>
  showPagination?: boolean
  pageSize?: number
}>(), {
  showPagination: true,
  pageSize: 10,
})

const data = ref<T[]>([]) as Ref<T[]>
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(props.pageSize)
const total = ref(0)

async function fetch() {
  loading.value = true
  try {
    const res = await props.api(currentPage.value, pageSize.value)
    data.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function onPageChange(page: number) {
  currentPage.value = page
  fetch()
}

function onSizeChange(size: number) {
  pageSize.value = size
  currentPage.value = 1
  fetch()
}

function refresh() {
  fetch()
}

defineExpose({ refresh })

onMounted(() => fetch())
</script>

<template>
  <div class="hify-table">
    <el-table
      :data="data"
      v-loading="loading"
      border
      stripe
      :empty-text="''"
      highlight-current-row
    >
      <template v-for="col in columns" :key="col.prop ?? col.slot">
        <el-table-column
          :label="col.label"
          :prop="col.prop"
          :width="col.width"
          :min-width="col.minWidth"
          :align="col.align ?? 'left'"
        >
          <template v-if="col.slot && $slots[col.slot]" #default="scope">
            <slot :name="col.slot" :row="scope.row" :$index="scope.$index" />
          </template>
        </el-table-column>
      </template>

      <template #empty>
        <el-empty description="暂无数据" :image-size="80" />
      </template>
    </el-table>

    <el-pagination
      v-if="showPagination && total > 0"
      :current-page="currentPage"
      :page-size="pageSize"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      background
      @current-change="onPageChange"
      @size-change="onSizeChange"
    />
  </div>
</template>

<style scoped>
.hify-table {
  width: 100%;
}
.el-pagination {
  margin-top: var(--space-md);
  justify-content: flex-end;
}
</style>
