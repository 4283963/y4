import React, { useState } from 'react'

export default function DockCard({ dock, onUnlock }) {
  const [unlocking, setUnlocking] = useState(false)
  const [unlockResult, setUnlockResult] = useState(null)

  const isLowBattery = dock.battery < 20
  const isStuck = dock.stuck
  const isAbnormal = (isLowBattery || isStuck) && !dock.stale

  let batteryColor = '#22c55e'
  if (isLowBattery) batteryColor = '#ef4444'
  else if (dock.battery < 50) batteryColor = '#f59e0b'

  const canForceUnlock = isStuck && !dock.stale && !unlocking

  const handleForceUnlock = async () => {
    if (!canForceUnlock) return
    setUnlocking(true)
    setUnlockResult(null)
    try {
      const res = await fetch(`/api/docks/${dock.dockId}/force-unlock`, {
        method: 'POST',
      })
      const data = await res.json()
      if (res.ok) {
        setUnlockResult({ success: true, message: data.hardwareMessage || '解锁成功' })
        if (onUnlock) onUnlock(dock.dockId)
      } else {
        setUnlockResult({ success: false, message: data.error || '解锁失败' })
      }
    } catch (err) {
      setUnlockResult({ success: false, message: err.message })
    } finally {
      setUnlocking(false)
      setTimeout(() => setUnlockResult(null), 5000)
    }
  }

  return (
    <div className={`dock-card ${isAbnormal ? 'abnormal' : ''} ${dock.stale ? 'stale' : ''}`}>
      <div className="dock-id">
        {dock.dockId}
        {dock.stale && <span className="stale-badge">数据过期</span>}
      </div>

      <div className="battery-row">
        <span className="battery-label">电量</span>
        <div className="battery-bar-wrap">
          <div
            className="battery-bar"
            style={{
              width: `${Math.max(2, dock.battery)}%`,
              backgroundColor: batteryColor,
            }}
          />
        </div>
        <span className="battery-val" style={{ color: batteryColor }}>
          {dock.battery.toFixed(0)}%
        </span>
      </div>

      <div className="lock-row">
        <span className="lock-label">车锁</span>
        {isStuck ? (
          <span className="lock-status stuck">⚠ 卡住</span>
        ) : (
          <span className={`lock-status ${dock.lockOpen ? 'open' : 'closed'}`}>
            {dock.lockOpen ? '🔓 开锁' : '🔒 关锁'}
          </span>
        )}
      </div>

      {isAbnormal && (
        <div className="abnormal-badge">
          {isStuck && <span className="abnormal-tag stuck-tag">车锁故障</span>}
          {isLowBattery && <span className="abnormal-tag battery-tag">电量不足</span>}
        </div>
      )}

      {canForceUnlock && (
        <button
          className="force-unlock-btn"
          onClick={handleForceUnlock}
          disabled={unlocking}
        >
          {unlocking ? '敲锁中…' : '🔨 远程敲锁'}
        </button>
      )}

      {unlockResult && (
        <div className={`unlock-result ${unlockResult.success ? 'success' : 'error'}`}>
          {unlockResult.success ? '✅ ' : '❌ '}
          {unlockResult.message}
        </div>
      )}

      {dock.lastReport && (
        <div className="report-time">
          上报于 {new Date(dock.lastReport).toLocaleTimeString('zh-CN')}
        </div>
      )}
    </div>
  )
}
