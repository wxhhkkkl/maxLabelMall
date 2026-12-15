<script setup lang="ts">
import { ref } from 'vue'
import MlModal from '@/components/base/MlModal.vue'
import ProductLabelPreview from './ProductLabelPreview.vue'
defineProps<{ staticPreview?: boolean }>()
const enlarged = ref(false)
</script>
<template>
  <div class="software-preview">
    <div class="preview-workspace" aria-hidden="true">
      <img src="/assets/software/editor-preview.webp" alt="" width="2019" height="1236">
      <div class="preview-paper"><ProductLabelPreview canvas /></div>
    </div>
    <button v-if="!staticPreview" class="preview-enlarge" type="button" @click="enlarged = true">放大查看标签 ↗</button>
    <Teleport v-if="!staticPreview" to="body"><div class="software-preview-dialog"><MlModal :open="enlarged" title="产品标签细节 · 矢量示意" @close="enlarged = false"><div class="preview-label-detail"><ProductLabelPreview /></div><template #foot><button class="preview-close" type="button" @click="enlarged = false">关闭预览</button></template></MlModal></div></Teleport>
  </div>
</template>
<style scoped>
.software-preview { position: relative; overflow: hidden; background: #eaf1ff; border-radius: 20px; isolation: isolate; }
.preview-workspace { position: absolute; inset: 0; pointer-events: none; user-select: none; }
.preview-workspace > img { width: 100%; height: 100%; object-fit: fill; }
/* 对齐原图的编辑画布边界，覆盖旧的空白标签和蓝色衬底。 */
.preview-paper { position: absolute; left: 16.35%; top: 23.05%; width: 61.35%; height: 73.7%; background: #ffffff; color: #16233f; overflow: hidden; }
.preview-paper :deep(.product-label-preview) { width: 100%; height: 100%; }
.preview-enlarge { position: absolute; right: 12px; bottom: 12px; border: 1px solid #e3e9f4; background: #ffffff; color: #2e7cd6; border-radius: 6px; padding: 8px 12px; font-size: 12px; cursor: pointer; box-shadow: 0 3px 12px rgb(12 33 72 / 8%); }
.preview-enlarge:focus-visible { outline: 3px solid #35a5ff; outline-offset: 3px; }
.software-preview-dialog :deep(.ml-modal) { width: min(860px, calc(100vw - 32px)); max-width: none; }
.software-preview-dialog :deep(.ml-modal-body) { overflow-x: auto; }
.preview-label-detail { min-width: 560px; }.preview-close { border: 0; border-radius: 6px; padding: 10px 20px; background: #2e7cd6; color: #ffffff; cursor: pointer; }
</style>
