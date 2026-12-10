/* ============ 服务器监控前端逻辑 ============ */
const $ = (id) => document.getElementById(id);

let apiBase = localStorage.getItem('apiBase') || 'http://localhost:8080/api';
$('apiBase').value = apiBase;

let connected = false;
let timer = null;

// CPU / 内存历史（用于迷你折线图）
const history = { time: [], cpu: [], mem: [] };
let cpuChart, memChart, procTopChart;

function initCharts() {
  if (!window.echarts) return;
  cpuChart = echarts.init($('cpuChart'));
  memChart = echarts.init($('memChart'));
  procTopChart = echarts.init($('procTopChart'));
  const miniOpt = (color) => ({
    grid: { left: 0, right: 0, top: 4, bottom: 0 },
    xAxis: { type: 'category', show: false, data: history.time },
    yAxis: { type: 'value', show: false, min: 0, max: 100 },
    series: [{ type: 'line', data: [], smooth: true, symbol: 'none',
      lineStyle: { color, width: 2 }, areaStyle: { color, opacity: 0.15 } }]
  });
  cpuChart.setOption(miniOpt('#4f8cff'));
  memChart.setOption(miniOpt('#2ecc71'));
}

async function api(path) {
  const res = await fetch(apiBase + path);
  if (!res.ok) {
    let msg = res.status + '';
    try { const j = await res.json(); msg = j.error || msg; } catch (e) {}
    throw new Error(msg);
  }
  return res.json();
}

function setStatus(ok) {
  connected = ok;
  $('statusDot').className = 'dot ' + (ok ? 'online' : 'offline');
  $('statusDot').title = ok ? '已连接' : '未连接';
}

/* ---------- 概览 & 图表 ---------- */
async function loadOverview() {
  const d = await api('/system/overview');
  $('cpuVal').textContent = fmtPct(d.cpuUsagePercent);
  $('memVal').textContent = fmtPct(d.memUsagePercent);
  $('loadVal').textContent = `${n(d.load1)} / ${n(d.load5)} / ${n(d.load15)}`;
  $('uptimeVal').textContent = '运行时间: ' + fmtUptime(d.uptimeSeconds);
  $('procVal').textContent = `${d.processCount} / ${d.threadCount}`;
  $('osVal').textContent = (d.hostname || '') + ' · ' + (d.osName || '');
  $('cpuVal').style.color = pctColor(d.cpuUsagePercent);
  $('memVal').style.color = pctColor(d.memUsagePercent);

  // 记录历史
  const t = new Date().toLocaleTimeString();
  history.time.push(t); history.cpu.push(d.cpuUsagePercent); history.mem.push(d.memUsagePercent);
  if (history.time.length > 60) { history.time.shift(); history.cpu.shift(); history.mem.shift(); }
  if (cpuChart) {
    cpuChart.setOption({ xAxis: { data: history.time }, series: [{ data: history.cpu }] });
    memChart.setOption({ xAxis: { data: history.time }, series: [{ data: history.mem }] });
  }
}

/* ---------- 进程 ---------- */
let lastProcesses = [];
async function loadProcesses() {
  lastProcesses = await api('/processes?limit=100&sortBy=' + $('topSortBy').value);
  renderProcTable();
  renderProcTopChart();
}

function renderProcTable() {
  const kw = $('procSearch').value.trim().toLowerCase();
  const rows = lastProcesses.filter(p => !kw ||
    p.name.toLowerCase().includes(kw) || String(p.pid).includes(kw) ||
    (p.user || '').toLowerCase().includes(kw));
  $('procsTable').querySelector('tbody').innerHTML = rows.map(p => `
    <tr>
      <td>${p.pid}</td>
      <td>${esc(p.name)}</td>
      <td>${esc(p.user || '-')}</td>
      <td class="bar-cell"><div class="bar-bg" style="width:${Math.min(p.cpuUsagePercent,100)}%"></div><span class="bar-txt">${p.cpuUsagePercent.toFixed(1)}</span></td>
      <td>${fmtBytes(p.memoryBytes)}</td>
      <td>${esc(p.state || '')}</td>
      <td>${p.startTimeMillis ? new Date(p.startTimeMillis).toLocaleString() : '-'}</td>
      <td class="cmd" title="${esc(p.commandLine || '')}">${esc(p.commandLine || '-')}</td>
    </tr>`).join('') || `<tr><td colspan="8" class="empty">无数据</td></tr>`;
}

function renderProcTopChart() {
  if (!procTopChart) return;
  const sortByMem = $('topSortBy').value === 'memory';
  const top = lastProcesses.slice(0, 10);
  procTopChart.setOption({
    grid: { left: 110, right: 40, top: 30, bottom: 25 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { textStyle: { color: '#8fa0bf' }, top: 0 },
    xAxis: { type: 'value', axisLabel: { color: '#8fa0bf' }, splitLine: { lineStyle: { color: '#2a3650' } } },
    yAxis: { type: 'category', inverse: true,
      data: top.map(p => p.name.length > 14 ? p.name.slice(0, 14) + '…' : p.name),
      axisLabel: { color: '#dbe4f5' } },
    series: [
      { name: sortByMem ? '内存(MB)' : 'CPU(%)', type: 'bar', barWidth: 12,
        itemStyle: { color: sortByMem ? '#2ecc71' : '#4f8cff', borderRadius: [0,6,6,0] },
        data: top.map(p => sortByMem ? +(p.memoryBytes / 1048576).toFixed(1) : p.cpuUsagePercent) }
    ]
  });
}

/* ---------- 端口 ---------- */
let lastPorts = [];
async function loadPorts() {
  lastPorts = await api('/ports?listeningOnly=' + $('listenOnly').checked);
  renderPortTable();
}

function renderPortTable() {
  const kw = $('portSearch').value.trim().toLowerCase();
  const rows = lastPorts.filter(p => !kw ||
    String(p.localPort).includes(kw) || (p.processName || '').toLowerCase().includes(kw) ||
    (p.localAddress || '').toLowerCase().includes(kw));
  $('portsTable').querySelector('tbody').innerHTML = rows.map(p => {
    const st = (p.state || '').toUpperCase();
    const cls = st === 'LISTEN' || p.protocol === 'UDP' ? 'listen' : (st === 'ESTABLISHED' ? 'est' : 'other');
    return `<tr>
      <td>${p.protocol}</td>
      <td>${esc(p.localAddress)}</td>
      <td><b>${p.localPort}</b></td>
      <td><span class="badge ${cls}">${esc(p.state || '-')}</span></td>
      <td>${p.pid || '-'}</td>
      <td>${esc(p.processName || '-')}</td>
    </tr>`;
  }).join('') || `<tr><td colspan="6" class="empty">无数据</td></tr>`;
}

/* ---------- 文件目录树（懒加载） ---------- */
async function loadTreeRoots(pathHint) {
  const container = $('fileTree');
  container.innerHTML = '<div class="loading-nodes">加载中...</div>';
  try {
    let roots;
    if (pathHint) {
      const stat = await api('/fs/stat?path=' + encodeURIComponent(pathHint));
      roots = [stat];
    } else {
      roots = await api('/fs/roots');
    }
    container.innerHTML = '';
    const ul = document.createElement('ul');
    roots.forEach(r => ul.appendChild(buildNode(r)));
    const tree = document.createElement('div');
    tree.className = 'tree';
    tree.appendChild(ul);
    container.appendChild(tree);
  } catch (e) {
    container.innerHTML = `<div class="empty">加载失败: ${esc(e.message)}</div>`;
  }
}

function buildNode(node) {
  const li = document.createElement('li');
  const row = document.createElement('div');
  row.className = 'node-row';

  const arrow = document.createElement('span');
  arrow.className = 'arrow' + (node.directory && node.hasChildren !== false ? '' : ' placeholder');
  arrow.textContent = '▶';
  row.appendChild(arrow);

  const icon = document.createElement('span');
  icon.className = 'icon';
  icon.textContent = node.directory ? '📂' : '📄';
  row.appendChild(icon);

  const name = document.createElement('span');
  name.className = 'nname';
  name.textContent = node.name;
  row.appendChild(name);

  const meta = document.createElement('span');
  meta.className = 'nmeta';
  meta.textContent = node.directory ? '' : fmtBytes(node.size);
  row.appendChild(meta);

  li.appendChild(row);

  if (node.directory) {
    let loaded = false;
    const childUl = document.createElement('ul');
    childUl.style.display = 'none';
    li.appendChild(childUl);

    row.addEventListener('click', async () => {
      document.querySelectorAll('.node-row.selected').forEach(x => x.classList.remove('selected'));
      row.classList.add('selected');
      if (!loaded) {
        arrow.textContent = '…';
        try {
          const children = await api('/fs/list?path=' + encodeURIComponent(node.path));
          children.forEach(c => childUl.appendChild(buildNode(c)));
          loaded = true;
        } catch (e) {
          const tip = document.createElement('li');
          tip.className = 'loading-nodes';
          tip.textContent = '⚠ ' + e.message;
          childUl.appendChild(tip);
          loaded = true;
        }
      }
      const open = childUl.style.display !== 'none';
      childUl.style.display = open ? 'none' : '';
      arrow.classList.toggle('open', !open);
      icon.textContent = open ? '📂' : '📂';
    });
  } else {
    row.addEventListener('click', () => {
      document.querySelectorAll('.node-row.selected').forEach(x => x.classList.remove('selected'));
      row.classList.add('selected');
    });
  }
  return li;
}

/* ---------- 工具函数 ---------- */
function fmtBytes(b) {
  if (b == null) return '-';
  if (b === 0) return '0 B';
  const units = ['B','KB','MB','GB','TB'];
  const i = Math.min(Math.floor(Math.log(b) / Math.log(1024)), 4);
  return (b / Math.pow(1024, i)).toFixed(i === 0 ? 0 : 1) + ' ' + units[i];
}
function fmtPct(v) { return v == null ? '--' : v.toFixed(1) + '%'; }
function pctColor(v) { return v > 85 ? '#ff5c5c' : v > 60 ? '#f5c542' : '#dbe4f5'; }
function fmtUptime(s) {
  if (s == null) return '--';
  const d = Math.floor(s / 86400), h = Math.floor(s % 86400 / 3600), m = Math.floor(s % 3600 / 60);
  return (d ? d + '天 ' : '') + h + '小时 ' + m + '分钟';
}
function n(v) { return v == null ? '-' : v; }
function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c =>
    ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
}

/* ---------- 刷新调度 ---------- */
async function refreshAll() {
  if (!connected) return;
  try {
    await Promise.all([loadOverview(), loadProcesses(), loadPorts()]);
  } catch (e) {
    setStatus(false);
  }
}

async function connect() {
  apiBase = $('apiBase').value.replace(/\/+$/, '');
  localStorage.setItem('apiBase', apiBase);
  try {
    await api('/system/overview');
    setStatus(true);
    loadTreeRoots();
    refreshAll();
  } catch (e) {
    setStatus(false);
    alert('无法连接后端: ' + e.message + '\n请确认后端服务已启动且地址正确。');
  }
}

function schedule() {
  clearInterval(timer);
  if ($('autoRefresh').checked) timer = setInterval(refreshAll, 5000);
}

/* ---------- 事件绑定 ---------- */
$('btnConnect').addEventListener('click', connect);
$('autoRefresh').addEventListener('change', schedule);
$('topSortBy').addEventListener('change', loadProcesses);
$('listenOnly').addEventListener('change', loadPorts);
$('procSearch').addEventListener('input', renderProcTable);
$('portSearch').addEventListener('input', renderPortTable);
$('btnTreeRefresh').addEventListener('click', () => loadTreeRoots($('pathInput').value.trim() || null));
$('pathInput').addEventListener('keydown', e => {
  if (e.key === 'Enter') loadTreeRoots(e.target.value.trim() || null);
});
window.addEventListener('resize', () => {
  cpuChart && cpuChart.resize(); memChart && memChart.resize(); procTopChart && procTopChart.resize();
});

initCharts();
schedule();
// 自动尝试连接一次
connect();
