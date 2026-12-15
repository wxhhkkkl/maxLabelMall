<script setup lang="ts">
import { ref } from 'vue'
import MlModal from '@/components/base/MlModal.vue'

const screenshot = '/assets/software/maxlabel-editor-1.4.5.png'
const description = 'MaxLabel 编辑器中的水性工业涂料标签、产品追溯二维码和条形码'
defineProps<{ staticPreview?: boolean }>()
const enlarged = ref(false)
</script>
<template>
  <div class="software-preview">
    <img class="preview-workspace" :src="screenshot" :alt="staticPreview ? '' : description" width="1536" height="913">
    <template v-if="!staticPreview">
      <button class="preview-enlarge" type="button" @click="enlarged = true">放大查看界面 ↗</button>
      <Teleport to="body">
        <div class="software-preview-dialog">
          <MlModal :open="enlarged" title="MaxLabel 标签编辑器" @close="enlarged = false">
            <img v-if="enlarged" class="preview-label-detail" :src="screenshot" :alt="description">
            <template #foot>
              <button class="preview-close" type="button" @click="enlarged = false">关闭预览</button>
            </template>
          </MlModal>
        </div>
      </Teleport>
    </template>
  </div>
</template>
<style scoped>
.software-preview { position: relative; overflow: hidden; background: #eaf1ff; border-radius: 20px; isolation: isolate; }
.preview-workspace { display: block; width: 100%; height: 100%; }
.preview-enlarge { position: absolute; right: 12px; bottom: 12px; border: 1px solid #e3e9f4; background: #ffffff; color: #2e7cd6; border-radius: 6px; padding: 8px 12px; font-size: 12px; cursor: pointer; box-shadow: 0 3px 12px rgb(12 33 72 / 8%); }
.preview-enlarge:focus-visible { outline: 3px solid #35a5ff; outline-offset: 3px; }
.software-preview-dialog :deep(.ml-modal) { width: min(1536px, calc(100vw - 32px)); max-width: none; }
.software-preview-dialog :deep(.ml-modal-body) { overflow-x: auto; }
.preview-label-detail { display: block; width: 100%; min-width: 960px; max-width: none; height: auto; }.preview-close { border: 0; border-radius: 6px; padding: 10px 20px; background: #2e7cd6; color: #ffffff; cursor: pointer; }
</style>
