<template>
  <el-table
    ref="tableRef"
    :data="records"
    style="width: 100%"
    :header-cell-style="{ background: '#f8f9fc', color: '#606266' }"
  >
    <el-table-column prop="createTime" label="访问时间" width="160" />
    <el-table-column prop="ip" label="访问IP" width="140" />
    <el-table-column prop="locale" label="访客地区" />
    <el-table-column prop="device" label="设备信息">
      <template #default="scope">
        <div class="device-icons">
          <img :src="getBrowserIcon(scope?.row?.browser)" width="20" alt="" />
          <img :src="getOsIcon(scope?.row?.os)" width="20" alt="" />
          <img :src="getDeviceIcon(scope?.row?.device)" width="20" alt="" />
          <img :src="getNetworkIcon(scope?.row?.network)" width="20" alt="" />
        </div>
      </template>
    </el-table-column>
    <el-table-column v-if="!isGroup" label="访客类型" width="110" align="center">
      <template #default="scope">
        <span class="visitor-tag" :class="scope.row.uvType === 'newUser' ? 'is-new' : 'is-old'">
          {{ scope.row.uvType === 'newUser' ? '新访客' : '老访客' }}
        </span>
      </template>
    </el-table-column>
  </el-table>
  <div class="record-footer">
    <el-pagination
      small
      :current-page="current"
      :page-size="size"
      :page-sizes="[10, 15, 20, 30]"
      layout="total, sizes, prev, pager, next"
      :total="total"
      @size-change="emit('size-change', $event)"
      @current-change="emit('current-change', $event)"
    ></el-pagination>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import edge from '@/assets/png/edge.png'
import Andriod from '@/assets/png/Andriod.png'
import Chorme from '@/assets/png/Chorme.png'
import firefox from '@/assets/png/firefox.png'
import iOS from '@/assets/png/iOS.png'
import macOS from '@/assets/png/macOS.png'
import other from '@/assets/png/other.png'
import Safair from '@/assets/png/Safair.png'
import WeChat from '@/assets/png/WeChat.png'
import Windows from '@/assets/png/Windows.png'
import linux from '@/assets/png/linux.png'
import wifi from '@/assets/png/wifi.png'
import PC from '@/assets/png/电脑.png'
import Mobile from '@/assets/png/移动设备.png'
import opera from '@/assets/png/opera.png'
import IE from '@/assets/png/IE.png'

const props = defineProps({
  tableInfo: Object,
  isGroup: Boolean,
  current: {
    type: Number,
    default: 1
  },
  size: {
    type: Number,
    default: 10
  },
  total: {
    type: Number,
    default: 0
  }
})

const emit = defineEmits(['size-change', 'current-change'])
const tableRef = ref()

const records = computed(() => props.tableInfo?.data?.data?.records || [])

const getBrowserIcon = (value) => {
  const img = value?.toLowerCase()
  if (img?.includes('edge')) return edge
  if (img?.includes('chrome')) return Chorme
  if (img?.includes('fire')) return firefox
  if (img?.includes('safari')) return Safair
  if (img?.includes('wechat') || img?.includes('微信')) return WeChat
  if (img?.includes('opera')) return opera
  if (img?.includes('internet')) return IE
  return other
}

const getOsIcon = (value) => {
  const img = value?.toLowerCase()
  if (img?.includes('andriod')) return Andriod
  if (img?.includes('ios')) return iOS
  if (img?.includes('mac')) return macOS
  if (img?.includes('windows')) return Windows
  if (img?.includes('linux')) return linux
  return other
}

const getDeviceIcon = (value) => (value?.toLowerCase()?.includes('pc') ? PC : Mobile)
const getNetworkIcon = (value) => (value?.toLowerCase()?.includes('mobile') ? Mobile : wifi)

defineExpose({
  layout: () => tableRef.value?.doLayout?.()
})
</script>

<style lang="scss" scoped>
.device-icons {
  display: flex;
  gap: 4px;
}

.visitor-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 54px;
  height: 22px;
  padding: 0 8px;
  border-radius: 11px;
  font-size: 12px;
  line-height: 1;

  &.is-new {
    color: #3464e0;
    background: #eef2ff;
  }

  &.is-old {
    color: #6b7280;
    background: #f2f4f8;
  }
}

.record-footer {
  display: flex;
  justify-content: flex-end;
  padding: 12px 16px;
  border-top: 1px solid #e5e6eb;
}
</style>
