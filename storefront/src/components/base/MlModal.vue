<script setup lang="ts">
/**
 * C1 模态弹层。含 head / body / foot 三段；关闭按钮在右上角。
 *
 * ⚠️ 默认**不**响应遮罩点击与 Esc —— 只有点右上角 × 或弹层里的取消/关闭按钮
 * 才关闭（所有者 2026-12-15 要求：误点旁边不能把已填内容丢掉）。
 * `closeOnMask` 仍保留，供确实需要点遮罩关闭的弹层显式开启。
 */
const props = withDefaults(
  defineProps<{ open: boolean; title?: string; closeOnMask?: boolean }>(),
  { title: '', closeOnMask: false },
)
const emit = defineEmits<{ close: [] }>()

function onMaskClick() {
  if (props.closeOnMask) emit('close')
}
</script>

<template>
  <div v-if="open" class="ml-modal-mask" role="dialog" aria-modal="true" @click.self="onMaskClick">
    <div class="ml-modal">
      <div class="ml-modal-head">{{ title }}</div>
      <button class="ml-modal-close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      <div class="ml-modal-body"><slot /></div>
      <div class="ml-modal-foot"><slot name="foot" /></div>
    </div>
  </div>
</template>
