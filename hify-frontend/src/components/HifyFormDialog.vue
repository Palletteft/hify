<script setup lang="ts">
import { ref, watch, type FormRules } from 'vue'

const props = withDefaults(defineProps<{
  title: string
  width?: number | string
  rules?: FormRules
}>(), {
  width: 520,
})

const visible = defineModel<boolean>({ default: false })
const emit = defineEmits<{
  submit: [formData: Record<string, unknown>, done: () => void]
}>()

const formRef = ref()
const formData = ref<Record<string, unknown>>({})
const submitting = ref(false)
const isEdit = ref(false)

watch(visible, (v) => {
  if (!v) {
    formRef.value?.resetFields()
    formData.value = {}
    isEdit.value = false
  }
})

function open(data?: Record<string, unknown>) {
  if (data) {
    formData.value = { ...data }
    isEdit.value = true
  } else {
    formData.value = {}
    isEdit.value = false
  }
  visible.value = true
}

function handleClose() {
  visible.value = false
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  emit('submit', { ...formData.value }, () => {
    submitting.value = false
    visible.value = false
  })
}

defineExpose({ open })
</script>

<template>
  <el-dialog
    :model-value="visible"
    :title="title"
    :width="width"
    :close-on-click-modal="false"
    destroy-on-close
    @update:model-value="visible = $event"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="rules"
      label-position="top"
    >
      <slot :form="formData" :is-edit="isEdit" />
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存' : '创建' }}
      </el-button>
    </template>
  </el-dialog>
</template>
