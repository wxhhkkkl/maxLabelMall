<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
withDefaults(defineProps<{ href?: string | null; label?: string; loginLabel?: string; requireLogin?: boolean; ariaLabel?: string }>(), { label: '下载', loginLabel: '注册 / 登录后下载', requireLogin: true })
const emit = defineEmits<{ loginRequested: [] }>()
const user = useUserStore()
const route = useRoute()
const router = useRouter()
function login() {
  emit('loginRequested')
  void router.push({ path: route.path, hash: route.hash, query: { ...route.query, login: '1', redirect: route.fullPath } })
}
</script>
<template>
  <a v-if="(!requireLogin || user.isLogin) && href" :href="href" target="_blank" rel="noopener noreferrer" :aria-label="ariaLabel">{{ label }} <span aria-hidden="true">↓</span></a>
  <button v-else-if="requireLogin && !user.isLogin" type="button" @click="login">{{ loginLabel }}</button>
  <span v-else aria-disabled="true">暂无下载</span>
</template>
