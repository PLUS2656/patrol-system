export const dashboard = {
  weather: { temp: 27, text: '多云 · 东南风 2级', flyable: true },
  stats: [
    { label: '建档茶园', value: '3', unit: '块', delta: '共 126.4 亩', icon: '田' },
    { label: '本周巡查', value: '86.2', unit: '亩', delta: '覆盖率 68%', icon: '巡' },
    { label: '疑似异常', value: '8', unit: '处', delta: '5 处待复核', icon: '!' },
    { label: '采集影像', value: '428', unit: '张', delta: '含 12 段视频', icon: '影' }
  ],
  tasks: [
    { id: 1, name: '东坡茶园例行巡查', plot: '东坡 01 号地块', date: '今天 08:30', status: '采集中', progress: 62 },
    { id: 2, name: '河谷低洼区复查', plot: '河谷 03 号地块', date: '今天 14:00', status: '待执行', progress: 0 },
    { id: 3, name: '西岭基线航拍', plot: '西岭 02 号地块', date: '7月21日', status: '已完成', progress: 100 }
  ],
  alerts: [
    { id: 1, type: '疑似积水', plot: '河谷 03 号', time: '12分钟前', level: 'high', x: 72, y: 61, image: '低洼区反光面积较昨日扩大' },
    { id: 2, type: '长势偏弱', plot: '东坡 01 号', time: '35分钟前', level: 'medium', x: 43, y: 38, image: '冠层颜色较周边偏浅' },
    { id: 3, type: '设施异常', plot: '西岭 02 号', time: '昨天', level: 'low', x: 24, y: 68, image: '灌溉管线疑似移位' }
  ]
}
