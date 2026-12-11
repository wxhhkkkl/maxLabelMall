<script setup lang="ts">
import QRCode from 'qrcode'
withDefaults(defineProps<{ canvas?: boolean }>(), { canvas: false })
const qr = QRCode.create('MAXLABEL-DEMO|WX-210|RAL7035|TL-001', { errorCorrectionLevel: 'M' })
const qrPath = Array.from(qr.modules.data).flatMap((cell, i) => cell ? [`M${i % qr.modules.size},${Math.floor(i / qr.modules.size)}h1v1h-1z`] : []).join('')
const bars = [2,1,3,1,1,2,2,1,1,3,2,1,4,1,1,2,3,1,2,2,1,1,3,2,2,1,4,1,2,1,1,3,2,1,3,1,1,2,4,1,2,2,1,1,3,1,2,1,3,2,1,1,4,1,2,1,2,3,1,1,3,1,2,2,1,1,4,1,2,1,3,1,1,2,2,1,3,1,2,2,1,1,3,1,4]
let cursor = 0
const barcode = bars.flatMap((width, i) => { const x = cursor; cursor += width; return i % 2 === 0 ? [{ x, width }] : [] })
</script>
<template>
  <svg class="product-label-preview" viewBox="0 0 560 430" role="img" aria-label="水性工业涂料产品标签示例，含规格、色号、批次、日期、净含量、二维码及条码">
    <rect x="1" y="1" width="558" height="428" :rx="canvas ? 0 : 10" fill="#ffffff" :stroke="canvas ? 'none' : '#16233f'" stroke-width="2" />
    <rect x="1" y="1" width="558" height="42" :rx="canvas ? 0 : 9" fill="#16233f" /><path d="M1 29h558v14H1z" fill="#16233f" />
    <text x="20" y="28" font-size="18" font-weight="700" fill="#ffffff" letter-spacing="2">MAXLABEL</text><text x="540" y="27" text-anchor="end" font-size="12" fill="#ffffff">产品标识 · 数据绑定示例</text>
    <text x="22" y="87" font-size="34" font-weight="800" fill="#16233f">水性工业涂料</text>
    <text x="23" y="110" font-size="12" letter-spacing="1.5" fill="#5b6c8f">WATER-BASED INDUSTRIAL COATING</text>
    <rect x="436" y="62" width="100" height="40" rx="5" fill="#eaf1ff" /><text x="486" y="88" text-anchor="middle" font-size="20" font-weight="700" fill="#2e7cd6">WX-210</text>
    <path d="M22 125h516" stroke="#16233f" stroke-width="2" />
    <rect x="22" y="139" width="370" height="142" fill="#ffffff" stroke="#b4c0d8" /><path d="M22 175h370M22 210h370M22 245h370M94 139v142M215 139v142M291 139v142" stroke="#b4c0d8" />
    <g fill="#5b6c8f" font-size="13"><text x="34" y="162">产品型号</text><text x="227" y="162">净含量</text><text x="34" y="198">产品色号</text><text x="227" y="198">包装规格</text><text x="34" y="233">生产批次</text><text x="227" y="233">标签编号</text><text x="34" y="268">生产日期</text><text x="227" y="268">样本版本</text></g>
    <g fill="#16233f" font-size="14" font-weight="600"><text x="106" y="162">WX-210</text><text x="303" y="162">20 kg</text><text x="106" y="198">RAL7035</text><text x="303" y="198">20 kg / 桶</text><text x="106" y="233">TL-001</text><text x="303" y="233">000128</text><text x="106" y="268">2026-12-11</text><text x="303" y="268">DEMO 01</text></g>
    <rect x="411" y="139" width="127" height="142" rx="4" fill="#f5f8ff" /><g :transform="`translate(424 148) scale(${101 / qr.modules.size})`"><path :d="qrPath" fill="#16233f" /></g><text x="475" y="269" text-anchor="middle" font-size="12" fill="#5b6c8f">扫码查看示例数据</text>
    <rect x="22" y="296" width="30" height="25" rx="3" fill="#b4c0d8" stroke="#8a97b5" /><text x="64" y="313" font-size="12" fill="#5b6c8f">色号示意 RAL7035</text><text x="538" y="313" text-anchor="end" font-size="12" fill="#5b6c8f">示例生产单位 / 标签内容演示</text>
    <g :transform="`translate(32 335) scale(${496 / cursor} 1)`"><rect v-for="(bar, i) in barcode" :key="i" :x="bar.x" y="0" :width="bar.width" height="48" fill="#16233f" /></g>
    <text x="280" y="402" text-anchor="middle" font-size="13" font-family="monospace" letter-spacing="3" fill="#16233f">WX210-RAL7035-TL001-000128</text>
    <text x="280" y="419" text-anchor="middle" font-size="9" fill="#5b6c8f">标签内容、色号与条码均用于展示，不作为真实产品标识</text>
  </svg>
</template>
<style scoped>
.product-label-preview { display: block; width: 100%; height: auto; font-family: "Microsoft YaHei", "PingFang SC", sans-serif; text-rendering: geometricPrecision; }
</style>
