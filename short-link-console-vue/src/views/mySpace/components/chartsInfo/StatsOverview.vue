<template>
  <div class="stats-overview">
    <div class="overview-card">
      <div class="overview-icon" style="background: #eef2ff; color: #6366f1">
        <TrendCharts class="el-icon" />
      </div>
      <div class="overview-info">
        <span class="overview-label">访问次数</span>
        <span class="overview-value">{{ pv }}</span>
      </div>
    </div>
    <div class="overview-card">
      <div class="overview-icon" style="background: #ecfeff; color: #0ea5e9">
        <User class="el-icon" />
      </div>
      <div class="overview-info">
        <span class="overview-label">访问人数</span>
        <span class="overview-value">{{ uv }}</span>
      </div>
    </div>
    <div class="overview-card">
      <div class="overview-icon" style="background: #fef2f2; color: #ef4444">
        <Monitor class="el-icon" />
      </div>
      <div class="overview-info">
        <span class="overview-label">访问IP数</span>
        <span class="overview-value">{{ uip }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
defineProps({
  pv: {
    type: Number,
    default: 0
  },
  uv: {
    type: Number,
    default: 0
  },
  uip: {
    type: Number,
    default: 0
  }
})
</script>

<style lang="scss" scoped>
.stats-overview {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 20px;
}

.overview-card {
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: 82px;
  padding: 16px 18px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid #eef0f4;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
}

.overview-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 42px;
  height: 42px;
  border-radius: 12px;
  flex-shrink: 0;
  font-size: 20px;
}

.overview-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.overview-label {
  font-size: 12px;
  color: #6b7280;
}

.overview-value {
  font-size: 24px;
  line-height: 1.2;
  font-weight: 700;
  color: #1d2129;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 720px) {
  .stats-overview {
    grid-template-columns: 1fr;
  }
}
</style>
