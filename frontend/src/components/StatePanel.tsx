import { useEffect, useState } from 'react'
import { ArrowDown, ArrowUp, ClipboardPlus, Flame, RefreshCw, ShieldAlert, X, Droplets } from 'lucide-react'
import type { HealthState, Identity } from '../types/agent'
import { getState } from '../api/client'

export function StatePanel({ user, open, close, healthVersion }: {
  user: Identity; open: boolean; close: () => void; healthVersion: number
}) {
  const [data, setData] = useState<HealthState>()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [version, reload] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    setError(false)
    getState(user, controller.signal).then(state => {
      if (!controller.signal.aborted) setData(state)
    }).catch(() => {
      if (!controller.signal.aborted) setError(true)
    }).finally(() => {
      if (!controller.signal.aborted) setLoading(false)
    })
    return () => controller.abort()
  }, [user, version, healthVersion])

  const p = data?.profile
  const abnormal = data?.exams.filter(e => e.status !== 'NORMAL') ?? []
  const tags: string[] = p ? JSON.parse(p.taboos) : []
  const left = p && data ? p.dailyCalorieTarget - data.todayCalories : 0

  return <aside className={'panel profile ' + (open ? 'open' : '')}>
    <div className="panel-title">
      <ClipboardPlus />健康档案
      <button aria-label="刷新档案" title="刷新档案" className="icon-btn ml-auto" disabled={loading}
        onClick={() => { setLoading(true); reload(v => v + 1) }}><RefreshCw className={loading ? 'animate-spin' : ''} /></button>
      <button aria-label="关闭" className="show-profile icon-btn" onClick={close}><X /></button>
    </div>
    {error && !data ? <p className="empty">加载失败，请检查后端连接并刷新。</p>
      : !data ? <p className="empty">正在读取档案…</p>
      : !p ? <p className="empty">当前身份暂无个人健康档案</p> : <>
        <section>
          <div className="flex items-center gap-3">
            <div className="avatar">{p.nickname.slice(0, 1)}</div>
            <div>
              <div className="flex items-center gap-2"><strong className="text-lg">{p.nickname}</strong><small>#{p.userId}</small></div>
              <p className="bio">{p.gender} · {p.age} 岁 <span/> {p.heightCm} cm <span/> {p.weightKg} kg</p>
            </div>
          </div>
          <h3 className="mt-5"><ShieldAlert size={15} />饮食忌口</h3>
          <div className="flex flex-wrap gap-2">{tags.length ? tags.map(t => <span key={t} className="taboo">{t}</span>) : <small>暂无记录</small>}</div>
        </section>
        <section>
          <h3>异常体检指标 <b className="count">{abnormal.length}</b></h3>
          {abnormal.map(e => <div className="exam" key={e.id}>
            <div className="flex justify-between items-center"><b>{e.indicatorName}</b>
              <span>{e.status === 'HIGH' ? <><ArrowUp />偏高</> : <><ArrowDown />偏低</>}</span></div>
            <div className="flex items-baseline gap-1"><strong>{e.indicatorValue}</strong> {e.unit}
              <small className="ml-auto">参考值 {e.referenceRange}</small></div>
          </div>)}
          {!abnormal.length && <small>暂无异常记录</small>}
        </section>
        <section>
          <h3><Flame size={17} className="text-orange-500" />今日热量</h3>
          <div className="flex items-baseline gap-1.5"><strong className="text-2xl">{data.todayCalories}</strong><small>/ {p.dailyCalorieTarget} kcal</small></div>
          <progress aria-label="今日热量进度" value={data.todayCalories} max={p.dailyCalorieTarget} />
          <div className="flex justify-between text-xs text-teal-700 font-medium"><span>{left >= 0 ? '还可摄入' : '已超出'} {Math.abs(left)} kcal</span>
            <span>{Math.round(data.todayCalories / p.dailyCalorieTarget * 100)}%</span></div>
          <div className="salt"><Droplets size={16} />控盐目标 <b className="ml-auto">{data.todaySaltG.toFixed(1)} / {p.dailySaltLimitG.toFixed(1)} g</b></div>
        </section>
      </>}
  </aside>
}
