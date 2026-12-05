import { onBeforeUnmount, onMounted } from 'vue'

const EMPTY_TEXT = '所选日期内没有访问数据'

export function useChartLifecycle() {
  const chartInstances = new Set()
  let resizeTimer = null

  const keepChart = (chart) => {
    if (chart) chartInstances.add(chart)
    return chart
  }

  const emptyGraphic = (show) =>
    show
      ? [
          {
            type: 'text',
            left: 'center',
            top: 'middle',
            silent: true,
            style: { text: EMPTY_TEXT, fill: '#ababab', fontSize: 13 }
          }
        ]
      : []

  const resizeCharts = () => {
    chartInstances.forEach((chart) => {
      if (chart && !chart.isDisposed()) chart.resize()
    })
  }

  const handleResize = () => {
    clearTimeout(resizeTimer)
    resizeTimer = setTimeout(resizeCharts, 150)
  }

  onMounted(() => window.addEventListener('resize', handleResize))
  onBeforeUnmount(() => {
    window.removeEventListener('resize', handleResize)
    clearTimeout(resizeTimer)
    chartInstances.forEach((chart) => {
      if (chart && !chart.isDisposed()) chart.dispose()
    })
    chartInstances.clear()
  })

  return { keepChart, emptyGraphic, resizeCharts }
}
