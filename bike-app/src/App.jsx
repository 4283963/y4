import React, { useState, useEffect, useCallback } from 'react'
import DockCard from './DockCard.jsx'

const REFRESH_INTERVAL = 5000

export default function App() {
  const [docks, setDocks] = useState([])
  const [serverTime, setServerTime] = useState(null)
  const [error, setError] = useState(null)
  const [connected, setConnected] = useState(false)

  const fetchDocks = useCallback(async () => {
    try {
      const res = await fetch('/api/docks')
      if (!res.ok) throw new Error(`HTTP ${res.status}`)
      const data = await res.json()
      setDocks(data.docks || [])
      setServerTime(data.serverTime || Date.now())
      setError(null)
      setConnected(true)
    } catch (err) {
      setError(err.message)
      setConnected(false)
    }
  }, [])

  useEffect(() => {
    fetchDocks()
    const timer = setInterval(fetchDocks, REFRESH_INTERVAL)
    return () => clearInterval(timer)
  }, [fetchDocks])

  const abnormalCount = docks.filter(d => (d.battery < 20 || d.stuck) && !d.stale).length
  const lowBatteryCount = docks.filter(d => d.battery < 20 && !d.stale).length
  const stuckCount = docks.filter(d => d.stuck && !d.stale).length
  const staleCount = docks.filter(d => d.stale).length

  const handleUnlock = useCallback((dockId) => {
    setTimeout(() => fetchDocks(), 500)
  }, [fetchDocks])

  return (
    <div className="app">
      <header className="app-header">
        <h1>🚲 自行车车桩监控</h1>
        <div className="status-bar">
          <span className={`conn-dot ${connected ? 'online' : 'offline'}`} />
          <span className="conn-text">
            {connected ? '后端已连接' : '后端离线'}
          </span>
          {serverTime && (
            <span className="update-time">
              服务器时间 {new Date(serverTime).toLocaleTimeString('zh-CN')}
            </span>
          )}
        </div>
      </header>

      {error && (
        <div className="error-banner">
          ⚠️ 无法获取数据：{error}
        </div>
      )}

      {staleCount > 0 && (
        <div className="warn-banner">
          ⚠️ 有 {staleCount} 个车桩数据已过期（超过 60 秒未上报），请检查硬件连接
        </div>
      )}

      <div className="stats">
        <div className="stat-card">
          <span className="stat-num">{docks.length}</span>
          <span className="stat-label">车桩总数</span>
        </div>
        <div className="stat-card warn">
          <span className="stat-num">{abnormalCount}</span>
          <span className="stat-label">异常数量</span>
        </div>
        <div className="stat-card low-battery">
          <span className="stat-num">{lowBatteryCount}</span>
          <span className="stat-label">低电量</span>
        </div>
        <div className="stat-card stuck">
          <span className="stat-num">{stuckCount}</span>
          <span className="stat-label">车锁卡住</span>
        </div>
        <div className="stat-card stale">
          <span className="stat-num">{staleCount}</span>
          <span className="stat-label">数据过期</span>
        </div>
      </div>

      <div className="dock-grid">
        {docks.length === 0 && !error && (
          <div className="empty-state">等待硬件上报数据…</div>
        )}
        {docks.map(dock => (
          <DockCard key={dock.dockId} dock={dock} onUnlock={handleUnlock} />
        ))}
      </div>

      <footer className="app-footer">
        路边公共自行车车桩管理系统 · 维修工监控面板
      </footer>
    </div>
  )
}
