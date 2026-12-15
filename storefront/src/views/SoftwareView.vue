<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { listAllSoftware, type SoftwareDetail, type SoftwareVersion } from '@/api/software'
import SoftwareDownload from '@/components/SoftwareDownload.vue'
import { useUserStore } from '@/store/user'
import MembershipPlans from '@/components/software/MembershipPlans.vue'
import { detectDownloadSystem, formatSoftwareReleaseDate, maxLabelCompatibility, matchSoftwarePackage, packageKey, type DownloadSystem } from '@/utils/softwarePackage'
import CoatingLabel from '@/components/software/CoatingLabel.vue'
import SoftwarePreview from '@/components/software/SoftwarePreview.vue'
import { coatingExamples, softwareApplications, softwareExperiences } from '@/data/softwareIntroduction'

const user = useUserStore()
const software = ref<SoftwareDetail | null>(null)
const loading = ref(true)
const downloadError = ref(false)
const versions = computed(() => software.value?.versions ?? [])
const system = ref<DownloadSystem>({ platform: '', arch: '' })
const manualPackage = ref('')
const pendingDownload = ref('')
const packageMenuOpen = ref(false)
const recommendedPackage = computed(() => matchSoftwarePackage(versions.value, system.value))
const selectedPackage = computed(() => manualPackage.value ? versions.value.find(v => packageKey(v) === manualPackage.value) : recommendedPackage.value)
function choosePackage(version: SoftwareVersion) {
  manualPackage.value = packageKey(version)
  packageMenuOpen.value = false
}
function rememberDownload(version: SoftwareVersion) { pendingDownload.value = packageKey(version) }
async function detectSystem() {
  system.value = detectDownloadSystem(navigator.userAgent)
  const agent = navigator as Navigator & { userAgentData?: { getHighEntropyValues: (hints: string[]) => Promise<{ architecture?: string; bitness?: string; platform?: string }> } }
  try {
    const hints = await agent.userAgentData?.getHighEntropyValues(['architecture', 'bitness', 'platform'])
    if (hints && system.value.platform) {
      if (hints.architecture === 'arm') system.value.arch = 'arm64'
      else if (hints.architecture === 'x86' && hints.bitness) system.value.arch = hints.bitness === '64' ? 'x64' : 'x86'
    }
  } catch { /* 不支持客户端提示时使用已识别的系统信息。 */ }
}
const platformLabel = (value: string) => ({ windows: 'Windows', macos: 'macOS', linux: 'Linux' }[value.toLowerCase()] || value)
const downloadLabel = computed(() => selectedPackage.value
  ? `下载 ${platformLabel(selectedPackage.value.platform)} ${selectedPackage.value.arch}`
  : '选择安装包')
const formatSize = (size: number) => size ? `${(size / 1024 / 1024).toFixed(1)} MB` : ''
async function loadDownloads() {
  loading.value = true
  downloadError.value = false
  try {
    const items = await listAllSoftware()
    software.value = items?.find(item => item.type === 1 && /maxlabel/i.test(item.title)) ?? null
    if (user.isLogin && pendingDownload.value) {
      const requested = versions.value.find(v => packageKey(v) === pendingDownload.value)
      pendingDownload.value = ''
      if (requested?.downloadUrl) window.location.assign(requested.downloadUrl)
    }
  } catch { downloadError.value = true }
  finally { loading.value = false }
}
onMounted(() => { void detectSystem(); void loadDownloads() })
watch(() => user.isLogin, () => { packageMenuOpen.value = false; software.value = null; void loadDownloads() })
const activeBatch = ref(coatingExamples[0]!.batch)
function closePicker(event: FocusEvent) {
  if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null)) {
    packageMenuOpen.value = false
  }
}
</script>

<template>
  <div class="software-page">
    <section id="software-downloads" class="software-hero" aria-labelledby="software-title">
      <div class="software-container launch-hero-layout">
        <div class="launch-hero-copy">
          <span class="launch-status">MaxLabel 现已上线</span>
          <h1 id="software-title"><span>MaxLabel</span>标签设计与打印软件</h1>
          <p class="hero-description">自由排版文字、图片和条码，连接数据库，用一套模板批量打印不同的标签。</p>
          <div class="launch-actions" @keydown.esc="packageMenuOpen = false" @focusout="closePicker">
            <SoftwareDownload
              v-if="selectedPackage"
              class="launch-primary-download"
              :href="selectedPackage.downloadUrl"
              :label="downloadLabel"
              :login-label="downloadLabel"
              @login-requested="rememberDownload(selectedPackage)"
            />
            <button v-else-if="downloadError" class="launch-retry" type="button" @click="loadDownloads">重新加载</button>
            <button v-else class="launch-primary-download" type="button" :disabled="loading || !versions.length"
              :aria-expanded="packageMenuOpen" @click="packageMenuOpen = !packageMenuOpen">
              {{ loading ? '加载安装包…' : versions.length ? '选择安装包' : '暂无可用安装包' }}
            </button>
            <button v-if="versions.length" type="button" class="launch-package-toggle" :aria-expanded="packageMenuOpen"
              aria-controls="launch-package-options" @click="packageMenuOpen = !packageMenuOpen">
              其他安装包
              <svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true"><path d="m3 6 5 5 5-5" fill="none" stroke="currentColor" stroke-width="1.6"/></svg>
            </button>
            <div v-show="packageMenuOpen && versions.length" id="launch-package-options" class="launch-package-options">
              <article v-for="version in versions" :key="packageKey(version)" class="launch-download-package">
                <button type="button" :aria-pressed="selectedPackage && packageKey(selectedPackage) === packageKey(version)" @click="choosePackage(version)">
                  <b>{{ platformLabel(version.platform) }} {{ version.arch }}</b>
                  <span>{{ maxLabelCompatibility(version.platform, version.arch) }}</span>
                  <small>v{{ version.version }} {{ formatSize(version.fileSize) }} {{ formatSoftwareReleaseDate(version.releaseTime) }}</small>
                </button>
                <SoftwareDownload :href="version.downloadUrl" label="下载" login-label="登录下载"
                  :aria-label="`下载 MaxLabel ${version.platform} ${version.arch} ${version.version}`"
                  @login-requested="rememberDownload(version)" />
              </article>
            </div>
          </div>
          <div class="launch-availability" aria-live="polite">
            <p v-if="downloadError" role="alert">安装包加载失败，请重试。</p>
            <template v-else-if="selectedPackage">
              <span class="visually-hidden">{{ manualPackage ? '已选择' : '已匹配当前系统' }}：{{ platformLabel(selectedPackage.platform) }} {{ selectedPackage.arch }}</span>
              <p>v{{ selectedPackage.version }} · {{ maxLabelCompatibility(selectedPackage.platform, selectedPackage.arch) || platformLabel(selectedPackage.platform) }}<template v-if="selectedPackage.fileSize"> · {{ formatSize(selectedPackage.fileSize) }}</template></p>
            </template>
            <p v-else-if="!loading">{{ versions.length ? '请选择适合您系统的安装包' : '暂未获取到 MaxLabel 安装包' }}</p>
            <p v-if="!user.isLogin && versions.length">注册或登录后即可下载</p>
          </div>
          <a class="launch-plan-link" href="#software-plans">查看套餐与功能对比 <span>→</span></a>
        </div>
        <SoftwarePreview class="hero-preview" />
      </div>
    </section>
    <div class="software-container">
      <section class="experience-list" aria-label="软件功能">
          <div
            v-for="item in softwareExperiences"
            :key="item.title"
            class="experience-item"
          >
            <div class="experience-icon">
              <svg
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                stroke-width="1.5"
                stroke-linecap="round"
                stroke-linejoin="round"
                aria-hidden="true"
              ><path :d="item.path" /></svg>
            </div>
            <div><h3>{{ item.title }}</h3><p>{{ item.description }}</p></div>
          </div>
      </section>
      <section id="software-plans" class="software-inline-plans" aria-label="软件套餐与功能对比">
        <MembershipPlans embedded />
      </section>
      <section class="software-applications" aria-labelledby="applications-title">
        <h2 id="applications-title">不同场景的标签设计</h2>
        <div class="application-grid">
          <figure
            v-for="item in softwareApplications"
            :key="item.title"
            class="application-example"
          >
            <img
              :src="item.image"
              :alt="item.alt"
              width="1448"
              height="1086"
              loading="lazy"
            >
            <figcaption><h3>{{ item.title }}</h3><p>{{ item.description }}</p></figcaption>
          </figure>
        </div>
      </section>
      <section class="software-data" aria-labelledby="data-title">
        <div class="data-source">
          <h2 id="data-title">一套模板，批量生成标签</h2>
          <p>选择一行产品数据，查看对应标签上的色号和批次。</p>
          <table>
            <thead><tr><th>产品</th><th>色号</th><th>批次</th></tr></thead>
            <tbody>
              <tr v-for="product in coatingExamples" :key="product.batch"
                :class="{ active: activeBatch === product.batch }" @click="activeBatch = product.batch">
                <td><button type="button" :aria-pressed="activeBatch === product.batch">{{ product.name }}</button></td>
                <td>{{ product.color }}</td><td>{{ product.batch }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="data-labels">
          <CoatingLabel v-for="product in coatingExamples" :key="product.batch"
            :product="product" :class="{ active: activeBatch === product.batch }" />
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped src="@/styles/software-introduction.css"></style>
